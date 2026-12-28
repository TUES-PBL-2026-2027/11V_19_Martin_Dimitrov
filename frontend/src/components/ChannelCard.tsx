import { useMutation, useQueryClient } from '@tanstack/react-query'
import { notiflow, type ChannelSettings } from '../api/notiflow'
import { channelsQuery } from '../api/queries'
import styles from './ChannelCard.module.css'
import { ChannelForm } from './ChannelForm'
import { channelNames } from './channels'
import { ConfirmButton } from './ConfirmButton'
import { ErrorMessage } from './ErrorMessage'

export function ChannelCard({ settings }: { settings: ChannelSettings }) {
  const { channel, enabled, hasCredential, gmailAddress } = settings
  const queryClient = useQueryClient()
  const onSuccess = () => queryClient.invalidateQueries(channelsQuery)
  const toggle = useMutation({
    mutationFn: () => notiflow.updateChannel(channel, { enabled: !enabled }),
    onSuccess,
  })
  const removeGmail = useMutation({ mutationFn: notiflow.removeGmailAccount, onSuccess })

  return (
    <section className={styles.card} data-channel={channel}>
      <h3>{channelNames[channel]}</h3>
      <label className={styles.toggle}>
        <input
          type="checkbox"
          role="switch"
          aria-label={channelNames[channel]}
          checked={enabled}
          disabled={toggle.isPending}
          onChange={() => toggle.mutate()}
        />
        {enabled ? 'On' : 'Off'}
      </label>
      <p className={styles.description}>{describe(settings)}</p>
      <ErrorMessage error={toggle.error} />
      {channel !== 'IN_APP' && (
        <details>
          <summary>{hasCredential ? 'Change the connection' : 'Connect'}</summary>
          <div className={styles.connection}>
            <ChannelForm channel={channel} settings={settings} />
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

function describe({ channel, hasCredential, gmailAddress }: ChannelSettings) {
  switch (channel) {
    case 'EMAIL':
      return gmailAddress ? `Sent from ${gmailAddress}.` : 'Sent from the Notiflow address. Connect Gmail to use your own.'
    case 'IN_APP':
      return 'Shown inside your own website or app. It needs no connection.'
    default:
      return hasCredential ? 'Connected.' : 'Not connected yet.'
  }
}
