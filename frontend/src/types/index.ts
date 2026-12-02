export type Categoria = 'BEBIDA' | 'COMIDA'

export type Item = {
  id: string
  nome: string
  descricao?: string
  categoria: Categoria
  preco: number
  disponivel: boolean
}
export type NovoItem = Omit<Item, 'id'>

/** Linha do pedido com nome e preço confirmados pelo cardápio no momento do pedido. */
export type ItemPedido = {
  itemId: string
  nomeItem: string
  quantidade: number
  precoUnitario: number
  subtotal: number
}

export type Pedido = {
  id: string
  cliente: string
  itens: ItemPedido[]
  total: number
  criadoEm: string
}

/** O frontend só manda item e quantidade; preço é sempre o do servico-a. */
export type NovoPedido = { cliente: string; itens: { itemId: string; quantidade: number }[] }

/** Sessão do cookie graocafe_session: visitante desde o primeiro acesso, atendente após o login. */
export type Sessao = {
  tipo: 'VISITANTE' | 'ATENDENTE'
  autenticado: boolean
  nome: string | null
  expiraEm: string
}

/** Resposta do gateway; `cache` = veio com X-Fallback: cache. */
export type Resposta<T> = { data: T; cache: boolean }
