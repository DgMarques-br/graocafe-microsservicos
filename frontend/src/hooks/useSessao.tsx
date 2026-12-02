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
  limparErro: () => void
}

const Contexto = createContext<EstadoSessao | null>(null)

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
      setSessao((await sessaoService.login(nome, pin)).data)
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

  const valor = useMemo(
    () => ({ sessao, verificando, erro, entrar, sair, recarregar, limparErro: () => setErro(null) }),
    [sessao, verificando, erro, entrar, sair, recarregar],
  )
  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>
}

export function useSessao() {
  const ctx = useContext(Contexto)
  if (!ctx) throw new Error('useSessao precisa estar dentro de <SessaoProvider>.')
  return ctx
}
