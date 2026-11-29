import type { Sessao } from '../types'
import { post, req } from './http'

export const sessaoService = {
  atual: () => req<Sessao>('/api/sessao'),
  iniciar: (nome: string) => post<Sessao>('/api/sessao', { nome }),
  encerrar: () => req<null>('/api/sessao', { method: 'DELETE' }),
}
