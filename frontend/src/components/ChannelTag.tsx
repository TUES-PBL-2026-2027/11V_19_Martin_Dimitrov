import type { Channel } from '../api/notiflow'
import { channelNames } from './channels'
import styles from './ChannelTag.module.css'

export function ChannelTag({ channel }: { channel: Channel }) {
  return (
    <span className={styles.tag}>
      {channelNames[channel]}
    </span>
  )
}
