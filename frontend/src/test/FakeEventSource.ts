import { act } from '@testing-library/react'
import { vi } from 'vitest'

/** Replaces the browser's EventSource. Tests send the events themselves. */
export class FakeEventSource extends EventTarget {
  static readonly CLOSED = 2
  static current: FakeEventSource | undefined

  readyState = 1

  constructor(readonly url: string) {
    super()
    FakeEventSource.current = this
  }

  static install() {
    FakeEventSource.current = undefined
    vi.stubGlobal('EventSource', FakeEventSource)
  }

  static emit(type: string) {
    act(() => {
      FakeEventSource.current?.dispatchEvent(new Event(type))
    })
  }

  close() {
    this.readyState = FakeEventSource.CLOSED
  }
}
