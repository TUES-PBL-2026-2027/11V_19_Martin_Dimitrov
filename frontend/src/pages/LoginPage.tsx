import { useQuery } from '@tanstack/react-query'
import { Link, Navigate, useLocation } from 'react-router'
import { sessionQuery, useLogin } from '../api/session'
import { AccountPage } from '../components/AccountPage'
import { Field } from '../components/Field'
import { Form } from '../components/Form'

export function LoginPage() {
  const session = useQuery(sessionQuery)
  const login = useLogin()
  const location = useLocation() as { state: { from?: string } | null }

  if (session.data) {
    return <Navigate to={location.state?.from ?? '/'} replace />
  }

  return (
    <AccountPage title="Log in">
      <Form
        error={login.error}
        onSubmit={(values) =>
          login.mutate({ email: String(values.get('email')), password: String(values.get('password')) })
        }
      >
        <Field label="Email" name="email" type="email" autoComplete="username" required />
        <Field label="Password" name="password" type="password" autoComplete="current-password" required />
        <button className="primary" disabled={login.isPending}>
          Log in
        </button>
      </Form>
      <p>
        New here? <Link to="/register">Create an account</Link>
      </p>
    </AccountPage>
  )
}
