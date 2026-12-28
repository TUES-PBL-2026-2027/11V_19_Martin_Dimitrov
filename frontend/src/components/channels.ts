import type { Channel } from '../api/notiflow'

export const channelNames: Record<Channel, string> = {
  EMAIL: 'Email',
  TELEGRAM: 'Telegram',
  DISCORD: 'Discord',
  IN_APP: 'In-app inbox',
}

export const allChannels = Object.keys(channelNames) as Channel[]

/** The channels that need an account outside Notiflow. */
export type ExternalChannel = Exclude<Channel, 'IN_APP'>
