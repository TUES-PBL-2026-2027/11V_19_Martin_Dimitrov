import { screen } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import type { Notification, StatusCount } from '../api/notiflow'
import { FakeEventSource } from '../test/FakeEventSource'
import { business, notification, renderApp, stubApi } from '../test/render'

beforeEach(() => FakeEventSource.install())

describe('overview', () => {
  it('shows the counts and the latest notifications and updates them live', async () => {
    let counts: StatusCount[] = []
    let latest: Notification[] = []
    stubApi({ 'GET /business': business, 'GET /statistics': () => counts, 'GET /timeline': () => latest })
    renderApp('/')
    expect(await screen.findByText(/Nothing has been sent yet/)).toBeVisible()

    counts = [
      { channel: 'EMAIL', status: 'SENT', count: 7 },
      { channel: 'EMAIL', status: 'FAILED', count: 2 },
      { channel: 'DISCORD', status: 'SENT', count: 1 },
    ]
    latest = [notification]
    FakeEventSource.emit('status')

    expect(await screen.findByRole('link', { name: /Order shipped/ })).toHaveAttribute('href', '/notifications/n1')
    expect(await screen.findByText('10')).toBeVisible()
    expect(screen.getByText('9')).toBeVisible()
    expect(screen.getByRole('link', { name: 'Failed 2' })).toHaveAttribute(
      'href',
      '/notifications?channel=EMAIL&status=FAILED',
    )
  })
})
