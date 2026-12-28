import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderHook } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { FakeEventSource } from '../test/FakeEventSource'
import { useLiveUpdates } from './useLiveUpdates'

const queryClient = new QueryClient()
const reload = vi.spyOn(queryClient, 'invalidateQueries')

beforeEach(() => {
  vi.useFakeTimers()
  reload.mockClear()
  FakeEventSource.install()
})

afterEach(() => vi.useRealTimers())

function start() {
  return renderHook(useLiveUpdates, {
    wrapper: ({ children }) => <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>,
  })
}

it('reloads once for several changes in a moment', () => {
  start()

  FakeEventSource.emit('status')
  FakeEventSource.emit('status')
  vi.advanceTimersByTime(300)

  expect(reload).toHaveBeenCalledTimes(1)
})

it('connects again after an error answer, until the page is closed', () => {
  const { unmount } = start()
  const first = FakeEventSource.current

  first?.close()
  FakeEventSource.emit('error')
  vi.advanceTimersByTime(5000)
  const second = FakeEventSource.current
  expect(second).not.toBe(first)

  unmount()
  expect(second?.readyState).toBe(FakeEventSource.CLOSED)
})
