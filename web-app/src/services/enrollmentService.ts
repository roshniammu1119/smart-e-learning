import type { EnrolledCourse } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface EnrolledCoursesResponse {
  success: boolean
  user_id: number
  filter: string
  total_enrolled: number
  completed_count: number
  in_progress_count: number
  overall_completion_percent: number
  courses: EnrolledCourse[]
}

export interface EnrollCourseResponse {
  success: boolean
  already_enrolled: boolean
  message: string
  course_id: string
  user_id: number
}

export interface UpdateEnrollmentProgressResponse {
  success: boolean
  user_id: number
  course_id: string
  completed_lessons: number
  total_lessons: number
  is_completed: boolean
  message: string
}

export const enrollmentService = {
  getEnrolledCourses(userId: number, filter = 'All'): Promise<EnrolledCoursesResponse> {
    return apiGet<EnrolledCoursesResponse>(API_ENDPOINTS.ENROLLMENT.LIST, {
      params: {
        user_id: userId,
        filter,
      },
    })
  },

  enrollCourse(userId: number, courseId: string): Promise<EnrollCourseResponse> {
    return apiPost<EnrollCourseResponse>(API_ENDPOINTS.ENROLLMENT.ENROLL, {
      user_id: userId,
      course_id: courseId,
    })
  },

  updateLessonProgress(payload: {
    user_id: number
    course_id: string
    completed_lessons?: number
    current_lesson?: string
  }): Promise<UpdateEnrollmentProgressResponse> {
    return apiPost<UpdateEnrollmentProgressResponse>(
      API_ENDPOINTS.ENROLLMENT.UPDATE_PROGRESS,
      payload,
    )
  },
}
