import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { channelsQuery } from '../api/queries'
import { sessionQuery } from '../api/session'
import { ApiKey } from '../components/ApiKey'
import { ChannelCard } from '../components/ChannelCard'
import { PageTitle } from '../components/PageTitle'
import { ProfileForm } from '../components/ProfileForm'
import { QueryState } from '../components/QueryState'
import styles from './SettingsPage.module.css'

export function SettingsPage() {
  const business = useQuery(sessionQuery).data
  const channels = useQuery(channelsQuery)

  return (
    <div className={styles.page}>
      <PageTitle>Settings</PageTitle>
      <section className={styles.section}>
        <h2>Channels</h2>
        {channels.data?.map((settings) => <ChannelCard key={settings.channel} settings={settings} />) ?? (
          <QueryState query={channels} />
        )}
        <p>
          <Link to="/setup?step=5">Send a test message</Link>
        </p>
      </section>
      <section className={styles.section}>
        <h2>Company profile</h2>
        {business && <ProfileForm business={business} />}
      </section>
      <section className={styles.section}>
        <h2>API key</h2>
        <ApiKey />
      </section>
    </div>
  )
}
