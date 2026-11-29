import type { NovoPedido, Pedido } from '../types'
import { post, req } from './http'

export const pedidosService = {
  listar: () => req<Pedido[]>('/api/pedidos'),
  criar: (p: NovoPedido) => post<Pedido>('/api/pedidos', p),
}
