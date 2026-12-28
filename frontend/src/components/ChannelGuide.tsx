import type { ReactNode } from 'react'
import styles from './ChannelGuide.module.css'
import type { ExternalChannel } from './channels'

const guides = {
  EMAIL: (
    <>
      <p>
        We recommend a separate Gmail account only for notifications, so your personal mailbox stays private and its
        sending limit stays free.
      </p>
      <ol>
        <li>
          Turn on 2-step verification in the{' '}
          <a href="https://myaccount.google.com/security" target="_blank" rel="noreferrer">
            security settings of the Google account
          </a>
          .
        </li>
        <li>
          Open{' '}
          <a href="https://myaccount.google.com/apppasswords" target="_blank" rel="noreferrer">
            app passwords
          </a>{' '}
          and create one with the name Notiflow.
        </li>
        <li>Copy the 16 letters. This is not your normal Google password.</li>
      </ol>
    </>
  ),
  DISCORD: (
    <ol>
      <li>In Discord, open the settings of the channel that should get the messages.</li>
      <li>Choose Integrations, then Webhooks, then New Webhook.</li>
      <li>Select the new webhook and choose Copy Webhook URL.</li>
    </ol>
  ),
  TELEGRAM: (
    <>
      <ol>
        <li>
          In Telegram, open{' '}
          <a href="https://t.me/BotFather" target="_blank" rel="noreferrer">
            @BotFather
          </a>{' '}
          and send <code>/newbot</code>.
        </li>
        <li>Choose a name and a username for the bot.</li>
        <li>Copy the token from the answer. It looks like 123456789:ABC…</li>
      </ol>
      <p>
        Every message needs the chat id of the person who gets it, not a phone number or a name. A bot cannot write
        first: the person must open your bot and send it a message before you can reach them.
      </p>
    </>
  ),
} satisfies Record<ExternalChannel, ReactNode>

export function ChannelGuide({ channel }: { channel: ExternalChannel }) {
  return <div className={styles.guide}>{guides[channel]}</div>
}
