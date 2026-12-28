import { useQuery } from '@tanstack/react-query'
import { sessionQuery } from '../api/session'

export function HomePage() {
  const session = useQuery(sessionQuery)

  return (
    <>
      <h1>Overview</h1>
      <p>You are logged in as {session.data?.loginEmail}.</p>
    </>
  )
}
