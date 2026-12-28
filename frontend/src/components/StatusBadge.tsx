import type { Status } from '../api/notiflow'
import { statusNames } from './statuses'
import styles from './StatusBadge.module.css'

export function StatusBadge({ status }: { status: Status }) {
  return <span className={`${styles.badge} ${styles[status]}`}>{statusNames[status]}</span>
}
