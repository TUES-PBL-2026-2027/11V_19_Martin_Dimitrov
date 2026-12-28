import type { ReactNode } from 'react'
import { ApiError } from '../api/client'
import { ErrorMessage } from './ErrorMessage'
import { FieldErrors } from './FieldErrors'
import styles from './Form.module.css'

interface Props {
  error: Error | null
  onSubmit: (values: FormData) => void
  children: ReactNode
}

export function Form({ error, onSubmit, children }: Props) {
  return (
    <FieldErrors value={error instanceof ApiError ? error.fieldErrors : {}}>
      <form
        className={styles.form}
        onSubmit={(event) => {
          event.preventDefault()
          onSubmit(new FormData(event.currentTarget))
        }}
      >
        {children}
        <ErrorMessage error={error} />
      </form>
    </FieldErrors>
  )
}
