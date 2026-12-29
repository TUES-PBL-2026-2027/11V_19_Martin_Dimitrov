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

  it('opens the connection when the credential is missing and saves it with the switch', async () => {
    let settings = channels
    const saved: unknown[] = []
    stubApi({
      'GET /business': business,
      'GET /channels': () => settings,
      'PUT /channels/TELEGRAM': ({ json }) => {
        saved.push(json)
        settings = channels.map((channel) =>
          channel.channel === 'TELEGRAM' ? { ...channel, enabled: true, hasCredential: true } : channel,
        )
        return {}
      },
    })
    renderApp('/settings')
    const telegram = await screen.findByRole('switch', { name: 'Telegram' })

    await userEvent.click(telegram)
    expect(screen.getByLabelText('Bot token')).toBeVisible()
    expect(telegram).not.toBeChecked()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Bot token'), 'token')
    await userEvent.click(telegram)

    await waitFor(() => expect(telegram).toBeChecked())
    expect(saved).toEqual([{ enabled: true, credential: 'token' }])
  })

  it('removes the error of the switch after the connection was saved', async () => {
    stubApi({
      'GET /business': business,
      'GET /channels': channels.map((channel) => ({ ...channel, hasCredential: true })),
      'PUT /channels/DISCORD': ({ json }) => ('credential' in (json as object) ? {} : problem(400, 'Not possible')),
    })
    renderApp('/settings')

    await userEvent.click(await screen.findByRole('switch', { name: 'Discord' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Not possible')
    await userEvent.type(screen.getByLabelText('Webhook URL'), 'https://discord.com/x{Enter}')

    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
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
