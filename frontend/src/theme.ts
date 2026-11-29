import { Platform } from 'react-native'

// Identidade de cafeteria premium: verde profundo, creme e um toque de dourado. Sem violeta.
export const cor = {
  fundo: '#F2F0EB',
  superficie: '#FFFFFF',
  verde: '#1E3932', // faixa do topo e texto principal
  tinta: '#1E3932',
  suave: '#5B6B65', // 5,4:1 sobre o creme
  borda: '#DAD6CC',
  bordaInput: '#A8B3AE',
  acao: '#00754A', // 5,4:1 com texto branco
  acaoHover: '#006241',
  acaoFundo: '#E3F0EA',
  dourado: '#CBA258',
  ok: '#006241',
  okFundo: '#D4E9E2',
  aviso: '#5C4200',
  avisoFundo: '#FFF1C2',
  avisoBorda: '#E8C85A',
  erro: '#7A1C10',
  erroFundo: '#FBE3DF',
  erroBorda: '#D9776B',
}

export const fonte = {
  titulo: Platform.select({ web: '"Iowan Old Style", "Palatino Linotype", Georgia, serif', default: 'serif' }),
  corpo: Platform.select({ web: 'system-ui, -apple-system, "Segoe UI", sans-serif', default: undefined }),
}

export const raio = 16
export const sombra = '0 1px 2px rgba(30,57,50,.06), 0 10px 28px rgba(30,57,50,.08)'
