import { createServer, type IncomingHttpHeaders, type RequestListener, type Server } from 'node:http'
import type { AddressInfo } from 'node:net'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { createApp } from '../src/app.js'

const API_KEY = 'nf_FAKE_KEY_FOR_TESTS'
const FORM = { productId: 'candle', email: 'martin@example.com', telegramChatId: '42', channels: ['IN_APP', 'EMAIL', 'TELEGRAM', 'DISCORD'] }

interface Received {
  path: string
  headers: IncomingHttpHeaders
  body: { channels?: unknown; message?: { subject: string }; recipient?: string }
}

const servers: Server[] = []

afterEach(() => {
  vi.restoreAllMocks()
  servers.splice(0).forEach((server) => server.close())
})

async function listen(listener: RequestListener) {
  const server = createServer(listener)
  servers.push(server)
  await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve))
  return `http://127.0.0.1:${(server.address() as AddressInfo).port}`
}

async function fakeNotiflow(answers: Record<string, [number, unknown]> = {}) {
  const received: Received[] = []
  const url = await listen(async (request, response) => {
    const body = (await request.toArray()).join('')
    const path = request.url ?? ''
    received.push({ path, headers: request.headers, body: body ? JSON.parse(body) : {} })
    const [status, answer] = Object.entries(answers).find(([prefix]) => path.startsWith(prefix))?.[1] ?? [404, {}]
    response.writeHead(status, { 'Content-Type': 'application/json' }).end(JSON.stringify(answer))
  })
  return { url, received }
}

async function openShop(notiflowUrl: string, apiKey = API_KEY) {
  const url = await listen(createApp({ apiKey, notiflowUrl, notiflowPublicUrl: 'http://notiflow.example' }))
  return async (method: string, path: string, json?: unknown) => {
    const response = await fetch(url + path, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(json),
    })
    const text = await response.text()
    return { status: response.status, text, json: () => JSON.parse(text), headers: [...response.headers].join() }
  }
}

const WORKING = {
  '/api/v1/notifications': [202, { notifications: [{ id: 'n1', channel: 'EMAIL' }] }],
  '/api/v1/timeline/n1': [
    200,
    { notification: { status: 'RETRYING' }, attempts: [{ error: 'old' }, { error: 'Connection refused' }] },
  ],
  '/api/v1/widget-tokens': [201, { token: 'widget-token' }],
} satisfies Record<string, [number, unknown]>

describe('orders', () => {
  it('sends one request with all channels and shows it with the live status', async () => {
    const { url, received } = await fakeNotiflow(WORKING)
    const shop = await openShop(url)

    const placed = await shop('POST', '/api/orders', FORM)

    const sent = received.filter(({ path }) => path === '/api/v1/notifications')
    expect(sent).toHaveLength(1)
    expect(sent[0]?.headers['x-api-key']).toBe(API_KEY)
    expect(sent[0]?.body.channels).toEqual([
      { channel: 'IN_APP', recipient: 'customer-martin' },
      { channel: 'EMAIL', recipient: 'martin@example.com' },
      { channel: 'TELEGRAM', recipient: '42' },
      { channel: 'DISCORD' },
    ])
    expect(placed.status).toBe(201)
    expect(placed.json().events).toEqual([
      {
        idempotencyKey: sent[0]?.headers['idempotency-key'],
        notification: sent[0]?.body,
        deliveries: [{ channel: 'EMAIL', status: 'RETRYING', error: 'Connection refused' }],
      },
    ])
    expect((await shop('GET', `/api/orders/${placed.json().id}`)).json()).toEqual(placed.json())
  })

  it('uses another idempotency key for shipping, and the same one when shipping is repeated', async () => {
    const { url, received } = await fakeNotiflow(WORKING)
    const shop = await openShop(url)
    const { id } = (await shop('POST', '/api/orders', FORM)).json()

    await shop('POST', `/api/orders/${id}/ship`)
    const shipped = await shop('POST', `/api/orders/${id}/ship`)

    const sent = received.filter(({ path }) => path === '/api/v1/notifications')
    expect(sent.map(({ headers }) => headers['idempotency-key'])).toEqual([
      `order-${id}-placed`,
      `order-${id}-shipped`,
      `order-${id}-shipped`,
    ])
    expect(sent[1]?.body.message?.subject).toBe('Your order is on its way')
    expect(shipped.json().events).toHaveLength(2)
  })

  it('keeps the order and shows the answer when Notiflow refuses the request', async () => {
    const { url } = await fakeNotiflow({ '/api/v1/notifications': [400, { detail: 'DISCORD is not enabled' }] })
    const shop = await openShop(url)

    const placed = await shop('POST', '/api/orders', FORM)

    expect(placed.status).toBe(201)
    expect(placed.json().events[0].error).toBe('Notiflow answered with error 400. DISCORD is not enabled')
  })

  it('rejects unknown products and orders', async () => {
    const shop = await openShop('http://127.0.0.1:1')

    expect((await shop('POST', '/api/orders', { ...FORM, productId: 'car' })).status).toBe(400)
    expect((await shop('GET', '/api/orders/unknown')).status).toBe(404)
    expect((await shop('POST', '/api/orders/unknown/ship')).status).toBe(404)
  })
})

describe('widget token', () => {
  it('is created for the demo customer', async () => {
    const { url, received } = await fakeNotiflow(WORKING)
    const shop = await openShop(url)

    expect((await shop('POST', '/api/widget-token')).json()).toEqual({ token: 'widget-token' })
    expect(received[0]?.body).toEqual({ recipient: 'customer-martin' })
  })
})

describe('API key', () => {
  it('never reaches the browser or the log', async () => {
    const written = [vi.spyOn(process.stdout, 'write'), vi.spyOn(process.stderr, 'write')]
    const logged = (['log', 'info', 'warn', 'error'] as const).map((name) => vi.spyOn(console, name))
    const { url: working } = await fakeNotiflow(WORKING)
    const { url: refusing } = await fakeNotiflow({ '/api/v1': [401, { detail: 'Missing or invalid credentials' }] })
    const answers: string[] = []

    // The key with a line break cannot be sent, and the error of fetch contains it.
    for (const [notiflowUrl, key] of [
      [working, API_KEY],
      [refusing, API_KEY],
      ['http://127.0.0.1:1', API_KEY],
      [working, `${API_KEY}\nx`],
    ] as const) {
      const shop = await openShop(notiflowUrl, key)
      const placed = await shop('POST', '/api/orders', FORM)
      const { id } = placed.json()
      for (const { text, headers } of [
        placed,
        await shop('GET', '/'),
        await shop('GET', '/api/shop'),
        await shop('POST', '/api/widget-token'),
        await shop('GET', `/api/orders/${id}`),
        await shop('POST', `/api/orders/${id}/ship`),
      ]) {
        answers.push(text, headers)
      }
    }

    const output = [...written, ...logged].flatMap((spy) => spy.mock.calls.map((call) => String(call[0])))
    expect([...answers, ...output].filter((text) => text.includes('FAKE_KEY'))).toEqual([])
    expect(answers.join()).toContain('Notiflow answered with error 401. Missing or invalid credentials')
    expect(answers.join()).toContain('Notiflow cannot be reached.')
  })

  it('is not needed to open the shop', async () => {
    const shop = await openShop('http://127.0.0.1:1', '')

    expect((await shop('GET', '/')).text).toContain('Connect the shop to Notiflow')
    expect((await shop('GET', '/api/shop')).json().ready).toBe(false)
    expect((await shop('POST', '/api/widget-token')).json().error).toContain('has no API key')
  })
})
