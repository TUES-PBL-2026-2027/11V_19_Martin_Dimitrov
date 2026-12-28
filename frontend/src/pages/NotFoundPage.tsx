import { Link } from 'react-router'
import { PageTitle } from '../components/PageTitle'

export function NotFoundPage() {
  return (
    <>
      <PageTitle>Page not found</PageTitle>
      <p>
        This address does not exist. <Link to="/">Go to the overview</Link>
      </p>
    </>
  )
}
