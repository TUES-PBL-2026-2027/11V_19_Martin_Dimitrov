import type { Channel } from '../api/notiflow'

export const channelNames: Record<Channel, string> = {
  EMAIL: 'Email',
  TELEGRAM: 'Telegram',
  DISCORD: 'Discord',
  IN_APP: 'In-app inbox',
}

/** The channels that need an account outside Notiflow. */
export type ExternalChannel = Exclude<Channel, 'IN_APP'>
