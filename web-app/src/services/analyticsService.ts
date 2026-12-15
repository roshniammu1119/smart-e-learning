import type { AnalyticsData } from '@/types'
import { apiGet } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface AnalyticsResponse {
  success: boolean
  user_id: number
  filter: string
  analytics: AnalyticsData
}

export const analyticsService = {
  getAnalytics(userId: number, filter = 'This week'): Promise<AnalyticsResponse> {
    return apiGet<AnalyticsResponse>(API_ENDPOINTS.ANALYTICS.GET, {
      params: {
        user_id: userId,
        filter,
      },
    })
  },
}
