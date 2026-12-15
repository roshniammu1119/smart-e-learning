import type { QuizQuestion } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface QuizResponse {
  success: boolean
  course_id: string
  total_questions: number
  questions: QuizQuestion[]
}

export interface QuizAnswerSubmission {
  question_id: string
  selected_option: string
}

export interface SubmitQuizResponse {
  success: boolean
  user_id: number
  course_id: string
  score: number
  total: number
  passed: boolean
  correct_answers: number
  total_questions: number
  message: string
}

export const quizService = {
  getQuiz(courseId: string): Promise<QuizResponse> {
    return apiGet<QuizResponse>(API_ENDPOINTS.QUIZ.GET, {
      params: { course_id: courseId },
    })
  },

  submitQuiz(payload: {
    user_id: number
    course_id: string
    answers?: QuizAnswerSubmission[]
    score?: number
  }): Promise<SubmitQuizResponse> {
    return apiPost<SubmitQuizResponse>(API_ENDPOINTS.QUIZ.SUBMIT, payload)
  },
}
