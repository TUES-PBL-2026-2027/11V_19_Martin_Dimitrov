import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { FakeEventSource } from '../test/FakeEventSource'
import { business, noContent, problem, renderApp, stubApi } from '../test/render'

const loggedOut = () => problem(401, 'Missing or invalid credentials')

beforeEach(() => FakeEventSource.install())

async function logIn() {
  await userEvent.type(await screen.findByLabelText('Email'), 'owner@acme.com')
  await userEvent.type(screen.getByLabelText('Password'), 'long-password')
  await userEvent.click(screen.getByRole('button', { name: 'Log in' }))
}

describe('login', () => {
  it('protects the dashboard and opens it after the login', async () => {
    let session = false
    stubApi({
      'GET /business': () => (session ? business : loggedOut()),
      'POST /session': ({ form }) => {
        session = form.get('email') === 'owner@acme.com' && form.get('password') === 'long-password'
        return noContent()
      },
    })
    renderApp('/')

    await logIn()

    expect(await screen.findByRole('heading', { name: 'Overview' })).toBeVisible()
    expect(screen.getByText('Acme')).toBeVisible()
  })

  it('returns to the page and its filters after the login', async () => {
    let session = false
    const calls = stubApi({
      'GET /business': () => (session ? business : loggedOut()),
      'GET /timeline': [],
      'POST /session': () => {
        session = true
        return noContent()
      },
    })
    renderApp('/notifications?channel=DISCORD')

    await logIn()

    expect(await screen.findByRole('heading', { name: 'Notifications' })).toBeVisible()
    await waitFor(() => expect(calls).toContain('GET /timeline?page=0&size=20&channel=DISCORD'))
  })

  it('shows why the login failed', async () => {
    stubApi({ 'GET /business': loggedOut, 'POST /session': loggedOut })
    renderApp('/login')

    await logIn()

    expect(await screen.findByRole('alert')).toHaveTextContent('Missing or invalid credentials')
    expect(screen.getByRole('button', { name: 'Log in' })).toHaveFocus()
  })

  it('returns to the login after the logout', async () => {
    stubApi({ 'GET /business': business, 'DELETE /session': noContent() })
    renderApp('/')

    await userEvent.click(await screen.findByRole('button', { name: 'Log out' }))

    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeVisible()
  })

  it('offers to try again when the backend is down', async () => {
    let down = true
    stubApi({ 'GET /business': () => (down ? problem(400, 'Out of order') : business) })
    renderApp('/')

    expect(await screen.findByRole('alert')).toHaveTextContent('Out of order')
    down = false
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByRole('heading', { name: 'Overview' })).toBeVisible()
  })
})

describe('registration', () => {
  async function register() {
    await userEvent.type(screen.getByLabelText('Invite code'), 'welcome')
    await userEvent.type(screen.getByLabelText('Company name'), 'Acme')
    await userEvent.type(screen.getByLabelText('Email'), 'owner@acme.com')
    await userEvent.type(screen.getByLabelText('Password'), 'long-password')
    await userEvent.click(screen.getByRole('button', { name: 'Create account' }))
  }

  it('shows the errors of the backend next to the fields', async () => {
    stubApi({
      'POST /businesses': problem(400, 'Invalid request content.', {
        loginEmail: 'must be a well-formed email address',
      }),
    })
    renderApp('/register')

    await register()

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid request content.')
    expect(screen.getByLabelText('Email')).toHaveAccessibleDescription('Email must be a well-formed email address')
  })
})
