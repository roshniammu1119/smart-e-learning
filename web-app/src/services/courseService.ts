import type { CourseItem } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface CoursesListResponse {
  success: boolean
  count: number
  category: string
  search: string
  ai_generated?: boolean
  search_message?: string
  courses: CourseItem[]
}

export interface CourseDetailsResponse {
  success: boolean
  course: CourseItem
  is_enrolled: boolean
  is_bookmarked: boolean
}

export interface BookmarkCourseResponse {
  success: boolean
  user_id: number
  course_id: string
  is_bookmarked: boolean
  message: string
}

export const courseService = {
  getCourses(params?: {
    category?: string
    search?: string
    userId?: number
    allowAi?: boolean
  }): Promise<CoursesListResponse> {
    return apiGet<CoursesListResponse>(API_ENDPOINTS.COURSES.LIST, {
      params: {
        category: params?.category ?? 'All',
        search: params?.search ?? '',
        user_id: params?.userId ?? 0,
        ...(params?.allowAi ? { allow_ai: 1 } : {}),
      },
      timeout: params?.allowAi && (params?.search?.trim().length ?? 0) >= 3 ? 65000 : undefined,
    })
  },

  getCourseDetails(courseId: string, userId = 0): Promise<CourseDetailsResponse> {
    return apiGet<CourseDetailsResponse>(API_ENDPOINTS.COURSES.DETAILS, {
      params: {
        course_id: courseId,
        user_id: userId,
      },
    })
  },

  bookmarkCourse(
    userId: number,
    courseId: string,
    isBookmarked?: boolean,
  ): Promise<BookmarkCourseResponse> {
    return apiPost<BookmarkCourseResponse>(API_ENDPOINTS.COURSES.BOOKMARK, {
      user_id: userId,
      course_id: courseId,
      ...(isBookmarked !== undefined ? { is_bookmarked: isBookmarked } : {}),
    })
  },
}
