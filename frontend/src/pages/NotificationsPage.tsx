import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router'
import { notificationsQuery } from '../api/queries'
import { useLiveUpdates } from '../api/useLiveUpdates'
import { allChannels, channelNames } from '../components/channels'
import { NotificationList } from '../components/NotificationList'
import { PageTitle } from '../components/PageTitle'
import { QueryState } from '../components/QueryState'
import { allStatuses, statusNames } from '../components/statuses'
import styles from './NotificationsPage.module.css'

const PAGE_SIZE = 20

export function NotificationsPage() {
  useLiveUpdates()
  const [params, setParams] = useSearchParams()
  const channel = params.get('channel') ?? ''
  const status = params.get('status') ?? ''
  const page = Math.max(Math.trunc(Number(params.get('page'))) || 1, 1)

  const filter = { channel, status, page: page - 1, size: PAGE_SIZE }
  const notifications = useQuery({ ...notificationsQuery(filter), placeholderData: keepPreviousData })
  // The backend sends no total, so the next page is loaded early to know if it has anything.
  const nextPage = useQuery({
    ...notificationsQuery({ ...filter, page }),
    enabled: notifications.data?.length === PAGE_SIZE,
  })

  const change = (name: string, value: string) =>
    setParams((current) => {
      if (name !== 'page') {
        current.delete('page')
      }
      current.set(name, value)
      return current
    })

  return (
    <>
      <PageTitle>Notifications</PageTitle>
      <div className={styles.filters}>
        <Filter
          label="Channel"
          value={channel}
          names={channelNames}
          options={allChannels}
          onChange={(value) => change('channel', value)}
        />
        <Filter
          label="Status"
          value={status}
          names={statusNames}
          options={allStatuses}
          onChange={(value) => change('status', value)}
        />
      </div>
      {!notifications.data && <QueryState query={notifications} />}
      {notifications.data?.length === 0 && <p className={styles.empty}>No notifications found.</p>}
      {notifications.data && <NotificationList notifications={notifications.data} />}
      <nav className={styles.pages} aria-label="Pages">
        <button type="button" disabled={page === 1} onClick={() => change('page', String(page - 1))}>
          Newer
        </button>
        <span>Page {page}</span>
        <button type="button" disabled={!nextPage.data?.length} onClick={() => change('page', String(page + 1))}>
          Older
        </button>
      </nav>
    </>
  )
}

interface FilterProps<T extends string> {
  label: string
  value: string
  names: Record<T, string>
  options: T[]
  onChange: (value: string) => void
}

function Filter<T extends string>({ label, value, names, options, onChange }: FilterProps<T>) {
  return (
    <label className={styles.filter}>
      {label}
      <select value={value} onChange={(event) => onChange(event.target.value)}>
        <option value="">All</option>
        {options.map((option) => (
          <option key={option} value={option}>
            {names[option]}
          </option>
        ))}
      </select>
    </label>
  )
}
