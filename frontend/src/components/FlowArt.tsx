import styles from './FlowArt.module.css'

const streams = [
  'M-40 235C220 235 260 80 640 80',
  'M-40 345C240 345 280 290 640 290',
  'M-40 455C240 455 280 510 640 510',
  'M-40 565C220 565 260 720 640 720',
]

/** Decoration: messages stream into the four channels. */
export function FlowArt() {
  return (
    <svg className={styles.art} viewBox="0 0 600 800" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      {streams.map((path) => (
        <path key={path} d={path} pathLength="1" />
      ))}
    </svg>
  )
}
