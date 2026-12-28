import type { Status } from '../api/notiflow'
import { statusNames } from './statuses'
import styles from './StatusBadge.module.css'

export function StatusBadge({ status, count }: { status: Status; count?: number }) {
  return (
    <span className={`${styles.badge} ${styles[status]}`}>
      {statusNames[status]} {count}
    </span>
  )
}
