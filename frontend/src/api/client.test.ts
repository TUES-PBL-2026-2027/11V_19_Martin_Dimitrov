import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, request } from './client'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})

function sentHeaders(call: number) {
  return new Headers(fetchMock.mock.calls[call]?.[1]?.headers)
}

describe('request', () => {
  it('returns the JSON of a successful answer', async () => {
    fetchMock.mockResolvedValue(Response.json({ companyName: 'Acme' }))

    expect(await request('GET', '/business')).toEqual({ companyName: 'Acme' })
    expect(sentHeaders(0).has('X-XSRF-TOKEN')).toBe(false)
  })

  it('sends the CSRF cookie back as a header', async () => {
    document.cookie = 'XSRF-TOKEN=token-1'
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    expect(await request('DELETE', '/session')).toBeUndefined()
    expect(sentHeaders(0).get('X-XSRF-TOKEN')).toBe('token-1')
  })

  it('gets a CSRF token first when there is none', async () => {
    fetchMock.mockImplementationOnce(() => {
      document.cookie = 'XSRF-TOKEN=token-2'
      return Promise.resolve(Response.json({}))
    })
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

    await request('POST', '/session')

    expect(fetchMock.mock.calls[0]?.[0]).toBe('/actuator/info')
    expect(sentHeaders(1).get('X-XSRF-TOKEN')).toBe('token-2')
  })

  it('throws the message and field errors of the backend', async () => {
    const problem = { detail: 'Invalid request content.', errors: { companyName: 'must not be blank' } }
    fetchMock.mockResolvedValue(Response.json(problem, { status: 400 }))

    await expect(request('GET', '/business')).rejects.toEqual(
      new ApiError(400, 'Invalid request content.', { companyName: 'must not be blank' }),
    )
  })

  it('explains an answer that is not JSON', async () => {
    fetchMock.mockResolvedValue(new Response('<html>Bad Gateway</html>', { status: 502 }))

    await expect(request('GET', '/business')).rejects.toThrow('The server answered with error 502')
  })

  it('explains a lost connection', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(request('GET', '/business')).rejects.toThrow('Notiflow cannot be reached')
  })
})
