import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { notificationsQuery, statisticsQuery } from '../api/queries'
import { useLiveUpdates } from '../api/useLiveUpdates'
import { ChannelFlow } from '../components/ChannelFlow'
import { NotificationList } from '../components/NotificationList'
import { PageTitle } from '../components/PageTitle'
import { QueryState } from '../components/QueryState'
import styles from './OverviewPage.module.css'

const LATEST = { channel: '', status: '', page: 0, size: 5 }

export function OverviewPage() {
  useLiveUpdates()
  const statistics = useQuery(statisticsQuery)
  const latest = useQuery(notificationsQuery(LATEST))

  return (
    <div className={styles.page}>
      <div>
        <PageTitle>Overview</PageTitle>
        <p>The last 30 days, updated live.</p>
      </div>
      {statistics.data ? <ChannelFlow counts={statistics.data} /> : <QueryState query={statistics} />}
      <section>
        <h2>Latest notifications</h2>
        {!latest.data && <QueryState query={latest} />}
        {latest.data?.length === 0 && (
          <p className={styles.empty}>
            Nothing has been sent yet. <Link to="/setup">Open the setup</Link> to connect a channel and send a test
            message.
          </p>
        )}
        {latest.data && latest.data.length > 0 && (
          <>
            <NotificationList notifications={latest.data} />
            <p className={styles.more}>
              <Link to="/notifications">Show all notifications</Link>
            </p>
          </>
        )}
      </section>
    </div>
  )
}
