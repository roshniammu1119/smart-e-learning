import type {
  CourseItem,
  DifficultyLevel,
  DynamicQuizQuestion,
  FlashcardItem,
  GeneratedNote,
  LearningTopic,
  QuizQuestionEvaluation,
  TopicRecommendationItem,
} from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface CourseTopicsResponse {
  success: boolean
  course: CourseItem
  total_topics: number
  completed_topics: number
  mastery_percent: number
  recommended_difficulty: DifficultyLevel
  recommended_next_topic: TopicRecommendationItem | null
  topics: LearningTopic[]
}

export interface FlashcardsResponse {
  success: boolean
  course: CourseItem
  topic: LearningTopic
  difficulty_level: DifficultyLevel
  slm_configured: boolean
  slm_model: string
  generated_now: boolean
  dataset_source: string
  total_cards: number
  flashcards: FlashcardItem[]
}

export interface FlashcardProgressResponse {
  success: boolean
  flashcard_id: number
  status: 'unseen' | 'known' | 'need_to_learn'
  is_bookmarked: boolean
  topic_known_count: number
  topic_need_review_count: number
  message: string
}

export interface GeneratedNotesResponse {
  success: boolean
  course: CourseItem
  topic: LearningTopic
  difficulty_level: DifficultyLevel
  slm_configured: boolean
  slm_model: string
  generated_now: boolean
  dataset_source: string
  note: GeneratedNote
}

export interface SavedNotesResponse {
  success: boolean
  count: number
  saved_notes: GeneratedNote[]
}

export interface DynamicQuizResponse {
  success: boolean
  course: CourseItem
  topic: LearningTopic
  difficulty_level: DifficultyLevel
  slm_configured: boolean
  slm_model: string
  generated_now: boolean
  dataset_source: string
  total_questions: number
  questions: DynamicQuizQuestion[]
}

export interface TopicQuizSubmitResponse {
  success: boolean
  user_id: number
  course_id: string
  topic_id: string
  difficulty_level: DifficultyLevel
  score: number
  correct_count: number
  total_questions: number
  passed: boolean
  mastery_status: string
  weak_concepts: string[]
  evaluations: QuizQuestionEvaluation[]
  recommended_difficulty: DifficultyLevel
  next_recommendation: TopicRecommendationItem | null
  message: string
}

export interface TopicRecommendationsResponse {
  success: boolean
  user_id: number
  course_id: string
  recommended_difficulty: DifficultyLevel
  average_topic_score: number | null
  what_to_learn_next: TopicRecommendationItem | null
  revision_needed: TopicRecommendationItem[]
  flashcards_to_repeat: TopicRecommendationItem[]
  notes_to_revisit: TopicRecommendationItem[]
  next_quizzes: TopicRecommendationItem[]
  recommendations: TopicRecommendationItem[]
  topic_progress: Array<{
    topic_id: string
    course_id: string
    course_title: string
    topic_name: string
    subtopic_name: string
    difficulty_level: DifficultyLevel
    flashcards_known: number
    flashcards_need_review: number
    notes_read: boolean
    latest_quiz_score: number | null
    attempts_count: number
    mastery_status: string
    weak_concepts: string[]
  }>
}

export const learningService = {
  getCourseTopics(courseId: string, userId: number): Promise<CourseTopicsResponse> {
    return apiGet<CourseTopicsResponse>(API_ENDPOINTS.LEARNING.TOPICS, {
      params: { course_id: courseId, user_id: userId },
    })
  },

  getFlashcards(params: {
    courseId: string
    topicId?: string
    difficulty?: DifficultyLevel | ''
    userId: number
    regenerate?: boolean
  }): Promise<FlashcardsResponse> {
    return apiGet<FlashcardsResponse>(API_ENDPOINTS.LEARNING.FLASHCARDS, {
      params: {
        course_id: params.courseId,
        user_id: params.userId,
        ...(params.topicId ? { topic_id: params.topicId } : {}),
        ...(params.difficulty ? { difficulty: params.difficulty } : {}),
        ...(params.regenerate ? { regenerate: 1 } : {}),
      },
    })
  },

  saveFlashcardProgress(payload: {
    user_id: number
    flashcard_id: number
    status?: 'unseen' | 'known' | 'need_to_learn'
    is_bookmarked?: boolean
  }): Promise<FlashcardProgressResponse> {
    return apiPost<FlashcardProgressResponse>(API_ENDPOINTS.LEARNING.FLASHCARDS, {
      action: 'progress',
      ...payload,
    })
  },

  getNotes(params: {
    courseId: string
    topicId?: string
    difficulty?: DifficultyLevel | ''
    userId: number
    regenerate?: boolean
  }): Promise<GeneratedNotesResponse> {
    return apiGet<GeneratedNotesResponse>(API_ENDPOINTS.LEARNING.NOTES, {
      params: {
        course_id: params.courseId,
        user_id: params.userId,
        ...(params.topicId ? { topic_id: params.topicId } : {}),
        ...(params.difficulty ? { difficulty: params.difficulty } : {}),
        ...(params.regenerate ? { regenerate: 1 } : {}),
      },
    })
  },

  getSavedNotes(userId: number, courseId?: string): Promise<SavedNotesResponse> {
    return apiGet<SavedNotesResponse>(API_ENDPOINTS.LEARNING.NOTES, {
      params: {
        user_id: userId,
        bookmarked_only: 1,
        ...(courseId ? { course_id: courseId } : {}),
      },
    })
  },

  updateNoteBookmark(payload: {
    user_id: number
    note_id: number
    action: 'save' | 'bookmark'
    is_saved?: boolean
    is_bookmarked?: boolean
  }): Promise<{ success: boolean; note_id: number; is_saved: boolean; is_bookmarked: boolean; message: string }> {
    return apiPost(API_ENDPOINTS.LEARNING.NOTES, payload)
  },

  getQuiz(params: {
    courseId: string
    topicId?: string
    difficulty?: DifficultyLevel | ''
    userId: number
    regenerate?: boolean
  }): Promise<DynamicQuizResponse> {
    return apiGet<DynamicQuizResponse>(API_ENDPOINTS.LEARNING.QUIZ, {
      params: {
        course_id: params.courseId,
        user_id: params.userId,
        ...(params.topicId ? { topic_id: params.topicId } : {}),
        ...(params.difficulty ? { difficulty: params.difficulty } : {}),
        ...(params.regenerate ? { regenerate: 1 } : {}),
      },
    })
  },

  submitQuiz(payload: {
    user_id: number
    course_id: string
    topic_id: string
    difficulty: DifficultyLevel
    answers: Array<{ question_id: number; selected_answer: string }>
  }): Promise<TopicQuizSubmitResponse> {
    return apiPost<TopicQuizSubmitResponse>(API_ENDPOINTS.LEARNING.QUIZ, {
      action: 'submit',
      ...payload,
    })
  },

  getRecommendations(userId: number, courseId?: string): Promise<TopicRecommendationsResponse> {
    return apiGet<TopicRecommendationsResponse>(API_ENDPOINTS.LEARNING.RECOMMENDATIONS, {
      params: {
        user_id: userId,
        ...(courseId ? { course_id: courseId } : {}),
      },
    })
  },
}
