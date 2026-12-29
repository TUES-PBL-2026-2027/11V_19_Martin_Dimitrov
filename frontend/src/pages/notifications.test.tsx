import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it } from 'vitest'
import { FakeEventSource } from '../test/FakeEventSource'
import { business, notification, problem, renderApp, stubApi } from '../test/render'

function many(count: number) {
  return Array.from({ length: count }, (_, index) => ({ ...notification, id: `n${index}` }))
}

beforeEach(() => FakeEventSource.install())

describe('notifications', () => {
  it('filters by channel and status', async () => {
    const calls = stubApi({ 'GET /business': business, 'GET /timeline': [] })
    renderApp('/notifications?page=3')

    await userEvent.selectOptions(await screen.findByLabelText('Channel'), 'Email')
    await userEvent.selectOptions(screen.getByLabelText('Status'), 'Failed')

    expect(await screen.findByText('No notifications found.')).toBeVisible()
    await waitFor(() => expect(calls).toContain('GET /timeline?page=0&size=20&channel=EMAIL&status=FAILED'))
  })

  it('opens older pages until the last one', async () => {
    const pages = [many(20), many(3)]
    let page = -1
    const calls = stubApi({
      'GET /business': business,
      'GET /timeline': () => {
        page = Number(new URLSearchParams(calls.at(-1)?.split('?')[1]).get('page'))
        return pages[page] ?? []
      },
    })
    renderApp('/notifications')

    const older = await screen.findByRole('button', { name: 'Older' })
    expect(screen.getByRole('button', { name: 'Newer' })).toBeDisabled()
    await expect.poll(() => older).toBeEnabled()
    await userEvent.click(older)

    expect(await screen.findByText('Page 2')).toBeVisible()
    await expect.poll(() => screen.getAllByRole('listitem')).toHaveLength(3)
    expect(older).toBeDisabled()
  })

  it('shows every delivery attempt with its error', async () => {
    stubApi({
      'GET /business': business,
      'GET /timeline/n1': {
        notification: { ...notification, status: 'FAILED' },
        attempts: [
          {
            number: 1,
            outcome: 'TEMPORARY_FAILURE',
            error: 'The email server is not available',
            attemptedAt: '2026-01-01T10:00:01Z',
          },
          {
            number: 2,
            outcome: 'PERMANENT_FAILURE',
            error: 'Gmail rejected the login.',
            attemptedAt: '2026-01-01T10:00:31Z',
          },
        ],
      },
    })
    renderApp('/notifications/n1')

    expect(await screen.findByText('The email server is not available')).toBeVisible()
    expect(screen.getByText('Gmail rejected the login.')).toBeVisible()
    expect(screen.getByText('maria@example.com')).toBeVisible()
  })

  it('shows the error for an unknown notification', async () => {
    stubApi({ 'GET /business': business, 'GET /timeline/n9': problem(404, 'Notification not found') })
    renderApp('/notifications/n9')

    expect(await screen.findByRole('alert')).toHaveTextContent('Notification not found')
  })
})
