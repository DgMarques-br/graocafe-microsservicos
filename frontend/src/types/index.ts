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

export type Pedido = {
  id: string
  cliente: string
  itemId: string
  nomeItem: string
  quantidade: number
  precoUnitario: number
  total: number
  criadoEm: string
}
export type NovoPedido = { cliente: string; itemId: string; quantidade: number }

/** Sessão do cookie graocafe_session: visitante desde o primeiro acesso, atendente após o login. */
export type Sessao = {
  tipo: 'VISITANTE' | 'ATENDENTE'
  autenticado: boolean
  nome: string | null
  expiraEm: string
}

/** Resposta do gateway; `cache` = veio com X-Fallback: cache. */
export type Resposta<T> = { data: T; cache: boolean }
