import type { ComponentProps } from 'react'
import styles from './Switch.module.css'

export function Switch({ label, ...input }: ComponentProps<'input'> & { label: string }) {
  return (
    <label className={styles.switch}>
      <input {...input} type="checkbox" role="switch" aria-label={label} />
      {input.checked ? 'On' : 'Off'}
    </label>
  )
}
