import { useId, type ComponentProps, type ReactNode } from 'react'
import styles from './Field.module.css'
import { useFieldError } from './FieldErrors'

interface Props extends ComponentProps<'input'> {
  name: string
  label: string
  hint?: ReactNode
}

export function Field({ label, hint, ...input }: Props) {
  const id = useId()
  const error = useFieldError(input.name)

  return (
    <div className={styles.field}>
      <label htmlFor={id}>{label}</label>
      <input
        {...input}
        id={id}
        aria-invalid={error !== undefined}
        aria-describedby={`${id}-hint ${id}-error`}
      />
      {hint && (
        <p id={`${id}-hint`} className={styles.hint}>
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-error`} className={styles.error}>
          {label} {error}
        </p>
      )}
    </div>
  )
}
