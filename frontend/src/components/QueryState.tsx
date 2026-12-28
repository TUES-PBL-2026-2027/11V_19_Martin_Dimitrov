import type { UseQueryResult } from '@tanstack/react-query'
import { ErrorMessage } from './ErrorMessage'
import styles from './QueryState.module.css'

/** Shown while a query has no data yet. */
export function QueryState({ query }: { query: UseQueryResult }) {
  if (!query.error) {
    return (
      <p className={styles.loading} role="status">
        Loading…
      </p>
    )
  }
  return (
    <div className={styles.failed}>
      <ErrorMessage error={query.error} />
      <button type="button" onClick={() => void query.refetch()}>
        Try again
      </button>
    </div>
  )
}
