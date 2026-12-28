import { request } from './client'

export interface Business {
  id: string
  loginEmail: string
  companyName: string
  messagePrefix: string
  messageSuffix: string
  apiKeyPrefix: string
  allowedOrigins: string[]
  createdAt: string
}

export interface Credentials {
  email: string
  password: string
}

export interface Registration {
  inviteCode: string
  loginEmail: string
  password: string
  companyName: string
  messagePrefix: string
  messageSuffix: string
}

export const notiflow = {
  register: (registration: Registration) =>
    request<{ businessId: string; apiKey: string }>('POST', '/businesses', { json: registration }),
  login: (credentials: Credentials) =>
    request('POST', '/session', { form: new URLSearchParams({ ...credentials }) }),
  logout: () => request('DELETE', '/session'),
  getBusiness: () => request<Business>('GET', '/business'),
}
