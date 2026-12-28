import type { UseMutationResult } from '@tanstack/react-query'
import { useId, useRef, type ReactNode } from 'react'
import styles from './ConfirmButton.module.css'
import { ErrorMessage } from './ErrorMessage'

interface Props {
  label: string
  question: string
  mutation: UseMutationResult<unknown, Error, void>
  children: ReactNode
}

export function ConfirmButton({ label, question, mutation, children }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  const close = () => dialog.current?.close()

  return (
    <>
      <button type="button" onClick={() => dialog.current?.showModal()}>
        {label}
      </button>
      <dialog ref={dialog} className={styles.dialog} aria-labelledby={titleId}>
        <h2 id={titleId}>{question}</h2>
        <p>{children}</p>
        <ErrorMessage error={mutation.error} />
        <div className={styles.actions}>
          <button type="button" onClick={close}>
            Cancel
          </button>
          <button
            type="button"
            className="danger"
            aria-disabled={mutation.isPending}
            onClick={() => !mutation.isPending && mutation.mutate(undefined, { onSuccess: close })}
          >
            {label}
          </button>
        </div>
      </dialog>
    </>
  )
}
