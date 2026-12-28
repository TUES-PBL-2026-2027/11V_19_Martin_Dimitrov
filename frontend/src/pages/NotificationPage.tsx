import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { notificationQuery } from '../api/queries'
import type { NotificationDetails } from '../api/notiflow'
import { useLiveUpdates } from '../api/useLiveUpdates'
import { AttemptList } from '../components/AttemptList'
import { ChannelTag } from '../components/ChannelTag'
import { PageTitle } from '../components/PageTitle'
import { QueryState } from '../components/QueryState'
import { StatusBadge } from '../components/StatusBadge'
import { Time } from '../components/Time'
import styles from './NotificationPage.module.css'

export function NotificationPage() {
  useLiveUpdates()
  const { id = '' } = useParams()
  const details = useQuery(notificationQuery(id))

  return (
    <div className={styles.page}>
      <PageTitle>Notification</PageTitle>
      {details.data ? <Details {...details.data} /> : <QueryState query={details} />}
      <p>
        <Link to="/notifications">All notifications</Link>
      </p>
    </div>
  )
}

function Details({ notification, attempts }: NotificationDetails) {
  const { channel, recipient, subject, body, status, createdAt, updatedAt } = notification

  return (
    <>
      <dl className={styles.facts}>
        <dt>Status</dt>
        <dd>
          <span role="status">
            <StatusBadge status={status} />
          </span>
        </dd>
        <dt>Channel</dt>
        <dd>
          <ChannelTag channel={channel} />
        </dd>
        {recipient && (
          <>
            <dt>Recipient</dt>
            <dd>{recipient}</dd>
          </>
        )}
        <dt>Created</dt>
        <dd>
          <Time value={createdAt} />
        </dd>
        <dt>Last change</dt>
        <dd>
          <Time value={updatedAt} />
        </dd>
      </dl>
      <section className={styles.message}>
        {subject && <h2>{subject}</h2>}
        <p>{body}</p>
      </section>
      <section>
        <h2>Delivery attempts</h2>
        {channel === 'IN_APP' ? <p>In-app messages go straight to the inbox.</p> : <AttemptList attempts={attempts} />}
      </section>
    </>
  )
}
