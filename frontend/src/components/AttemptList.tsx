import type { Attempt } from '../api/notiflow'
import styles from './AttemptList.module.css'
import { Time } from './Time'

const outcomes: Record<Attempt['outcome'], string> = {
  SENT: 'Sent',
  TEMPORARY_FAILURE: 'Failed for now',
  PERMANENT_FAILURE: 'Failed for good',
  LEASE_EXPIRED: 'Timed out',
}

export function AttemptList({ attempts }: { attempts: Attempt[] }) {
  if (attempts.length === 0) {
    return <p>There was no attempt yet.</p>
  }
  return (
    <ol className={styles.attempts}>
      {attempts.map(({ number, outcome, error, attemptedAt }) => (
        <li key={number}>
          <strong>{outcomes[outcome]}</strong>
          <span className={styles.time}>
            <Time value={attemptedAt} />
          </span>
          {error && <p className={styles.error}>{error}</p>}
        </li>
      ))}
    </ol>
  )
}
