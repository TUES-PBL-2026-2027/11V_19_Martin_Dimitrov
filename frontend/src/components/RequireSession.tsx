import { useQuery } from '@tanstack/react-query'
import { Navigate, Outlet, useLocation } from 'react-router'
import { sessionQuery } from '../api/session'
import { AccountPage } from './AccountPage'
import { QueryState } from './QueryState'
import styles from './RequireSession.module.css'

export function RequireSession() {
  const session = useQuery(sessionQuery)
  const location = useLocation()

  if (session.data) {
    return <Outlet />
  }
  if (session.data === null) {
    return <Navigate to="/login" state={{ from: location.pathname + location.search }} replace />
  }
  if (session.error) {
    return (
      <AccountPage title="Notiflow is not available">
        <QueryState query={session} />
      </AccountPage>
    )
  }
  return (
    <main className={styles.loading}>
      <QueryState query={session} />
    </main>
  )
}
