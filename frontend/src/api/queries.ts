import { queryOptions } from '@tanstack/react-query'
import { notiflow, type NotificationFilter } from './notiflow'

/** A key that was just created. It stays in memory until the person has saved it. */
export const newApiKeyQuery = queryOptions({
  queryKey: ['newApiKey'],
  queryFn: (): string | null => null,
  staleTime: Infinity,
})

export const channelsQuery = queryOptions({ queryKey: ['channels'], queryFn: notiflow.getChannels })

export const templatesQuery = queryOptions({ queryKey: ['templates'], queryFn: notiflow.getTemplates })

export function templateQuery(id: string) {
  return queryOptions({ queryKey: ['template', id], queryFn: () => notiflow.getTemplate(id) })
}

export const statisticsQuery = queryOptions({
  queryKey: ['notifications', 'statistics'],
  queryFn: notiflow.getStatistics,
})

export function notificationsQuery(filter: NotificationFilter) {
  return queryOptions({
    queryKey: ['notifications', 'list', filter],
    queryFn: () => notiflow.getNotifications(filter),
  })
}

export function notificationQuery(id: string) {
  return queryOptions({ queryKey: ['notifications', 'details', id], queryFn: () => notiflow.getNotification(id) })
}
