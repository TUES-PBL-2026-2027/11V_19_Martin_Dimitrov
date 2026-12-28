import { useQuery } from '@tanstack/react-query'
import { Navigate, Outlet, useLocation } from 'react-router'
import { sessionQuery } from '../api/session'
import { QueryState } from './QueryState'

export function RequireSession() {
  const session = useQuery(sessionQuery)
  const location = useLocation()

  if (session.data === undefined) {
    return <QueryState query={session} />
  }
  return session.data ? <Outlet /> : <Navigate to="/login" state={{ from: location.pathname }} replace />
}
