import type { ReactNode } from 'react'
import styles from './AccountPage.module.css'
import { FlowArt } from './FlowArt'
import { Logo } from './Logo'

/** The frame of the pages that need no session. */
export function AccountPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className={styles.page}>
      <main className={styles.sheet}>
        <Logo />
        <h1>{title}</h1>
        {children}
      </main>
      <div className={styles.art}>
        <FlowArt />
      </div>
    </div>
  )
}
