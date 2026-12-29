export type Channel = 'IN_APP' | 'EMAIL' | 'TELEGRAM' | 'DISCORD'

export interface Notification {
  channels: { channel: Channel; recipient?: string }[]
  message: { subject: string; body: string }
}

interface Accepted {
  notifications: { id: string; channel: Channel }[]
}

interface Details {
  notification: { status: string }
  attempts: { error: string | null }[]
}

interface Problem {
  detail?: string
  errors?: Record<string, string>
}

export class NotiflowError extends Error {}

export type Notiflow = ReturnType<typeof createNotiflow>

export function createNotiflow(url: string, apiKey: string) {
  async function call<T>(method: 'GET' | 'POST', path: string, body?: unknown, headers?: Record<string, string>) {
    if (!apiKey) {
      throw new NotiflowError('The shop has no API key. Follow the setup steps at the top of the page.')
    }
    let response: Response
    try {
      response = await fetch(`${url}/api/v1${path}`, {
        method,
        headers: { 'Content-Type': 'application/json', 'X-API-Key': apiKey, ...headers },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(10_000),
      })
    } catch {
      // The original error is dropped, because it can contain the API key.
      throw new NotiflowError('Notiflow cannot be reached.')
    }
    if (!response.ok) {
      throw new NotiflowError(await explain(response))
    }
    return (await response.json()) as T
  }

  return {
    send: (idempotencyKey: string, notification: Notification) =>
      call<Accepted>('POST', '/notifications', notification, { 'Idempotency-Key': idempotencyKey }),
    details: (id: string) => call<Details>('GET', `/timeline/${id}`),
    widgetToken: (recipient: string) => call<{ token: string }>('POST', '/widget-tokens', { recipient }),
  }
}

async function explain(response: Response) {
  const { detail, errors = {} } = (await response.json().catch(() => ({}))) as Problem
  const fields = Object.entries(errors).map(([field, message]) => `${field} ${message}`)
  return [`Notiflow answered with error ${response.status}.`, detail, ...fields].filter(Boolean).join(' ')
}
