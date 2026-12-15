import type { StudySession } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface PlannerResponse {
  success: boolean
  user_id: number
  month_title: string
  commitment_title: string
  commitment_done: string
  commitment_note: string
  commitment_progress: number
  date_header: string
  sessions: StudySession[]
}

export interface ScheduleSessionResponse {
  success: boolean
  session_id: number
  message: string
}

export const plannerService = {
  getPlanner(userId: number): Promise<PlannerResponse> {
    return apiGet<PlannerResponse>(API_ENDPOINTS.PLANNER.GET, {
      params: { user_id: userId },
    })
  },

  scheduleSession(payload: {
    user_id: number
    date_str: string
    time_str: string
    title: string
    details: string
    reminder_enabled?: boolean
  }): Promise<ScheduleSessionResponse> {
    return apiPost<ScheduleSessionResponse>(API_ENDPOINTS.PLANNER.SCHEDULE, payload)
  },
}
