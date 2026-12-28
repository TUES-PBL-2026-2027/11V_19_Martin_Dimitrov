import { useMutation } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { notiflow } from '../api/notiflow'
import { AccountPage } from '../components/AccountPage'
import { Field } from '../components/Field'
import { Form } from '../components/Form'

export function RegisterPage() {
  const navigate = useNavigate()
  const register = useMutation({
    mutationFn: notiflow.register,
    onSuccess: () => navigate('/login'),
  })

  return (
    <AccountPage title="Create an account">
      <Form
        error={register.error}
        onSubmit={(values) =>
          register.mutate({
            inviteCode: String(values.get('inviteCode')),
            loginEmail: String(values.get('loginEmail')),
            password: String(values.get('password')),
            companyName: String(values.get('companyName')),
            messagePrefix: '',
            messageSuffix: '',
          })
        }
      >
        <Field label="Invite code" name="inviteCode" autoComplete="off" required />
        <Field label="Company name" name="companyName" autoComplete="organization" maxLength={200} required />
        <Field label="Email" name="loginEmail" type="email" autoComplete="username" maxLength={254} required />
        <Field
          label="Password"
          name="password"
          type="password"
          autoComplete="new-password"
          minLength={10}
          maxLength={72}
          hint="10 to 72 characters"
          required
        />
        <button className="primary" disabled={register.isPending}>
          Create account
        </button>
      </Form>
      <p>
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </AccountPage>
  )
}
