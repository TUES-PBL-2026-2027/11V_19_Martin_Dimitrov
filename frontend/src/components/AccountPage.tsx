import type { ReactNode } from 'react'
import styles from './AccountPage.module.css'
import { Logo } from './Logo'

/** The frame of the pages that need no session. */
export function AccountPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className={styles.page}>
      <Logo />
      <h1>{title}</h1>
      {children}
    </main>
  )
}
