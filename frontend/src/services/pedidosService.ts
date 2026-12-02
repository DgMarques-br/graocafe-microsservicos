import type { NovoPedido, Pedido } from '../types'
import { del, post, req } from './http'

export const pedidosService = {
  listar: () => req<Pedido[]>('/api/pedidos'),
  criar: (p: NovoPedido) => post<Pedido>('/api/pedidos', p),
  remover: (id: string) => del(`/api/pedidos/${encodeURIComponent(id)}`),
}
