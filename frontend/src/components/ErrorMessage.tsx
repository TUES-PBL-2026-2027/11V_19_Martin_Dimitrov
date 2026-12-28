import styles from './ErrorMessage.module.css'

export function ErrorMessage({ error }: { error: Error | null }) {
  return (
    error && (
      <p className={styles.error} role="alert">
        {error.message}
      </p>
    )
  )
}
