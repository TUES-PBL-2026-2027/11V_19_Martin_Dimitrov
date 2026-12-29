export interface Message {
  id: string
  subject: string | null
  body: string
  readAt: string | null
  createdAt: string
}

export type GetToken = () => string | Promise<string>

const RENEW_BEFORE_END_MS = 60_000

export class InboxError extends Error {
  constructor(readonly status: number) {
    super(`Notiflow answered with error ${status}`)
  }
}

/** The inbox of the person that the tokens belong to. */
export function createInbox(notiflowUrl: string, getToken: GetToken) {
  let token = ''
  let renewAt = 0

  async function request<T>(method: 'GET' | 'POST', path: string): Promise<T> {
    if (Date.now() >= renewAt) {
      token = await getToken()
      renewAt = Date.now() + lifetime(token) - RENEW_BEFORE_END_MS
    }
    const response = await fetch(`${notiflowUrl}/api/v1/widget/inbox${path}`, {
      method,
      headers: { Authorization: `Bearer ${token}` },
      signal: AbortSignal.timeout(10_000),
    })
    if (response.status === 401) {
      renewAt = 0
    }
    if (!response.ok) {
      throw new InboxError(response.status)
    }
    return (await response.json()) as T
  }

  return {
    latest: () => request<Message[]>('GET', '?size=50'),
    markRead: (id: string) => request<Message>('POST', `/${id}/read`),
  }
}

/** The difference between the two times in the token, so a wrong clock of the visitor does not matter. */
function lifetime(jwt: string) {
  const payload = (jwt.split('.')[1] ?? '').replaceAll('-', '+').replaceAll('_', '/')
  const { iat, exp } = JSON.parse(atob(payload)) as { iat: number; exp: number }
  return (exp - iat) * 1000
}
