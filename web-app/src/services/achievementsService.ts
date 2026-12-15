import type { AchievementBadge, CertificateInfo } from '@/types'
import { apiGet } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface AchievementsResponse {
  success: boolean
  user_id: number
  badges_earned_count: number
  certificates_unlocked_count: number
  badges: AchievementBadge[]
  certificate: CertificateInfo
  next_up: {
    title: string
    subtitle: string
    progress: number
  }
}

export const achievementsService = {
  getAchievements(userId: number): Promise<AchievementsResponse> {
    return apiGet<AchievementsResponse>(API_ENDPOINTS.ACHIEVEMENTS.GET, {
      params: { user_id: userId },
    })
  },
}
