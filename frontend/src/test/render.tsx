import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import type { ChannelSettings, Notification } from '../api/notiflow'
import { App } from '../App'

type Answer = Response | object | ((request: { json: unknown; form: URLSearchParams }) => Response | object)

export const business = {
  id: 'b1',
  loginEmail: 'owner@acme.com',
  companyName: 'Acme',
  messagePrefix: '',
  messageSuffix: '',
  apiKeyPrefix: 'nf_12345678',
  allowedOrigins: [],
  createdAt: '2026-01-01T00:00:00Z',
}

const off = { enabled: false, hasCredential: false, gmailAddress: null }
export const channels: ChannelSettings[] = [
  { channel: 'EMAIL', ...off },
  { channel: 'TELEGRAM', ...off },
  { channel: 'DISCORD', ...off },
  { channel: 'IN_APP', ...off },
]

export const notification: Notification = {
  id: 'n1',
  channel: 'EMAIL',
  recipient: 'maria@example.com',
  subject: 'Order shipped',
  body: 'Hello Maria',
  status: 'SENT',
  createdAt: '2026-01-01T10:00:00Z',
  updatedAt: '2026-01-01T10:00:05Z',
}

export function problem(status: number, detail: string, errors?: Record<string, string>) {
  return Response.json({ detail, errors }, { status })
}

export function noContent() {
  return new Response(null, { status: 204 })
}

/** Answers API calls by method and path without the query, such as 'GET /business'. */
export function stubApi(answers: Record<string, Answer>) {
  document.cookie = 'XSRF-TOKEN=token'
  const calls: string[] = []
  vi.stubGlobal('fetch', (url: string, init: RequestInit) => {
    const { pathname, search } = new URL(url, 'http://localhost')
    const call = `${init.method} ${pathname.replace('/api/v1', '')}`
    calls.push(call + search)
    const answer = answers[call]
    if (!answer) {
      return Promise.reject(new Error(`No answer for ${call}`))
    }
    const body = init.body
    const result =
      typeof answer === 'function'
        ? answer({
            json: typeof body === 'string' ? JSON.parse(body) : undefined,
            form: body instanceof URLSearchParams ? body : new URLSearchParams(),
          })
        : answer
    return Promise.resolve(result instanceof Response ? result.clone() : Response.json(result))
  })
  return calls
}

export function renderApp(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
}
