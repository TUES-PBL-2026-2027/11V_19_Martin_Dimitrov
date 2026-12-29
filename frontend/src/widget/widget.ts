import { createBell } from './bell'
import type { GetToken } from './inbox'

const script = document.currentScript as HTMLScriptElement
const page = window as unknown as Record<string, GetToken>

// The function is looked up at each call, so the page may define it after this script.
const getToken = () => page[script.dataset.getToken ?? '']?.() ?? Promise.reject(new Error('data-get-token is wrong'))

script.after(createBell(new URL(script.src).origin, getToken))
