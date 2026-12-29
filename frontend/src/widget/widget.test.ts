import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createBell } from './bell'
import { createInbox, type Message } from './inbox'

const NOTIFLOW = 'https://notiflow.example'
const MINUTE = 60_000

const older: Message = {
  id: 'm1',
  subject: 'Order received',
  body: 'We are packing it.',
  readAt: '2026-01-01T10:05:00Z',
  createdAt: '2026-01-01T10:00:00Z',
}
const newer: Message = {
  id: 'm2',
  subject: 'Order shipped',
  body: '<img src=x onerror=alert(1)>',
  readAt: null,
  createdAt: '2026-01-02T10:00:00Z',
}

function token(name: string) {
  const payload = btoa(JSON.stringify({ sub: name, iat: 1_000, exp: 1_000 + 15 * 60 }))
  return `header.${payload}.signature`
}

function stubFetch(answer: (method: string, url: string) => Response) {
  const fetchMock = vi.fn((url: string, init: RequestInit) => Promise.resolve(answer(init.method ?? 'GET', url)))
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function sentTokens(fetchMock: ReturnType<typeof stubFetch>) {
  return fetchMock.mock.calls.map(([, init]) => new Headers(init.headers).get('Authorization'))
}

afterEach(() => {
  vi.useRealTimers()
  document.body.replaceChildren()
})

describe('inbox', () => {
  beforeEach(() => vi.useFakeTimers())

  it('uses one token until shortly before it expires, then gets a new one', async () => {
    const fetchMock = stubFetch(() => Response.json([]))
    const getToken = vi.fn().mockResolvedValueOnce(token('first')).mockResolvedValueOnce(token('second'))
    const inbox = createInbox(NOTIFLOW, getToken)

    await inbox.latest()
    vi.advanceTimersByTime(13 * MINUTE)
    await inbox.latest()
    expect(getToken).toHaveBeenCalledTimes(1)

    vi.advanceTimersByTime(MINUTE)
    await inbox.latest()
    expect(sentTokens(fetchMock)).toEqual([
      `Bearer ${token('first')}`,
      `Bearer ${token('first')}`,
      `Bearer ${token('second')}`,
    ])
  })

  it('gets a new token after the old one was rejected', async () => {
    const getToken = vi.fn(() => token('any'))
    const inbox = createInbox(NOTIFLOW, getToken)
    stubFetch(() => new Response(null, { status: 401 }))
    await expect(inbox.latest()).rejects.toThrow('error 401')

    stubFetch(() => Response.json([]))
    await inbox.latest()

    expect(getToken).toHaveBeenCalledTimes(2)
  })
})

describe('bell', () => {
  function showBell(getToken = () => token('ana')) {
    const bell = createBell(NOTIFLOW, getToken)
    document.body.append(bell)
    return within(bell.shadowRoot as unknown as HTMLElement)
  }

  it('lists the newest message first and shows its text as plain text', async () => {
    stubFetch(() => Response.json([newer, older]))
    const bell = showBell()

    expect(await bell.findByRole('button', { name: 'Notifications, 1 unread' })).toHaveTextContent('1')
    const [first, second] = bell.getAllByRole('listitem')
    expect(first).toHaveTextContent('Order shipped')
    expect(first).toHaveTextContent(newer.body)
    expect(second).toHaveTextContent('Order received')
    expect(bell.queryByRole('img')).toBeNull()
  })

  it('marks a message as read when it is opened', async () => {
    const fetchMock = stubFetch((method) =>
      Response.json(method === 'POST' ? { ...newer, readAt: '2026-01-02T11:00:00Z' } : [newer, older]),
    )
    const bell = showBell()

    await userEvent.click(await bell.findByText('Order shipped'))

    expect(await bell.findByRole('button', { name: 'Notifications' })).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledWith(
      `${NOTIFLOW}/api/v1/widget/inbox/m2/read`,
      expect.objectContaining({ method: 'POST' }),
    )
  })

  it('checks for new messages again and keeps the opened one open', async () => {
    vi.useFakeTimers()
    let messages = [older]
    stubFetch(() => Response.json(messages))
    const bell = showBell()
    await vi.advanceTimersByTimeAsync(0)
    const opened = bell.getByRole('group')
    opened.setAttribute('open', '')

    messages = [newer, older]
    await vi.advanceTimersByTimeAsync(5_000)

    expect(bell.getAllByRole('listitem')[0]).toHaveTextContent('Order shipped')
    expect(opened).toBeInTheDocument()
    expect(opened).toHaveAttribute('open')
  })

  it('explains a blocked website and recovers after other errors', async () => {
    vi.useFakeTimers()
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    stubFetch(() => new Response(null, { status: 403 }))
    const bell = showBell()
    await vi.advanceTimersByTimeAsync(0)
    expect(bell.getByRole('status')).toHaveTextContent('This website is not allowed to show messages.')

    stubFetch(() => new Response(null, { status: 500 }))
    await vi.advanceTimersByTimeAsync(5_000)
    expect(bell.getByRole('status')).toHaveTextContent('Messages cannot be loaded right now.')

    stubFetch(() => Response.json([]))
    await vi.advanceTimersByTimeAsync(5_000)
    expect(bell.getByRole('status')).toHaveTextContent('No messages yet.')
  })
})

describe('script tag', () => {
  it('puts the bell after the tag and uses the function of the page', async () => {
    const fetchMock = stubFetch(() => Response.json([]))
    const script = document.createElement('script')
    script.type = 'text/plain'
    script.src = `${NOTIFLOW}/widget.js`
    script.dataset.getToken = 'shopToken'
    document.body.append(script)
    vi.spyOn(document, 'currentScript', 'get').mockReturnValue(script)
    vi.stubGlobal('shopToken', () => token('ana'))

    await import('./widget')

    expect(script.nextElementSibling?.tagName).toBe('NOTIFLOW-BELL')
    await waitFor(() => expect(sentTokens(fetchMock)).toEqual([`Bearer ${token('ana')}`]))
    expect(screen.queryByText('No messages yet.')).toBeNull()
  })
})
