import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { notiflow } from '../api/notiflow'
import { newApiKeyQuery } from '../api/queries'
import { sessionQuery } from '../api/session'
import styles from './ApiKey.module.css'
import { ConfirmButton } from './ConfirmButton'
import { CopyButton } from './CopyButton'
import { focus } from './focus'

export function ApiKey() {
  const queryClient = useQueryClient()
  const newApiKey = useQuery(newApiKeyQuery).data
  const prefix = useQuery(sessionQuery).data?.apiKeyPrefix
  const rotate = useMutation({
    mutationFn: notiflow.rotateApiKey,
    onSuccess: ({ apiKey }) => {
      queryClient.setQueryData(newApiKeyQuery.queryKey, apiKey)
      return queryClient.invalidateQueries(sessionQuery)
    },
  })

  if (newApiKey) {
    return (
      <div className={styles.panel} ref={rotate.isSuccess ? focus : undefined} tabIndex={-1}>
        <p>
          <strong>Copy the key now.</strong> It is shown only once. Keep it on your server and never put it on a
          website.
        </p>
        <code className={styles.key}>{newApiKey}</code>
        <CopyButton text={newApiKey} />
      </div>
    )
  }
  return (
    <div className={styles.panel}>
      <p>
        Your key starts with <code>{prefix}</code>. The rest cannot be shown again. If you lost it, create a new one.
      </p>
      <ConfirmButton label="Create a new key" question="Replace the API key?" mutation={rotate}>
        The current key stops working at once. Every program that uses it needs the new key.
      </ConfirmButton>
    </div>
  )
}
