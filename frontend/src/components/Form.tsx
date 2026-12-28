import type { ReactNode } from 'react'
import { ApiError } from '../api/client'
import { ErrorMessage } from './ErrorMessage'
import { FieldErrors } from './FieldErrors'
import styles from './Form.module.css'

interface Props {
  mutation: { error: Error | null; isPending: boolean; isSuccess: boolean }
  submitLabel: string
  successMessage?: string
  onSubmit: (values: FormData, form: HTMLFormElement) => void
  children?: ReactNode
}

export function Form({ mutation, submitLabel, successMessage, onSubmit, children }: Props) {
  const { error, isPending, isSuccess } = mutation

  return (
    <FieldErrors value={error instanceof ApiError ? error.fieldErrors : {}}>
      <form
        className={styles.form}
        onSubmit={(event) => {
          event.preventDefault()
          if (!isPending) {
            onSubmit(new FormData(event.currentTarget), event.currentTarget)
          }
        }}
      >
        {children}
        <ErrorMessage error={error} />
        <div className={styles.submit}>
          <button className="primary" aria-disabled={isPending}>
            {submitLabel}
          </button>
          <p role="status">{isSuccess && successMessage}</p>
        </div>
      </form>
    </FieldErrors>
  )
}
