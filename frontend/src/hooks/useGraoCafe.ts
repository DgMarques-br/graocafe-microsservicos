import { useCallback, useEffect, useState } from 'react'
import { cardapioService } from '../services/cardapioService'
import { ApiError } from '../services/http'
import { pedidosService } from '../services/pedidosService'
import { sessaoService } from '../services/sessaoService'
import type { Item, NovoItem, NovoPedido, Pedido } from '../types'

/** Estado e ações da tela inicial. A UI só compõe; as regras de resiliência visual ficam aqui. */
export function useGraoCafe() {
  const [atendente, setAtendente] = useState<string | null>(null)
  const [itens, setItens] = useState<Item[]>([])
  const [pedidos, setPedidos] = useState<Pedido[]>([])
  const [cache, setCache] = useState({ itens: false, pedidos: false })
  const [carregando, setCarregando] = useState(true)
  const [indisponivel, setIndisponivel] = useState<string | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  // 503 -> alerta de indisponibilidade; demais erros -> mensagem simples.
  const tratar = useCallback((e: unknown) => {
    if (e instanceof ApiError && e.status === 503) setIndisponivel(e.message)
    else setErro(e instanceof Error ? e.message : 'Erro inesperado. Tente novamente.')
  }, [])

  const carregar = useCallback(async () => {
    setCarregando(true)
    setIndisponivel(null)
    const [i, p] = await Promise.allSettled([cardapioService.listar(), pedidosService.listar()])
    if (i.status === 'fulfilled') {
      setItens(i.value.data)
      setCache((c) => ({ ...c, itens: i.value.cache }))
    } else tratar(i.reason)
    if (p.status === 'fulfilled') {
      setPedidos(p.value.data)
      setCache((c) => ({ ...c, pedidos: p.value.cache }))
    } else tratar(p.reason)
    setCarregando(false)
  }, [tratar])

  useEffect(() => {
    sessaoService.atual().then((r) => setAtendente(r.data.nome)).catch(() => setAtendente(null))
    void carregar()
  }, [carregar])

  /** Executa uma ação de escrita; retorna true se deu certo (a UI limpa o formulário). */
  const executar = useCallback(
    async (acao: () => Promise<unknown>, recarregar = true) => {
      try {
        await acao()
        if (recarregar) await carregar()
        return true
      } catch (e) {
        tratar(e)
        return false
      }
    },
    [carregar, tratar],
  )

  return {
    atendente, itens, pedidos, cache, carregando, indisponivel, erro,
    recarregar: carregar,
    fecharErro: () => setErro(null),
    avisar: (msg: string) => setErro(msg),
    iniciarSessao: (nome: string) =>
      executar(async () => setAtendente((await sessaoService.iniciar(nome)).data.nome), false),
    encerrarSessao: () => executar(async () => { await sessaoService.encerrar(); setAtendente(null) }, false),
    criarItem: (i: NovoItem) => executar(() => cardapioService.criar(i)),
    criarPedido: (p: NovoPedido) => executar(() => pedidosService.criar(p)),
  }
}
