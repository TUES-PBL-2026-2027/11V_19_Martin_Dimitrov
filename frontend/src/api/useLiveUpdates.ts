import { useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'

const REFRESH_DELAY = 300
const RECONNECT_DELAY = 5000

/** Reloads the notifications on the page when the backend reports a new status. */
export function useLiveUpdates() {
  const queryClient = useQueryClient()

  useEffect(() => {
    let source: EventSource
    let refreshTimer: number | undefined
    let reconnectTimer: number | undefined

    // One message changes its status several times in a moment, so the changes are collected.
    const refresh = () => {
      refreshTimer ??= window.setTimeout(() => {
        refreshTimer = undefined
        void queryClient.invalidateQueries({ queryKey: ['notifications'] })
      }, REFRESH_DELAY)
    }
    const connect = () => {
      source = new EventSource('/api/v1/timeline/events')
      source.addEventListener('open', refresh)
      source.addEventListener('status', refresh)
      source.addEventListener('error', () => {
        // The browser reconnects after a lost connection, but not after an error answer.
        if (source.readyState === EventSource.CLOSED) {
          refresh()
          reconnectTimer = window.setTimeout(connect, RECONNECT_DELAY)
        }
      })
    }
    connect()

    return () => {
      source.close()
      window.clearTimeout(refreshTimer)
      window.clearTimeout(reconnectTimer)
    }
  }, [queryClient])
}
