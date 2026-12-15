import type { CourseModule } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface CourseLessonsResponse {
  success: boolean
  course_id: string
  modules: CourseModule[]
  total_lessons: number
}

export interface CompleteLessonResponse {
  success: boolean
  user_id: number
  course_id: string
  completed_lesson_id: string
  completed_lessons: number
  total_lessons: number
  progress_percent: number
  is_course_completed: boolean
  next_lesson_id: string | null
  next_lesson_number: number | null
  next_lesson_title: string
  message: string
}

export const lessonService = {
  getCourseLessons(courseId: string, userId: number): Promise<CourseLessonsResponse> {
    return apiGet<CourseLessonsResponse>(API_ENDPOINTS.LESSONS.COURSE_LESSONS, {
      params: {
        course_id: courseId,
        user_id: userId,
      },
    })
  },

  completeLesson(
    userId: number,
    courseId: string,
    lessonId: string,
  ): Promise<CompleteLessonResponse> {
    return apiPost<CompleteLessonResponse>(API_ENDPOINTS.LESSONS.COMPLETE, {
      user_id: userId,
      course_id: courseId,
      lesson_id: lessonId,
    })
  },
}
