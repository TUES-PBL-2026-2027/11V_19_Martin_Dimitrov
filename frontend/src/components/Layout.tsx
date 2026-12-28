import { useQuery } from '@tanstack/react-query'
import { NavLink, Outlet } from 'react-router'
import { sessionQuery, useLogout } from '../api/session'
import { ErrorMessage } from './ErrorMessage'
import styles from './Layout.module.css'
import { Logo } from './Logo'

export function Layout() {
  const session = useQuery(sessionQuery)
  const logout = useLogout()

  return (
    <div className={styles.layout}>
      <header className={styles.header}>
        <Logo />
        <nav className={styles.nav} aria-label="Main">
          <NavLink to="/" end>
            Overview
          </NavLink>
          <NavLink to="/notifications">Notifications</NavLink>
          <NavLink to="/templates">Templates</NavLink>
          <NavLink to="/settings">Settings</NavLink>
        </nav>
        <div className={styles.account}>
          <p className={styles.company}>{session.data?.companyName}</p>
          <button type="button" onClick={() => logout.mutate()} disabled={logout.isPending}>
            Log out
          </button>
          <ErrorMessage error={logout.error} />
        </div>
      </header>
      <main className={styles.main}>
        <Outlet />
      </main>
    </div>
  )
}
