import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query'
import { ApiError, isUnauthorized } from './client'
import { sessionQuery } from './session'

const MAX_RETRIES = 2

export function createQueryClient() {
  const endExpiredSession = (error: Error) => {
    if (isUnauthorized(error)) {
      queryClient.setQueryData(sessionQuery.queryKey, null)
    }
  }
  const queryClient = new QueryClient({
    queryCache: new QueryCache({ onError: endExpiredSession }),
    mutationCache: new MutationCache({ onError: endExpiredSession }),
    defaultOptions: {
      queries: {
        retry: (failures, error) => failures < MAX_RETRIES && !isRejected(error),
      },
    },
  })
  return queryClient
}

function isRejected(error: Error) {
  return error instanceof ApiError && error.status >= 400 && error.status < 500
}
