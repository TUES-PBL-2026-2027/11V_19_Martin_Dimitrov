import styles from './Logo.module.css'

export function Logo() {
  return (
    <p className={styles.logo}>
      <img src="/favicon.svg" alt="" width="28" height="28" />
      Notiflow
    </p>
  )
}
