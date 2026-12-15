export type DifficultyLevel = 'Beginner' | 'Intermediate' | 'Advanced'

export interface CourseItem {
  id: string
  title: string
  subtitle?: string
  description: string
  category: string
  skills?: string | string[]
  skills_list?: string[]
  rating: number
  reviews_count?: string
  duration: string
  level: string
  learners_count?: string
  instructor_name?: string
  instructor_role?: string
  thumbnail_url?: string
  total_lessons?: number
  modules_count?: number
  takeaways?: string
  takeaways_list?: string[]
  match_reason?: string
  match_percentage?: string
  relevance_score?: number
  is_recommended?: boolean | number
  is_enrolled?: boolean
  is_bookmarked?: boolean
  progress_percent?: number
}

export interface EnrolledCourse {
  enrollment_id?: number
  course_id: string
  title: string
  category: string
  rating?: number
  duration?: string
  thumbnail_url?: string
  completed_lessons: number
  total_lessons: number
  current_lesson: string
  current_lesson_id: string
  progress_percent: number
  is_completed: boolean
  is_bookmarked: boolean
  last_accessed: string
  status: string
}

export interface CourseLessonSummary {
  id: string
  course_id: string
  module_id: number
  lesson_number: number
  title: string
  duration: string
  difficulty_level?: DifficultyLevel
  mastery_status?: 'not_started' | 'in_progress' | 'needs_revision' | 'completed'
  latest_quiz_score?: number | null
  flashcards_known?: number
  is_completed: boolean
}

export interface CourseModule {
  id: number
  course_id: string
  module_number: number
  title: string
  duration: string
  lessons_count: number
  lessons: CourseLessonSummary[]
}

export interface TopicProgress {
  flashcards_known: number
  flashcards_need_review: number
  notes_read: boolean
  latest_quiz_score: number | null
  attempts_count: number
  mastery_status: 'not_started' | 'in_progress' | 'needs_revision' | 'completed'
  weak_concepts: string[]
}

export interface LearningTopic {
  id: string
  course_id: string
  subject: string
  topic_name: string
  subtopic_name: string
  difficulty_level: DifficultyLevel
  learning_objectives: string[]
  prerequisite_topic_id: string | null
  order_index: number
  progress: TopicProgress
}

export interface FlashcardItem {
  id: number
  course_id: string
  topic_id: string
  difficulty_level: DifficultyLevel
  front_question: string
  concept_tag: string
  back_answer: string
  explanation: string
  important_points: string[]
  example_text: string
  user_status: 'unseen' | 'known' | 'need_to_learn'
  is_bookmarked: boolean
  generation_source: string
  model_name: string
}

export interface GeneratedNoteConcept {
  name: string
  detail: string
}

export interface GeneratedNoteDefinition {
  term: string
  definition: string
  example: string
}

export interface GeneratedNoteExample {
  title: string
  code: string
  outcome: string
}

export interface GeneratedNotePracticeQuestion {
  question: string
  answer: string
}

export interface GeneratedNote {
  id: number
  course_id: string
  course_title?: string
  topic_id: string
  subtopic_name?: string
  difficulty_level: DifficultyLevel
  title: string
  introduction: string
  learning_objectives: string[]
  important_concepts: GeneratedNoteConcept[]
  detailed_explanation: string
  key_definitions: GeneratedNoteDefinition[]
  real_world_examples: GeneratedNoteExample[]
  important_points: string[]
  summary: string
  practice_questions: GeneratedNotePracticeQuestion[]
  is_saved: boolean
  is_bookmarked: boolean
  generation_source?: string
  model_name?: string
  created_at?: string
}

export type DynamicQuestionType = 'MCQ' | 'TRUE_FALSE' | 'FILL_BLANK' | 'CONCEPT'

export interface DynamicQuizQuestion {
  id: number
  course_id: string
  topic_id: string
  difficulty_level: DifficultyLevel
  question_type: DynamicQuestionType
  question_text: string
  options: string[]
  explanation: string
  generation_source: string
  model_name: string
}

export interface QuizQuestionEvaluation {
  question_id: number
  question_type: DynamicQuestionType
  question_text: string
  user_answer: string
  correct_answer: string
  is_correct: boolean
  explanation: string
}

export interface TopicRecommendationItem {
  course_id: string
  course_title: string
  topic_id: string
  topic_name: string
  recommendation_type: 'revise_topic' | 'repeat_flashcards' | 'take_quiz' | 'what_to_learn_next'
  recommended_action: string
  recommended_difficulty: DifficultyLevel
  reason: string
  priority_score: number
}
