import type { Sessao } from '../types'
import { post, req } from './http'

/** Login e logout rotacionam o cookie graocafe_session no gateway. */
export const sessaoService = {
  atual: () => req<Sessao>('/api/sessao'),
  login: (nome: string, pin: string) => post<Sessao>('/api/sessao/login', { nome, pin }),
  logout: () => post<Sessao>('/api/sessao/logout', {}),
}
