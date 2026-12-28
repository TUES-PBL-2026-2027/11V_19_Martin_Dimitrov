import { useId, type ComponentProps, type ReactNode } from 'react'
import styles from './Field.module.css'
import { useFieldError } from './FieldErrors'

interface FieldProps {
  name: string
  label: string
  hint?: ReactNode
}

interface FrameProps extends FieldProps {
  children: (control: { id: string; name: string; 'aria-invalid': boolean; 'aria-describedby': string }) => ReactNode
}

export function Field({ name, label, hint, ...input }: FieldProps & ComponentProps<'input'>) {
  return (
    <Frame name={name} label={label} hint={hint}>
      {(control) => <input {...input} {...control} />}
    </Frame>
  )
}

export function TextField({ name, label, hint, ...textarea }: FieldProps & ComponentProps<'textarea'>) {
  return (
    <Frame name={name} label={label} hint={hint}>
      {(control) => <textarea {...textarea} {...control} />}
    </Frame>
  )
}

function Frame({ name, label, hint, children }: FrameProps) {
  const id = useId()
  const error = useFieldError(name)

  return (
    <div className={styles.field}>
      <label htmlFor={id}>{label}</label>
      {children({
        id,
        name,
        'aria-invalid': error !== undefined,
        'aria-describedby': `${id}-hint ${id}-error`,
      })}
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
