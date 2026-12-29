import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useSearchParams } from 'react-router'
import { channelsQuery, newApiKeyQuery } from '../api/queries'
import { useLiveUpdates } from '../api/useLiveUpdates'
import { ApiKey } from '../components/ApiKey'
import { ChannelCard } from '../components/ChannelCard'
import { ChannelForm } from '../components/ChannelForm'
import type { ExternalChannel } from '../components/channels'
import { focus } from '../components/focus'
import { Logo } from '../components/Logo'
import { QueryState } from '../components/QueryState'
import { TestMessage } from '../components/TestMessage'
import styles from './SetupPage.module.css'

const titles = [
  'Save your API key',
  'Send email from Gmail',
  'Connect Discord',
  'Connect Telegram',
  'Send a test message',
]
const channelSteps: Record<number, ExternalChannel> = { 2: 'EMAIL', 3: 'DISCORD', 4: 'TELEGRAM' }

export function SetupPage() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const step = Math.min(Math.max(Math.trunc(Number(params.get('step'))) || 1, 1), titles.length)
  const channel = channelSteps[step]

  const next = () => {
    queryClient.setQueryData(newApiKeyQuery.queryKey, null)
    if (step === titles.length) {
      void navigate('/')
    } else {
      setParams({ step: String(step + 1) })
    }
  }

  return (
    <div className={styles.page}>
      <main className={styles.sheet}>
        <Logo />
        <div>
          <div className={styles.steps} aria-hidden="true">
            {titles.map((title, index) => (
              <span key={title} className={index < step ? styles.done : undefined} />
            ))}
          </div>
          <p className={styles.progress}>
            Step {step} of {titles.length}
          </p>
          <title>Setup - Notiflow</title>
          <h1 key={step} ref={focus} tabIndex={-1}>
            {titles[step - 1]}
          </h1>
        </div>

        {step === 1 && (
          <>
            <p>Your own programs use this key to send notifications through Notiflow.</p>
            <ApiKey />
            <StepButton label="Next" onClick={next} />
          </>
        )}
        {channel && <ChannelStep key={channel} channel={channel} onNext={next} />}
        {step === titles.length && <TestStep onNext={next} />}
      </main>
    </div>
  )
}

function ChannelStep({ channel, onNext }: { channel: ExternalChannel; onNext: () => void }) {
  const channels = useQuery(channelsQuery)
  const settings = channels.data?.find((candidate) => candidate.channel === channel)

  return (
    <>
      {settings ? (
        <ChannelForm channel={channel} settings={settings} onSaved={onNext} />
      ) : (
        <QueryState query={channels} />
      )}
      <StepButton label={settings?.hasCredential ? 'Next' : 'Skip this step'} onClick={onNext} />
    </>
  )
}

function TestStep({ onNext }: { onNext: () => void }) {
  useLiveUpdates()
  const channels = useQuery(channelsQuery)

  return (
    <>
      <h2>Channels</h2>
      <p>You can send a test over every channel that is on.</p>
      {channels.data?.map((settings) => (
        <ChannelCard key={settings.channel} settings={settings}>
          {settings.enabled && <TestMessage channel={settings.channel} />}
        </ChannelCard>
      )) ?? <QueryState query={channels} />}
      <StepButton label="Finish" onClick={onNext} />
    </>
  )
}

function StepButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <button type="button" className={styles.next} onClick={onClick}>
      {label}
    </button>
  )
}
