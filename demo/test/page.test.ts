// @vitest-environment jsdom
import { readFileSync } from 'node:fs'
import { beforeEach, expect, it, vi } from 'vitest'

const SHOP = {
  products: [{ id: 'candle', name: 'Cedar candle', price: '18 €' }],
  customer: 'Martin',
  notiflowUrl: 'http://notiflow.example',
  ready: true,
}
const ORDER = {
  id: 'o1',
  number: 'PC-1',
  product: '<b>Cedar candle</b>',
  events: [
    {
      idempotencyKey: 'order-o1-placed',
      notification: { channels: [{ channel: 'DISCORD' }], message: { subject: 'Hello', body: 'Hi' } },
      deliveries: [{ channel: 'DISCORD', status: 'FAILED', error: 'HTTP 404' }],
    },
  ],
}

beforeEach(() => {
  vi.resetModules()
  document.documentElement.innerHTML = readFileSync('public/index.html', 'utf8')
})

function stubShop(answers: Record<string, unknown>) {
  const fetchMock = vi.fn((path: string, init: RequestInit) => {
    const answer = answers[`${init.method} ${path}`]
    return Promise.resolve(answer ? Response.json(answer) : Response.json({ error: 'Notiflow failed' }, { status: 502 }))
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

const find = (selector: string) => document.querySelector<HTMLElement>(selector)

it('places an order with the chosen channels and shows what was sent', async () => {
  const fetchMock = stubShop({ 'GET /api/shop': SHOP, 'POST /api/orders': ORDER })
  await import('../src/page/shop.js')
  find('[value=TELEGRAM]')?.click()
  Object.assign(find('[name=email]') ?? {}, { value: 'martin@example.com' })
  Object.assign(find('[name=telegramChatId]') ?? {}, { value: '42' })

  find('#order button')?.click()

  await vi.waitFor(() => expect(find('#events')?.textContent).toContain('order-o1-placed'))
  expect(JSON.parse(String(fetchMock.mock.calls[1]?.[1].body))).toEqual({
    productId: 'candle',
    email: 'martin@example.com',
    telegramChatId: '42',
    channels: ['IN_APP', 'EMAIL', 'TELEGRAM', 'DISCORD'],
  })
  expect(find('.status')?.textContent).toBe('Failed')
  expect(find('li .error')?.textContent).toBe('HTTP 404')
  expect(find('#events b')).toBeNull()
  expect(find('#ship')?.hidden).toBe(false)
})

it('shows why the bell gets no token', async () => {
  stubShop({ 'GET /api/shop': SHOP })
  await import('../src/page/shop.js')
  expect(find('#bell script')?.getAttribute('src')).toBe('http://notiflow.example/widget.js')

  const page = window as unknown as { pineWidgetToken: () => Promise<string> }
  await expect(page.pineWidgetToken()).rejects.toThrow('Notiflow failed')

  expect(find('#problem')?.textContent).toBe('Notiflow failed')
  expect(find('#problem')?.hidden).toBe(false)
})

it('explains the setup when there is no API key', async () => {
  stubShop({ 'GET /api/shop': { ...SHOP, ready: false } })
  await import('../src/page/shop.js')

  expect(find('#setup')?.hidden).toBe(false)
  expect(find('#origin')?.textContent).toBe(location.origin)
  expect(find('#bell script')).toBeNull()
})
