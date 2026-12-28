import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { notiflow } from '../api/notiflow'
import { newApiKeyQuery } from '../api/queries'
import { useLogin } from '../api/session'
import { AccountPage } from '../components/AccountPage'
import { Field } from '../components/Field'
import { Form } from '../components/Form'

export function RegisterPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const login = useLogin()
  const register = useMutation({
    mutationFn: notiflow.register,
    onSuccess: async ({ apiKey }, { loginEmail, password }) => {
      // Without a session the setup asks for the login.
      await login.mutateAsync({ email: loginEmail, password }).catch(() => undefined)
      queryClient.setQueryData(newApiKeyQuery.queryKey, apiKey)
      await navigate('/setup')
    },
  })

  return (
    <AccountPage title="Create an account">
      <Form
        mutation={register}
        submitLabel="Create account"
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
      </Form>
      <p>
        Already have an account? <Link to="/login">Log in</Link>
      </p>
    </AccountPage>
  )
}
