import type { CourseItem, DifficultyLevel, TopicRecommendationItem } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface RecommendationsResponse {
  success: boolean
  user_id: number
  user_interests: string
  user_skill_level: string
  preferred_categories: string
  recommended_difficulty?: DifficultyLevel
  recommended_next_topic: TopicRecommendationItem | null
  topic_recommendations?: TopicRecommendationItem[]
  count: number
  recommendations: CourseItem[]
}

export interface AiChatResponse {
  success: boolean
  user_id: number
  prompt: string
  reply: string
  source?: string
  model?: string
  topic?: string
  timestamp: string
}

export const aiService = {
  getRecommendations(params: {
    userId: number
    courseId?: string
  }): Promise<RecommendationsResponse> {
    return apiGet<RecommendationsResponse>(API_ENDPOINTS.RECOMMENDATIONS.GET, {
      params: {
        user_id: params.userId,
        ...(params.courseId ? { course_id: params.courseId } : {}),
      },
    })
  },

  sendChatMessage(
    userId: number,
    message: string,
    courseId?: string,
    topicId?: string,
  ): Promise<AiChatResponse> {
    return apiPost<AiChatResponse>(API_ENDPOINTS.AI.CHAT, {
      user_id: userId,
      message: message.trim(),
      ...(courseId ? { course_id: courseId } : {}),
      ...(topicId ? { topic_id: topicId } : {}),
    })
  },
}
