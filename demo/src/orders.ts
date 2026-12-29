import { randomUUID } from 'node:crypto'
import { NotiflowError, type Channel, type Notiflow, type Notification } from './notiflow.js'

export const CUSTOMER = { id: 'customer-ana', name: 'Ana Petrova' }

export const PRODUCTS = [
  { id: 'candle', name: 'Cedar candle', price: '18 €' },
  { id: 'board', name: 'Oak serving board', price: '34 €' },
  { id: 'blanket', name: 'Wool blanket', price: '72 €' },
]

export interface OrderForm {
  productId: string
  email?: string
  telegramChatId?: string
  channels: Channel[]
}

interface Event {
  idempotencyKey: string
  notification: Notification
  sent: { id: string; channel: Channel }[]
  error?: string
}

interface Order {
  number: string
  product: string
  channels: Notification['channels']
  placed: Event
  shipped?: Event
}

export type OrderView = Awaited<ReturnType<ReturnType<typeof createOrders>['place']>>

/** Orders are kept in memory only, so a restart forgets them. */
export function createOrders(notiflow: Notiflow) {
  const orders = new Map<string, Order>()

  async function send(idempotencyKey: string, notification: Notification): Promise<Event> {
    try {
      const { notifications } = await notiflow.send(idempotencyKey, notification)
      return { idempotencyKey, notification, sent: notifications }
    } catch (error) {
      return { idempotencyKey, notification, sent: [], error: messageOf(error) }
    }
  }

  async function delivery({ id, channel }: Event['sent'][number]) {
    try {
      const { notification, attempts } = await notiflow.details(id)
      return { channel, status: notification.status, error: attempts.at(-1)?.error ?? null }
    } catch (error) {
      return { channel, status: 'UNKNOWN', error: messageOf(error) }
    }
  }

  async function view(id: string, order: Order) {
    const events = [order.placed, order.shipped].filter((event) => event !== undefined)
    return {
      id,
      number: order.number,
      product: order.product,
      events: await Promise.all(
        events.map(async ({ sent, ...event }) => ({ ...event, deliveries: await Promise.all(sent.map(delivery)) })),
      ),
    }
  }

  return {
    async place(product: string, form: OrderForm) {
      const id = randomUUID()
      const number = `PC-${id.slice(0, 8).toUpperCase()}`
      const recipients = { IN_APP: CUSTOMER.id, EMAIL: form.email, TELEGRAM: form.telegramChatId, DISCORD: undefined }
      const channels = form.channels.map((channel) => ({ channel, recipient: recipients[channel] }))
      const placed = await send(`order-${id}-placed`, {
        channels,
        message: {
          subject: 'We received your order',
          body: `Order ${number}: ${product} for ${CUSTOMER.name}. We are packing it now.`,
        },
      })
      const order = { number, product, channels, placed }
      orders.set(id, order)
      return view(id, order)
    },

    /** Shipping again after an error is safe: the key is the same, so nothing is sent twice. */
    async ship(id: string) {
      const order = orders.get(id)
      if (!order) {
        return undefined
      }
      order.shipped = await send(`order-${id}-shipped`, {
        channels: order.channels,
        message: {
          subject: 'Your order is on its way',
          body: `Order ${order.number}: ${order.product} was shipped to ${CUSTOMER.name}.`,
        },
      })
      return view(id, order)
    },

    async find(id: string) {
      const order = orders.get(id)
      return order && view(id, order)
    },
  }
}

function messageOf(error: unknown) {
  if (error instanceof NotiflowError) {
    return error.message
  }
  throw error
}
