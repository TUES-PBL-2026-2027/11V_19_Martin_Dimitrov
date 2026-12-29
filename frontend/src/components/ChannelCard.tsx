import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useRef, type ReactNode } from 'react'
import { notiflow, type Channel, type ChannelSettings } from '../api/notiflow'
import { channelsQuery } from '../api/queries'
import styles from './ChannelCard.module.css'
import { ChannelForm } from './ChannelForm'
import { channelNames } from './channels'
import { ConfirmButton } from './ConfirmButton'
import { ErrorMessage } from './ErrorMessage'
import { Switch } from './Switch'

export function ChannelCard({ settings, children }: { settings: ChannelSettings; children?: ReactNode }) {
  const { channel, enabled, hasCredential, gmailAddress } = settings
  const connection = useRef<HTMLDetailsElement>(null)
  const queryClient = useQueryClient()
  const onSuccess = () => queryClient.invalidateQueries(channelsQuery)
  const toggle = useMutation({
    mutationFn: () => notiflow.updateChannel(channel, { enabled: !enabled }),
    onSuccess,
  })
  const removeGmail = useMutation({ mutationFn: notiflow.removeGmailAccount, onSuccess })

  const change = () => {
    const form = connection.current?.querySelector('form')
    // Turning on also saves what was typed. If something is missing, the browser points to the empty field.
    if (connection.current && form && !enabled && !hasCredential && needsForm(channel, form)) {
      connection.current.open = true
      form.requestSubmit()
    } else if (!toggle.isPending) {
      toggle.mutate()
    }
  }

  return (
    <section className={styles.card}>
      <h3>{channelNames[channel]}</h3>
      <Switch
        label={channelNames[channel]}
        checked={enabled}
        aria-disabled={toggle.isPending}
        onChange={change}
      />
      <p className={styles.description}>{describe(settings)}</p>
      <ErrorMessage error={toggle.error} />
      {children}
      {channel !== 'IN_APP' && (
        <details ref={connection}>
          <summary>{hasCredential ? 'Change the connection' : 'Connect'}</summary>
          <div className={styles.connection}>
            <ChannelForm channel={channel} settings={settings} onSaved={toggle.reset} />
            {gmailAddress && (
              <ConfirmButton label="Remove Gmail account" question="Remove the Gmail account?" mutation={removeGmail}>
                Notiflow deletes the saved address and app password. Emails are then sent from the Notiflow address.
              </ConfirmButton>
            )}
          </div>
        </details>
      )}
    </section>
  )
}

/** Email also works without a Gmail account, so its form counts only when it is filled in. */
function needsForm(channel: Channel, form: HTMLFormElement) {
  return channel !== 'EMAIL' || Boolean(new FormData(form).get('gmailAppPassword'))
}

function describe({ channel, hasCredential, gmailAddress }: ChannelSettings) {
  switch (channel) {
    case 'EMAIL':
      return gmailAddress
        ? `Sent from ${gmailAddress}.`
        : 'Sent from the Notiflow address. Connect Gmail to use your own.'
    case 'IN_APP':
      return 'Shown inside your own website or app. It needs no connection.'
    default:
      return hasCredential ? 'Connected.' : 'Not connected yet.'
  }
}
