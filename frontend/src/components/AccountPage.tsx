import type { ReactNode } from 'react'
import styles from './AccountPage.module.css'
import { FlowArt } from './FlowArt'
import { Logo } from './Logo'
import { PageTitle } from './PageTitle'

/** The frame of the pages that need no session. */
export function AccountPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className={styles.page}>
      <main className={styles.sheet}>
        <Logo />
        <PageTitle>{title}</PageTitle>
        {children}
      </main>
      <div className={styles.art}>
        <FlowArt />
      </div>
    </div>
  )
}
