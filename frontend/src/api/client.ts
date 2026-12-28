type Method = 'GET' | 'POST' | 'PUT' | 'DELETE'

interface Options {
  json?: unknown
  form?: URLSearchParams
  headers?: Record<string, string>
}

interface Problem {
  detail?: string
  errors?: Record<string, string>
}

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message)
  }
}

export function isUnauthorized(error: unknown) {
  return error instanceof ApiError && error.status === 401
}

export async function request<T = undefined>(method: Method, path: string, options: Options = {}): Promise<T> {
  const headers = new Headers(options.headers)
  if (method !== 'GET') {
    headers.set('X-XSRF-TOKEN', await csrfToken())
  }
  if (options.json !== undefined) {
    headers.set('Content-Type', 'application/json')
  }
  const body = options.json === undefined ? options.form : JSON.stringify(options.json)
  const response = await send(`/api/v1${path}`, { method, headers, body })
  if (!response.ok) {
    throw await toApiError(response)
  }
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T)
}

async function send(url: string, init?: RequestInit) {
  try {
    return await fetch(url, init)
  } catch {
    throw new ApiError(0, 'Notiflow cannot be reached. Check your connection and try again.')
  }
}

/** Login and logout delete the token. Any GET sets a new one. */
async function csrfToken() {
  if (!readCsrfCookie()) {
    await send('/actuator/info')
  }
  return readCsrfCookie()
}

function readCsrfCookie() {
  return /(?:^|; )XSRF-TOKEN=([^;]*)/.exec(document.cookie)?.[1] ?? ''
}

async function toApiError(response: Response) {
  const problem = (await response.json().catch(() => ({}))) as Problem
  const message = problem.detail ?? `The server answered with error ${response.status}. Try again in a moment.`
  return new ApiError(response.status, message, problem.errors)
}
