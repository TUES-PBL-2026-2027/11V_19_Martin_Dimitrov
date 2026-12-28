import { Link } from 'react-router'
import type { Channel, StatusCount } from '../api/notiflow'
import styles from './ChannelFlow.module.css'
import { allChannels, channelNames } from './channels'
import { allStatuses } from './statuses'
import { StatusBadge } from './StatusBadge'

const LANE_HEIGHT = 100
const SOURCE_HEIGHT = 96
const MIN_STREAM = 6

/** Shows how the notifications split into the channels. A stream is as wide as the share of its channel. */
export function ChannelFlow({ counts }: { counts: StatusCount[] }) {
  const lanes = allChannels.map((channel) => {
    const ofChannel = counts.filter((count) => count.channel === channel)
    return { channel, counts: ofChannel, total: ofChannel.reduce((sum, { count }) => sum + count, 0) }
  })
  const total = lanes.reduce((sum, lane) => sum + lane.total, 0)

  return (
    <div className={styles.flow}>
      <p className={styles.source}>
        <strong key={total} className={styles.total}>
          {total}
        </strong>
        notifications
      </p>
      <svg className={styles.streams} viewBox="0 0 100 400" preserveAspectRatio="none" aria-hidden="true">
        {toStreams(lanes.map((lane) => lane.total)).map((path, index) => (
          <path key={index} d={path} />
        ))}
      </svg>
      <ul className={styles.lanes}>
        {lanes.map((lane) => (
          <Lane key={lane.channel} {...lane} />
        ))}
      </ul>
    </div>
  )
}

function Lane({ channel, counts, total }: { channel: Channel; counts: StatusCount[]; total: number }) {
  return (
    <li className={styles.lane}>
      <h2>{channelNames[channel]}</h2>
      <strong key={total} className={styles.count}>
        {total}
      </strong>
      <p className={styles.statuses}>
        {allStatuses.map((status) => {
          const count = counts.find((candidate) => candidate.status === status)?.count
          return (
            count && (
              <Link key={status} to={`/notifications?channel=${channel}&status=${status}`}>
                <StatusBadge status={status} count={count} />
              </Link>
            )
          )
        })}
      </p>
    </li>
  )
}

function toStreams(totals: number[]) {
  const widths = totals.map((total) => Math.max(total, 0.001))
  const sum = widths.reduce((all, width) => all + width, 0)
  const free = SOURCE_HEIGHT - MIN_STREAM * totals.length
  let start = (LANE_HEIGHT * totals.length - SOURCE_HEIGHT) / 2

  return widths.map((width, index) => {
    const end = start + MIN_STREAM + (width / sum) * free
    const top = index * LANE_HEIGHT + 4
    const bottom = (index + 1) * LANE_HEIGHT - 4
    const path = `M0 ${start}C50 ${start} 50 ${top} 100 ${top}V${bottom}C50 ${bottom} 50 ${end} 0 ${end}Z`
    start = end
    return path
  })
}
