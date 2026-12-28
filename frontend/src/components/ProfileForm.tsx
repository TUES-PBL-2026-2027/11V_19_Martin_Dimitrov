import { useMutation, useQueryClient } from '@tanstack/react-query'
import { notiflow, type Business } from '../api/notiflow'
import { sessionQuery } from '../api/session'
import { Field, TextField } from './Field'
import { Form } from './Form'

export function ProfileForm({ business }: { business: Business }) {
  const queryClient = useQueryClient()
  const save = useMutation({
    mutationFn: notiflow.updateProfile,
    onSuccess: (saved) => queryClient.setQueryData(sessionQuery.queryKey, saved),
  })

  return (
    <Form
      mutation={save}
      submitLabel="Save changes"
      successMessage="Changes saved"
      onSubmit={(values) =>
        save.mutate({
          companyName: String(values.get('companyName')),
          messagePrefix: String(values.get('messagePrefix')),
          messageSuffix: String(values.get('messageSuffix')),
          allowedOrigins: String(values.get('allowedOrigins')).split(/\s+/).filter(Boolean),
        })
      }
    >
      <Field label="Company name" name="companyName" defaultValue={business.companyName} maxLength={200} required />
      <TextField
        label="Prefix"
        name="messagePrefix"
        rows={2}
        maxLength={200}
        defaultValue={business.messagePrefix}
        hint="Added before every email, Telegram and Discord message, exactly as written. End it with a space or a new line."
      />
      <TextField
        label="Suffix"
        name="messageSuffix"
        rows={2}
        maxLength={200}
        defaultValue={business.messageSuffix}
        hint="Added after every message. Start it with a space or a new line."
      />
      <TextField
        label="Allowed origins"
        name="allowedOrigins"
        rows={3}
        defaultValue={business.allowedOrigins.join('\n')}
        hint="The websites that may show the in-app inbox, one per line, such as https://shop.example.com. No slash at the end."
      />
    </Form>
  )
}
