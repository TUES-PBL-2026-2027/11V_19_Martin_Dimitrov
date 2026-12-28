import { createContext, useContext } from 'react'

/** The errors of the backend for single fields of a form. */
export const FieldErrors = createContext<Record<string, string>>({})

export function useFieldError(name: string) {
  const errors = Object.entries(useContext(FieldErrors))
  return errors.find(([field]) => field === name || field.startsWith(`${name}[`))?.[1]
}
