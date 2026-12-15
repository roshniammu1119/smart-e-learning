import type { NotificationSection } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface NotificationsResponse {
  success: boolean
  user_id: number
  unread_count: number
  total_count: number
  sections: NotificationSection[]
}

export interface MarkNotificationsReadResponse {
  success: boolean
  message: string
}

export const notificationsService = {
  getNotifications(userId: number, filter = 'All'): Promise<NotificationsResponse> {
    return apiGet<NotificationsResponse>(API_ENDPOINTS.NOTIFICATIONS.LIST, {
      params: {
        user_id: userId,
        filter,
      },
    })
  },

  markAsRead(userId: number, notificationId?: number): Promise<MarkNotificationsReadResponse> {
    return apiPost<MarkNotificationsReadResponse>(API_ENDPOINTS.NOTIFICATIONS.MARK_READ, {
      user_id: userId,
      ...(notificationId ? { notification_id: notificationId } : {}),
    })
  },
}
