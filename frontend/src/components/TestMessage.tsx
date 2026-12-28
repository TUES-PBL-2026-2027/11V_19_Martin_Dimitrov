import { useMutation, useQuery } from '@tanstack/react-query'
import { notiflow, type Channel } from '../api/notiflow'
import { notificationQuery } from '../api/queries'
import { sessionQuery } from '../api/session'
import { channelNames } from './channels'
import { ErrorMessage } from './ErrorMessage'
import { Field } from './Field'
import { Form } from './Form'
import { StatusBadge } from './StatusBadge'
import styles from './TestMessage.module.css'

const MESSAGE = { subject: 'Test from Notiflow', body: 'This is a test message from Notiflow.' }

export function TestMessage({ channel }: { channel: Channel }) {
  const send = useMutation({
    mutationFn: (recipient: string | null) => notiflow.send(channel, recipient, MESSAGE),
  })
  const sentId = send.data?.notifications[0]?.id

  return (
    <section className={styles.test} data-channel={channel}>
      <h2>{channelNames[channel]}</h2>
      <Form
        mutation={send}
        submitLabel="Send test"
        onSubmit={(values) => send.mutate(values.get('recipient') as string | null)}
      >
        <Recipient channel={channel} />
      </Form>
      {sentId && <LiveStatus id={sentId} />}
    </section>
  )
}

function Recipient({ channel }: { channel: Channel }) {
  const loginEmail = useQuery(sessionQuery).data?.loginEmail

  switch (channel) {
    case 'EMAIL':
      return <Field label="Send to" name="recipient" type="email" defaultValue={loginEmail} required />
    case 'TELEGRAM':
      return (
        <Field
          label="Chat id"
          name="recipient"
          required
          hint={
            <>
              First send any message to your bot. To find your chat id, write to{' '}
              <a href="https://t.me/userinfobot" target="_blank" rel="noreferrer">
                @userinfobot
              </a>
              .
            </>
          }
        />
      )
    case 'IN_APP':
      return (
        <Field label="User id" name="recipient" defaultValue="test-user" hint="The id of a user in your app" required />
      )
    case 'DISCORD':
      return null
  }
}

function LiveStatus({ id }: { id: string }) {
  const { data, error } = useQuery(notificationQuery(id))
  const lastError = data?.attempts.at(-1)?.error

  return (
    <div role="status" className={styles.status}>
      {data && <StatusBadge status={data.notification.status} />}
      {lastError && <p className={styles.reason}>{lastError}</p>}
      <ErrorMessage error={error} />
    </div>
  )
}
