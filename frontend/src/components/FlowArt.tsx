import styles from './FlowArt.module.css'

const streams = [
  { channel: 'EMAIL', path: 'M-40 235C220 235 260 80 640 80' },
  { channel: 'TELEGRAM', path: 'M-40 345C240 345 280 290 640 290' },
  { channel: 'DISCORD', path: 'M-40 455C240 455 280 510 640 510' },
  { channel: 'IN_APP', path: 'M-40 565C220 565 260 720 640 720' },
]

/** Decoration: messages stream into the four channels. */
export function FlowArt() {
  return (
    <svg className={styles.art} viewBox="0 0 600 800" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      {streams.map(({ channel, path }) => (
        <path key={channel} data-channel={channel} d={path} pathLength="1" />
      ))}
    </svg>
  )
}
