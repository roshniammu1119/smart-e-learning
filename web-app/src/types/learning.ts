export interface QuizOption {
  id: string
  label: string
  text: string
}

export interface QuizQuestion {
  id: string
  course_id: string
  question_number: number
  total_questions: number
  question_text: string
  question_subtitle: string
  options: QuizOption[]
  hint_text?: string
}

export interface LessonNote {
  id: number | string
  course_id?: string
  lesson_id?: string
  timestamp_marker: string
  title: string
  content: string
  created_at?: string
}

export interface StudySession {
  id: number | string
  time: string
  tag: string
  title: string
  details: string
  reminder_enabled: boolean
}

export interface ChartBar {
  day: string
  minutes: number
  heightRatio: number
}

export interface AnalyticsData {
  study_time_week: string
  study_time_diff: string
  streak_days: number
  weekly_goal_done_hours: number
  weekly_goal_total_hours: number
  weekly_goal_percent: number
  completed_courses_count: number
  average_quiz_accuracy: number
  chart_bars: ChartBar[]
}

export interface AchievementBadge {
  id: string
  title: string
  subtitle: string
  earned_date: string
}

export interface CertificateInfo {
  title: string
  recipient_name: string
  course_name: string
  credential_id: string
}

export interface AiChatMessage {
  id: string
  sender: 'user' | 'ai'
  message: string
  timestamp: string
}
