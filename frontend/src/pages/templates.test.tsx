import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import type { Template } from '../api/notiflow'
import { business, noContent, problem, renderApp, stubApi } from '../test/render'

const shipped: Template = {
  id: 't1',
  name: 'Order shipped',
  isDefault: false,
  contents: { EMAIL: { subject: 'Order {{number}}', body: 'Shipped' }, DISCORD: { subject: null, body: 'Shipped' } },
}

describe('templates', () => {
  it('creates a template with a text for each chosen channel', async () => {
    const user = userEvent.setup()
    const templates: unknown[] = []
    stubApi({
      'GET /business': business,
      'GET /templates': () => templates,
      'POST /templates': ({ json }) => {
        templates.push({ ...(json as object), id: 't2' })
        return templates[0] as object
      },
    })
    renderApp('/templates')
    expect(await screen.findByText(/There are no templates yet/)).toBeVisible()
    expect(document.title).toBe('Templates - Notiflow')

    await user.click(screen.getByRole('link', { name: 'New template' }))
    await user.type(screen.getByLabelText('Name'), 'Welcome')
    await user.click(screen.getByRole('switch', { name: 'Telegram' }))
    const email = within(screen.getByRole('group', { name: 'Email' }))
    await user.type(email.getByLabelText('Subject'), 'Hello')
    await user.type(email.getByLabelText('Text'), 'Hi {{{{name}}')
    await user.type(within(screen.getByRole('group', { name: 'Telegram' })).getByLabelText('Text'), 'Hi')
    await user.click(screen.getByRole('button', { name: 'Save template' }))

    expect(await screen.findByRole('link', { name: 'Welcome' })).toBeVisible()
    expect(templates).toEqual([
      {
        id: 't2',
        name: 'Welcome',
        isDefault: false,
        contents: { EMAIL: { subject: 'Hello', body: 'Hi {{name}}' }, TELEGRAM: { subject: null, body: 'Hi' } },
      },
    ])
  })

  it('edits a template and removes a channel', async () => {
    let saved: unknown
    stubApi({
      'GET /business': business,
      'GET /templates': [shipped],
      'GET /templates/t1': shipped,
      'PUT /templates/t1': ({ json }) => {
        saved = json
        return shipped
      },
    })
    renderApp('/templates/t1')

    expect(await screen.findByLabelText('Name')).toHaveValue('Order shipped')
    await userEvent.click(screen.getByRole('switch', { name: 'Email' }))
    expect(screen.getByRole('switch', { name: 'Discord' })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: 'Save template' }))

    await screen.findByRole('heading', { name: 'Templates' })
    expect(saved).toEqual({
      name: 'Order shipped',
      isDefault: false,
      contents: { DISCORD: { subject: null, body: 'Shipped' } },
    })
  })

  it('shows the error of the backend and keeps the text', async () => {
    stubApi({
      'GET /business': business,
      'GET /templates/t1': shipped,
      'PUT /templates/t1': problem(409, 'A template with this name already exists'),
    })
    renderApp('/templates/t1')

    await userEvent.type(await screen.findByLabelText('Name'), ' 2')
    await userEvent.click(screen.getByRole('button', { name: 'Save template' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('A template with this name already exists')
    expect(screen.getByLabelText('Name')).toHaveValue('Order shipped 2')
  })

  it('sets the default template', async () => {
    let current = shipped
    stubApi({
      'GET /business': business,
      'GET /templates': () => [current],
      'PUT /templates/t1': ({ json }) => {
        current = { ...current, ...(json as object) }
        return current
      },
    })
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('button', { name: 'Set as default' }))

    expect(await screen.findByText('Default')).toBeVisible()
    expect(current.contents).toEqual(shipped.contents)
  })

  it('deletes a template after a confirmation', async () => {
    let templates = [shipped]
    stubApi({
      'GET /business': business,
      'GET /templates': () => templates,
      'DELETE /templates/t1': () => {
        templates = []
        return noContent()
      },
    })
    renderApp('/templates')

    await userEvent.click(await screen.findByRole('button', { name: 'Delete' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete' }))

    expect(await screen.findByText(/There are no templates yet/)).toBeVisible()
  })
})
