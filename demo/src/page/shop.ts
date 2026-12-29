import type { OrderView } from '../orders.js'

interface Shop {
  products: { id: string; name: string; price: string }[]
  customer: string
  notiflowUrl: string
  ready: boolean
}

type Event = OrderView['events'][number]

const CHECK_EVERY_MS = 2_000
const CHANNELS = { IN_APP: 'Bell on this page', EMAIL: 'Email', TELEGRAM: 'Telegram', DISCORD: 'Discord for the staff' }
const STATUSES: Record<string, string> = {
  PENDING: 'Waiting',
  SENDING: 'Sending',
  RETRYING: 'Trying again',
  SENT: 'Sent',
  FAILED: 'Failed',
  UNKNOWN: 'Unknown',
}

const form = byId<HTMLFormElement>('order')
const shipButton = byId<HTMLButtonElement>('ship')
const problem = byId('problem')
const shop = await request<Shop>('GET', '/api/shop')
let current: OrderView | undefined

byId('customer').textContent = shop.customer
byId('products').append(...shop.products.map(productCard))

if (shop.ready) {
  addBell()
} else {
  byId<HTMLAnchorElement>('notiflow').href = shop.notiflowUrl
  byId('origin').textContent = location.origin
  byId('setup').hidden = false
}

for (const [channel, field] of [['EMAIL', 'email'], ['TELEGRAM', 'telegramChatId']]) {
  const checkbox = form.querySelector<HTMLInputElement>(`[value=${channel}]`)
  checkbox?.addEventListener('change', () => {
    const input = form.querySelector<HTMLInputElement>(`[name=${field}]`)
    if (input) {
      input.disabled = !checkbox.checked
    }
  })
}

form.addEventListener('submit', (event) => {
  event.preventDefault()
  const data = new FormData(form)
  const order = { ...Object.fromEntries(data), channels: data.getAll('channels') }
  void run(form.querySelector('button'), () => request('POST', '/api/orders', order))
})

shipButton.addEventListener('click', () => {
  void run(shipButton, () => request('POST', `/api/orders/${current?.id}/ship`))
})

setInterval(() => {
  const waiting = current?.events.some(({ deliveries }) =>
    deliveries.some(({ status }) => status !== 'SENT' && status !== 'FAILED'),
  )
  if (waiting) {
    void refresh()
  }
}, CHECK_EVERY_MS)

/** This is all that a website needs to show the bell. */
function addBell() {
  Object.assign(window, {
    pineWidgetToken: async () => {
      try {
        const { token } = await request<{ token: string }>('POST', '/api/widget-token')
        return token
      } catch (error) {
        showProblem(error)
        throw error
      }
    },
  })
  const script = document.createElement('script')
  script.src = `${shop.notiflowUrl}/widget.js`
  script.dataset.getToken = 'pineWidgetToken'
  byId('bell').append(script)
}

async function run(button: HTMLButtonElement | null, action: () => Promise<OrderView>) {
  if (!button || button.ariaDisabled === 'true') {
    return
  }
  button.ariaDisabled = 'true'
  try {
    show(await action())
  } catch (error) {
    showProblem(error)
  } finally {
    button.ariaDisabled = 'false'
  }
}

async function refresh() {
  const id = current?.id
  try {
    const order = await request<OrderView>('GET', `/api/orders/${id}`)
    // An older answer must not replace a newer order or event.
    if (order.id === current?.id && order.events.length === current.events.length) {
      show(order)
    }
  } catch (error) {
    showProblem(error)
  }
}

function show(order: OrderView) {
  if (JSON.stringify(order) === JSON.stringify(current)) {
    return
  }
  current = order
  byId('empty').hidden = true
  byId('events').replaceChildren(...order.events.map((event, index) => eventCard(order, event, index)))
  const shipped = order.events[1]
  shipButton.hidden = shipped !== undefined && !shipped.error
}

function eventCard(order: OrderView, event: Event, index: number) {
  const sentRequest = [
    `POST ${shop.notiflowUrl}/api/v1/notifications`,
    'X-API-Key: •••••••• (stays on the server)',
    `Idempotency-Key: ${event.idempotencyKey}`,
    '',
    JSON.stringify(event.notification, null, 2),
  ].join('\n')
  return element('article', { className: 'event' }, [
    element('h3', { textContent: `${order.number} ${index === 0 ? 'was placed' : 'was shipped'}: ${order.product}` }),
    element('pre', { textContent: sentRequest }),
    ...(event.error ? [element('p', { className: 'error', textContent: event.error })] : []),
    element('ul', {}, event.deliveries.map(deliveryRow)),
  ])
}

function deliveryRow({ channel, status, error }: Event['deliveries'][number]) {
  return element('li', {}, [
    element('span', { textContent: CHANNELS[channel] }),
    element('span', { className: `status ${status}`, textContent: STATUSES[status] ?? status }),
    ...(error ? [element('p', { className: 'error', textContent: error })] : []),
  ])
}

function productCard({ id, name, price }: Shop['products'][number], index: number) {
  return element('label', { className: 'product' }, [
    element('input', { type: 'radio', name: 'productId', value: id, defaultChecked: index === 0 }),
    element('img', { src: `/products/${id}.svg`, alt: '' }),
    element('span', { textContent: name }),
    element('strong', { textContent: price }),
  ])
}

function showProblem(error: unknown) {
  problem.textContent = error instanceof Error ? error.message : String(error)
  problem.hidden = false
}

async function request<T>(method: 'GET' | 'POST', path: string, json?: unknown) {
  const response = await fetch(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(json),
  }).catch(() => {
    throw new Error('The shop cannot be reached. Try again in a moment.')
  })
  const answer = (await response.json().catch(() => ({}))) as T & { error?: string }
  if (!response.ok) {
    throw new Error(answer.error ?? `The shop answered with error ${response.status}.`)
  }
  problem.hidden = true
  return answer
}

function byId<T extends HTMLElement>(id: string) {
  return document.getElementById(id) as T
}

function element<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  properties: Partial<HTMLElementTagNameMap[K]> = {},
  children: Node[] = [],
) {
  const created = document.createElement(tag)
  Object.assign(created, properties)
  created.append(...children)
  return created
}
