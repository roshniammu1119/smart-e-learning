export const API_ENDPOINTS = {
  AUTH: {
    SIGNUP: '/auth/signup.php',
    LOGIN: '/auth/login.php',
    LOGOUT: '/auth/logout.php',
    VALIDATE_SESSION: '/auth/validate_session.php',
    FORGOT_PASSWORD: '/auth/forgot_password.php',
    RESET_PASSWORD: '/auth/reset_password.php',
  },
  PROFILE: {
    GET: '/profile/get_profile.php',
    UPDATE: '/profile/update_profile.php',
    UPLOAD_PHOTO: '/profile/profile_upload.php',
  },
  COURSES: {
    LIST: '/courses/get_courses.php',
    DETAILS: '/courses/get_course_details.php',
    BOOKMARK: '/courses/bookmark_course.php',
  },
  ENROLLMENT: {
    LIST: '/enrollment/get_enrolled_courses.php',
    ENROLL: '/enrollment/enroll_course.php',
    UPDATE_PROGRESS: '/enrollment/update_lesson_progress.php',
  },
  LESSONS: {
    COURSE_LESSONS: '/lessons/get_course_lessons.php',
    DETAILS: '/lessons/get_lesson.php',
    COMPLETE: '/lessons/complete_lesson.php',
  },
  LEARNING: {
    TOPICS: '/learning/get_topics.php',
    FLASHCARDS: '/learning/flashcards.php',
    NOTES: '/learning/notes.php',
    QUIZ: '/learning/quiz.php',
    RECOMMENDATIONS: '/learning/recommendations.php',
  },
  QUIZ: {
    GET: '/quiz/get_quiz.php',
    SUBMIT: '/quiz/submit_quiz.php',
  },
  NOTES: {
    LIST: '/notes/get_notes.php',
    ADD: '/notes/add_note.php',
    DELETE: '/notes/delete_note.php',
  },
  PLANNER: {
    GET: '/planner/get_planner.php',
    SCHEDULE: '/planner/schedule_session.php',
  },
  NOTIFICATIONS: {
    LIST: '/notifications/get_notifications.php',
    MARK_READ: '/notifications/mark_read.php',
  },
  ACHIEVEMENTS: {
    GET: '/achievements/get_achievements.php',
  },
  ANALYTICS: {
    GET: '/analytics/get_analytics.php',
  },
  RECOMMENDATIONS: {
    GET: '/recommendations/recommendations.php',
    GET_ALIAS: '/recommendations/get_recommendations.php',
  },
  AI: {
    CHAT: '/ai/chat.php',
  },
} as const
