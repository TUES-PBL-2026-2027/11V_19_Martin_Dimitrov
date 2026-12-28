import { queryOptions, useMutation, useQueryClient, type QueryClient } from '@tanstack/react-query'
import { isUnauthorized } from './client'
import { notiflow, type Business } from './notiflow'

/** The business that is logged in, or null. */
export const sessionQuery = queryOptions({
  queryKey: ['session'],
  queryFn: async (): Promise<Business | null> => {
    try {
      return await notiflow.getBusiness()
    } catch (error) {
      if (isUnauthorized(error)) {
        return null
      }
      throw error
    }
  },
})

export function useLogin() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: notiflow.login,
    onSuccess: () => {
      forgetBusinessData(queryClient)
      return queryClient.invalidateQueries(sessionQuery)
    },
  })
}

export function useLogout() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: notiflow.logout,
    onSuccess: () => {
      queryClient.setQueryData(sessionQuery.queryKey, null)
      forgetBusinessData(queryClient)
    },
  })
}

function forgetBusinessData(queryClient: QueryClient) {
  queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== sessionQuery.queryKey[0] })
}
