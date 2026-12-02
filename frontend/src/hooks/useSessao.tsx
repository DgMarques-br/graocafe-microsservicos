import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { ApiError } from '../services/http'
import { sessaoService } from '../services/sessaoService'
import type { Sessao } from '../types'

type EstadoSessao = {
  sessao: Sessao | null
  /** true até a primeira resposta do gateway (inclusive no HTML estático). */
  verificando: boolean
  erro: string | null
  entrar: (nome: string, pin: string) => Promise<boolean>
  sair: () => Promise<void>
  recarregar: () => Promise<void>
  /** Uma escrita voltou 401: reconsulta a sessão e explica no login por que saiu. */
  sessaoPerdida: () => Promise<void>
  limparErro: () => void
}

const Contexto = createContext<EstadoSessao | null>(null)

const COOKIE_BLOQUEADO =
  'O PIN foi aceito, mas o navegador não guardou o cookie de sessão (bloqueio de cookies de terceiros). ' +
  'Sem ele, cadastrar ou excluir seria recusado. Permita cookies de terceiros para este site ou use o Chrome fora da janela anônima.'

/** Fonte única da sessão do balcão (cookie HttpOnly graocafe_session, emitido pelo gateway). */
export function SessaoProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(null)
  const [verificando, setVerificando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)

  const recarregar = useCallback(async () => {
    try {
      setSessao((await sessaoService.atual()).data)
    } catch (e) {
      setSessao(null)
      setErro(e instanceof Error ? e.message : 'Não foi possível verificar a sessão.')
    } finally {
      setVerificando(false)
    }
  }, [])

  useEffect(() => {
    void recarregar()
  }, [recarregar])

  const entrar = useCallback(async (nome: string, pin: string) => {
    setErro(null)
    try {
      await sessaoService.login(nome, pin)
      // Confere se o cookie voltou na requisição seguinte: se o navegador o bloqueou, o gateway
      // nos vê como visitante e toda escrita seria 401. Melhor avisar agora do que deixar entrar.
      const conferida = (await sessaoService.atual()).data
      setSessao(conferida)
      if (!conferida.autenticado) {
        setErro(COOKIE_BLOQUEADO)
        return false
      }
      return true
    } catch (e) {
      setErro(e instanceof ApiError && e.status === 401 ? 'PIN do balcão inválido.' : e instanceof Error ? e.message : 'Erro inesperado.')
      return false
    }
  }, [])

  const sair = useCallback(async () => {
    try {
      setSessao((await sessaoService.logout()).data)
    } catch {
      // Gateway fora: mesmo assim volta ao login; o cookie antigo expira sozinho.
      setSessao(null)
    }
  }, [])

  const sessaoPerdida = useCallback(async () => {
    await recarregar()
    setErro('Sua sessão de atendente não foi reconhecida pelo gateway (expirou, o gateway reiniciou ou o navegador bloqueou o cookie). Entre novamente.')
  }, [recarregar])

  const valor = useMemo(
    () => ({ sessao, verificando, erro, entrar, sair, recarregar, sessaoPerdida, limparErro: () => setErro(null) }),
    [sessao, verificando, erro, entrar, sair, recarregar, sessaoPerdida],
  )
  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>
}

export function useSessao() {
  const ctx = useContext(Contexto)
  if (!ctx) throw new Error('useSessao precisa estar dentro de <SessaoProvider>.')
  return ctx
}
