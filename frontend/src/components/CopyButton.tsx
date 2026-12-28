import { useState } from 'react'

export function CopyButton({ text }: { text: string }) {
  const [label, setLabel] = useState('Copy')

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(text)
      setLabel('Copied')
    } catch {
      setLabel('Copying failed, select the text')
    }
  }

  return (
    <button type="button" aria-live="polite" onClick={() => void copy()}>
      {label}
    </button>
  )
}
