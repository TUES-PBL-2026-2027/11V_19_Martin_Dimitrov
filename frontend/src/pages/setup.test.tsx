import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { FakeEventSource } from '../test/FakeEventSource'
import { business, channels, noContent, problem, renderApp, stubApi } from '../test/render'

beforeEach(() => FakeEventSource.install())

describe('setup', () => {
  it('logs in after the registration and shows the API key once', async () => {
    const user = userEvent.setup()
    let session = false
    stubApi({
      'GET /business': () => (session ? business : problem(401, 'Missing or invalid credentials')),
      'POST /businesses': { businessId: 'b1', apiKey: 'nf_new_key' },
      'POST /session': ({ form }) => {
        session = form.get('email') === 'owner@acme.com' && form.get('password') === 'long-password'
        return noContent()
      },
      'GET /channels': channels,
    })
    renderApp('/register')
    await user.type(screen.getByLabelText('Invite code'), 'welcome')
    await user.type(screen.getByLabelText('Company name'), 'Acme')
    await user.type(screen.getByLabelText('Email'), 'owner@acme.com')
    await user.type(screen.getByLabelText('Password'), 'long-password')
    await user.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByText('nf_new_key')).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'Copy' }))
    expect(await screen.findByRole('button', { name: 'Copied' })).toBeVisible()
    expect(await navigator.clipboard.readText()).toBe('nf_new_key')

    await user.click(screen.getByRole('button', { name: 'Next' }))
    expect(await screen.findByRole('heading', { name: 'Send email from Gmail' })).toHaveFocus()
    expect(screen.queryByText('nf_new_key')).not.toBeInTheDocument()
  })

  it('can be skipped step by step', async () => {
    stubApi({ 'GET /business': business, 'GET /channels': channels })
    renderApp('/setup')

    await userEvent.click(await screen.findByRole('button', { name: 'Next' }))
    for (const title of ['Send email from Gmail', 'Connect Discord', 'Connect Telegram']) {
      await screen.findByRole('heading', { name: title })
      await userEvent.click(screen.getByRole('button', { name: 'Skip this step' }))
    }
    expect(await screen.findAllByRole('switch')).toHaveLength(4)
    expect(screen.queryByRole('button', { name: 'Send test' })).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Finish' }))

    expect(await screen.findByRole('heading', { name: 'Overview' })).toBeVisible()
  })

  it('saves the Gmail account and opens the next step', async () => {
    let saved: unknown
    stubApi({
      'GET /business': business,
      'GET /channels': channels,
      'PUT /channels/EMAIL': ({ json }) => {
        saved = json
        return { channel: 'EMAIL', enabled: true, hasCredential: true, gmailAddress: 'shop@gmail.com' }
      },
    })
    renderApp('/setup?step=2')

    await userEvent.type(await screen.findByLabelText('Gmail address'), 'shop@gmail.com')
    await userEvent.type(screen.getByLabelText('App password'), 'abcd abcd abcd abcd')
    await userEvent.click(screen.getByRole('button', { name: 'Save and turn on' }))

    expect(await screen.findByRole('heading', { name: 'Connect Discord' })).toBeVisible()
    expect(saved).toEqual({
      enabled: true,
      gmailAddress: 'shop@gmail.com',
      gmailAppPassword: 'abcd abcd abcd abcd',
    })
  })

  it('stays on the step when the credential is rejected', async () => {
    stubApi({
      'GET /business': business,
      'GET /channels': channels,
      'PUT /channels/TELEGRAM': problem(400, 'Invalid credential for TELEGRAM'),
    })
    renderApp('/setup?step=4')

    await userEvent.type(await screen.findByLabelText('Bot token'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Save and turn on' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid credential for TELEGRAM')
    expect(screen.getByRole('heading', { name: 'Connect Telegram' })).toBeVisible()
  })

  it('offers a test for every channel that is on and turns on others', async () => {
    let settings = channels.map((channel) => ({ ...channel, enabled: channel.channel === 'DISCORD' }))
    stubApi({
      'GET /business': business,
      'GET /channels': () => settings,
      'PUT /channels/EMAIL': () => {
        settings = settings.map((channel) => ({ ...channel, enabled: channel.enabled || channel.channel === 'EMAIL' }))
        return {}
      },
    })
    renderApp('/setup?step=5')

    expect(await screen.findByRole('region', { name: 'Test for Discord' })).toBeVisible()
    expect(screen.getAllByRole('button', { name: 'Send test' })).toHaveLength(1)
    await userEvent.click(screen.getByRole('switch', { name: 'Email' }))

    expect(await screen.findByRole('region', { name: 'Test for Email' })).toBeVisible()
    expect(screen.getAllByRole('button', { name: 'Send test' })).toHaveLength(2)
  })

  it('sends a test message and follows its status', async () => {
    let status = 'PENDING'
    let sent: unknown
    stubApi({
      'GET /business': business,
      'GET /channels': channels.map((settings) => ({ ...settings, enabled: settings.channel === 'TELEGRAM' })),
      'POST /notifications': ({ json }) => {
        sent = json
        return { notifications: [{ id: 'n1' }] }
      },
      'GET /timeline/n1': () => ({
        notification: { status },
        attempts: status === 'FAILED' ? [{ number: 1, error: 'Bad Request: chat not found' }] : [],
      }),
    })
    renderApp('/setup?step=5')

    await userEvent.type(await screen.findByLabelText('Chat id'), '42')
    await userEvent.click(screen.getByRole('button', { name: 'Send test' }))
    expect(await screen.findByText('Waiting')).toBeVisible()
    expect(sent).toMatchObject({ channels: [{ channel: 'TELEGRAM', recipient: '42' }] })

    status = 'FAILED'
    FakeEventSource.emit('status')

    expect(await screen.findByText('Failed')).toBeVisible()
    expect(screen.getByText('Bad Request: chat not found')).toBeVisible()
  })
})
