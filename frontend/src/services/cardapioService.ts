import type { Item, NovoItem } from '../types'
import { del, post, req } from './http'

export const cardapioService = {
  listar: () => req<Item[]>('/api/itens'),
  criar: (i: NovoItem) => post<Item>('/api/itens', i),
  remover: (id: string) => del(`/api/itens/${encodeURIComponent(id)}`),
}
