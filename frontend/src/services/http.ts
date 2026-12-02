import type { Resposta } from '../types'

const BASE = (process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

type Problema = { detail?: string; erro?: string; title?: string }

/** Único ponto de saída HTTP: sempre contra o gateway e sempre com cookies (credentials: 'include'). */
export async function req<T>(path: string, init: RequestInit = {}): Promise<Resposta<T>> {
  let res: Response
  try {
    res = await fetch(BASE + path, {
      ...init,
      credentials: 'include',
      headers: init.body ? { 'Content-Type': 'application/json' } : undefined,
    })
  } catch {
    throw new ApiError(0, 'Não foi possível contatar o gateway.')
  }
  const texto = await res.text()
  let json: Problema | null
  try {
    json = texto ? JSON.parse(texto) : null
  } catch {
    json = null
  }
  if (!res.ok) {
    throw new ApiError(res.status, json?.detail ?? json?.erro ?? json?.title ?? `Erro ${res.status}`)
  }
  return { data: json as T, cache: res.headers.get('X-Fallback') === 'cache' }
}

export const post = <T>(path: string, corpo: unknown) =>
  req<T>(path, { method: 'POST', body: JSON.stringify(corpo) })

export const del = (path: string) => req<null>(path, { method: 'DELETE' })
