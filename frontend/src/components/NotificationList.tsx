import { Link } from 'react-router'
import type { Notification } from '../api/notiflow'
import { ChannelTag } from './ChannelTag'
import styles from './NotificationList.module.css'
import { StatusBadge } from './StatusBadge'
import { Time } from './Time'

export function NotificationList({ notifications }: { notifications: Notification[] }) {
  return (
    <ul className={styles.list}>
      {notifications.map(({ id, channel, recipient, subject, body, status, createdAt }) => (
        <li key={id}>
          <Link to={`/notifications/${id}`} className={styles.item}>
            <span className={styles.channel}>
              <ChannelTag channel={channel} />
            </span>
            <span className={styles.text}>
              <strong>{subject ?? body}</strong>
              <span className={styles.recipient}>{recipient}</span>
            </span>
            <span className={styles.status}>
              <StatusBadge status={status} />
            </span>
            <span className={styles.time}>
              <Time value={createdAt} />
            </span>
          </Link>
        </li>
      ))}
    </ul>
  )
}
