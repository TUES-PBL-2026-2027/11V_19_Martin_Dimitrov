import type { Status } from '../api/notiflow'

export const statusNames: Record<Status, string> = {
  PENDING: 'Waiting',
  SENDING: 'Sending',
  RETRYING: 'Trying again',
  SENT: 'Sent',
  FAILED: 'Failed',
}

export const allStatuses = Object.keys(statusNames) as Status[]
