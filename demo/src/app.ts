import { join } from 'node:path'
import express, { type ErrorRequestHandler, type Response } from 'express'
import { createNotiflow, NotiflowError } from './notiflow.js'
import { createOrders, CUSTOMER, PRODUCTS, type OrderForm, type OrderView } from './orders.js'

export interface Settings {
  apiKey: string
  notiflowUrl: string
  /** The address of Notiflow for the browser of the customer. */
  notiflowPublicUrl: string
}

export function createApp({ apiKey, notiflowUrl, notiflowPublicUrl }: Settings) {
  const notiflow = createNotiflow(notiflowUrl, apiKey)
  const orders = createOrders(notiflow)
  const app = express()

  app.use(express.static(join(import.meta.dirname, '../public')))
  app.use(express.static(join(import.meta.dirname, 'page')))
  app.use(express.json())

  app.get('/api/shop', (_request, response) => {
    response.json({ products: PRODUCTS, customer: CUSTOMER.name, notiflowUrl: notiflowPublicUrl, ready: apiKey !== '' })
  })

  app.post('/api/widget-token', async (_request, response) => {
    const { token } = await notiflow.widgetToken(CUSTOMER.id)
    response.json({ token })
  })

  app.post('/api/orders', async (request, response) => {
    const form = request.body as OrderForm
    const product = PRODUCTS.find(({ id }) => id === form.productId)
    if (!product) {
      response.status(400).json({ error: 'Choose a product.' })
      return
    }
    response.status(201).json(await orders.place(product.name, form))
  })

  app.get('/api/orders/:id', async (request, response) => {
    answer(response, await orders.find(request.params.id))
  })

  app.post('/api/orders/:id/ship', async (request, response) => {
    answer(response, await orders.ship(request.params.id))
  })

  app.use(((error, _request, response, next) => {
    if (error instanceof NotiflowError) {
      response.status(502).json({ error: error.message })
    } else {
      next(error)
    }
  }) satisfies ErrorRequestHandler)

  return app
}

function answer(response: Response, order: OrderView | undefined) {
  if (order) {
    response.json(order)
  } else {
    response.status(404).json({ error: 'The shop was restarted and forgot this order. Place a new one.' })
  }
}
