import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { business, channels, problem, renderApp, stubApi } from '../test/render'

describe('settings', () => {
  it('saves the company profile', async () => {
    let saved: unknown
    stubApi({
      'GET /business': { ...business, messagePrefix: 'Acme: ' },
      'GET /channels': channels,
      'PUT /business': ({ json }) => {
        saved = json
        return { ...business, ...(json as object) }
      },
    })
    renderApp('/settings')

    await userEvent.type(await screen.findByLabelText('Allowed origins'), 'https://a.com{Enter}https://b.com{Enter}')
    await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

    expect(await screen.findByText('Changes saved')).toBeVisible()
    expect(saved).toEqual({
      companyName: 'Acme',
      messagePrefix: 'Acme: ',
      messageSuffix: '',
      allowedOrigins: ['https://a.com', 'https://b.com'],
    })
  })

  it('turns a channel on', async () => {
    let enabled = false
    stubApi({
      'GET /business': business,
      'GET /channels': () => channels.map((settings) => ({ ...settings, enabled })),
      'PUT /channels/IN_APP': ({ json }) => {
        enabled = (json as { enabled: boolean }).enabled
        return {}
      },
    })
    renderApp('/settings')

    await userEvent.click(await screen.findByRole('switch', { name: 'In-app inbox' }))

    await waitFor(() => expect(screen.getByRole('switch', { name: 'In-app inbox' })).toBeChecked())
  })

  it('explains why a channel cannot be turned on', async () => {
    stubApi({
      'GET /business': business,
      'GET /channels': channels,
      'PUT /channels/DISCORD': problem(400, 'DISCORD needs a credential before it can be enabled'),
    })
    renderApp('/settings')

    await userEvent.click(await screen.findByRole('switch', { name: 'Discord' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('DISCORD needs a credential')
    expect(screen.getByRole('switch', { name: 'Discord' })).not.toBeChecked()
  })

  it('replaces the API key only after a confirmation', async () => {
    const calls = stubApi({
      'GET /business': business,
      'GET /channels': channels,
      'POST /business/api-key/rotate': { apiKey: 'nf_rotated' },
    })
    renderApp('/settings')

    await userEvent.click(await screen.findByRole('button', { name: 'Create a new key' }))
    const dialog = screen.getByRole('dialog', { name: 'Replace the API key?' })
    expect(calls).not.toContain('POST /business/api-key/rotate')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Create a new key' }))

    expect(await screen.findByText('nf_rotated')).toBeVisible()
    expect(screen.getByText('nf_rotated').parentElement).toHaveFocus()
  })
})
