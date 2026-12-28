import { request } from './client'

export type Channel = 'EMAIL' | 'TELEGRAM' | 'DISCORD' | 'IN_APP'
export type Status = 'PENDING' | 'SENDING' | 'RETRYING' | 'SENT' | 'FAILED'

export interface Profile {
  companyName: string
  messagePrefix: string
  messageSuffix: string
  allowedOrigins: string[]
}

export interface Business extends Profile {
  id: string
  loginEmail: string
  apiKeyPrefix: string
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

export interface ChannelSettings {
  channel: Channel
  enabled: boolean
  hasCredential: boolean
  gmailAddress: string | null
}

export interface ChannelUpdate {
  enabled: boolean
  credential?: string
  gmailAddress?: string
  gmailAppPassword?: string
}

export interface Message {
  subject: string
  body: string
}

export interface TemplateContent {
  subject?: string | null
  body: string
}

export interface TemplateDraft {
  name: string
  isDefault: boolean
  contents: Partial<Record<Channel, TemplateContent>>
}

export interface Template extends TemplateDraft {
  id: string
}

export interface Notification {
  id: string
  channel: Channel
  recipient: string | null
  subject: string | null
  body: string
  status: Status
  createdAt: string
  updatedAt: string
}

export interface Attempt {
  number: number
  outcome: 'SENT' | 'TEMPORARY_FAILURE' | 'PERMANENT_FAILURE' | 'LEASE_EXPIRED'
  error: string | null
  attemptedAt: string
}

export interface NotificationDetails {
  notification: Notification
  attempts: Attempt[]
}

export interface StatusCount {
  channel: Channel
  status: Status
  count: number
}

export interface NotificationFilter {
  channel: string
  status: string
  page: number
  size: number
}

export const notiflow = {
  register: (registration: Registration) =>
    request<{ businessId: string; apiKey: string }>('POST', '/businesses', { json: registration }),
  login: (credentials: Credentials) =>
    request('POST', '/session', { form: new URLSearchParams({ ...credentials }) }),
  logout: () => request('DELETE', '/session'),

  getBusiness: () => request<Business>('GET', '/business'),
  updateProfile: (profile: Profile) => request<Business>('PUT', '/business', { json: profile }),
  rotateApiKey: () => request<{ apiKey: string }>('POST', '/business/api-key/rotate'),

  getChannels: () => request<ChannelSettings[]>('GET', '/channels'),
  updateChannel: (channel: Channel, update: ChannelUpdate) =>
    request<ChannelSettings>('PUT', `/channels/${channel}`, { json: update }),
  removeGmailAccount: () => request('DELETE', '/channels/EMAIL/gmail-account'),

  getTemplates: () => request<Template[]>('GET', '/templates'),
  getTemplate: (id: string) => request<Template>('GET', `/templates/${id}`),
  createTemplate: (draft: TemplateDraft) => request<Template>('POST', '/templates', { json: draft }),
  updateTemplate: (id: string, draft: TemplateDraft) => request<Template>('PUT', `/templates/${id}`, { json: draft }),
  deleteTemplate: (id: string) => request('DELETE', `/templates/${id}`),

  send: (channel: Channel, recipient: string | null, message: Message) =>
    request<{ notifications: { id: string }[] }>('POST', '/notifications', {
      headers: { 'Idempotency-Key': `dashboard-${channel}-${Date.now()}` },
      json: { channels: [{ channel, recipient }], message },
    }),
  getNotifications: ({ channel, status, page, size }: NotificationFilter) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (channel) params.set('channel', channel)
    if (status) params.set('status', status)
    return request<Notification[]>('GET', `/timeline?${params}`)
  },
  getStatistics: () => request<StatusCount[]>('GET', '/statistics'),
  getNotification: (id: string) => request<NotificationDetails>('GET', `/timeline/${id}`),
}
