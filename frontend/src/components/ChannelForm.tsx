import { useMutation, useQueryClient } from '@tanstack/react-query'
import { notiflow, type ChannelSettings, type ChannelUpdate } from '../api/notiflow'
import { channelsQuery } from '../api/queries'
import { ChannelGuide } from './ChannelGuide'
import type { ExternalChannel } from './channels'
import { Field } from './Field'
import { Form } from './Form'

interface Props {
  channel: ExternalChannel
  settings: ChannelSettings
  onSaved?: () => void
}

export function ChannelForm({ channel, settings, onSaved }: Props) {
  const queryClient = useQueryClient()
  const save = useMutation({
    mutationFn: (credentials: Omit<ChannelUpdate, 'enabled'>) =>
      notiflow.updateChannel(channel, { enabled: true, ...credentials }),
    onSuccess: () => queryClient.invalidateQueries(channelsQuery),
  })
  const savedHint = settings.hasCredential ? 'One is saved. Enter a new one to replace it.' : undefined

  return (
    <>
      <ChannelGuide channel={channel} />
      <Form
        mutation={save}
        submitLabel="Save and turn on"
        successMessage="Saved"
        onSubmit={(values, form) =>
          save.mutate(Object.fromEntries(values), {
            onSuccess: () => {
              form.reset()
              onSaved?.()
            },
          })
        }
      >
        {channel === 'EMAIL' && (
          <>
            <Field
              label="Gmail address"
              name="gmailAddress"
              type="email"
              autoComplete="off"
              defaultValue={settings.gmailAddress ?? ''}
              required
            />
            <Field
              label="App password"
              name="gmailAppPassword"
              type="password"
              autoComplete="off"
              hint={savedHint}
              required
            />
          </>
        )}
        {channel === 'DISCORD' && (
          <Field label="Webhook URL" name="credential" type="url" autoComplete="off" hint={savedHint} required />
        )}
        {channel === 'TELEGRAM' && (
          <Field label="Bot token" name="credential" type="password" autoComplete="off" hint={savedHint} required />
        )}
      </Form>
    </>
  )
}
