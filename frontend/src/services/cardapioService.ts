import type { Item, NovoItem } from '../types'
import { post, req } from './http'

export const cardapioService = {
  listar: () => req<Item[]>('/api/itens'),
  criar: (i: NovoItem) => post<Item>('/api/itens', i),
}
