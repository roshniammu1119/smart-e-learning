export type UserRole = 'learner' | 'guest'

export interface AuthUser {
  id: number
  name: string
  email: string
  role?: string
}

export interface UserProfile {
  user_id: number
  full_name: string
  email: string
  profile_description: string
  learning_goals: string
  interests: string
  weekly_commitment: string
  personalization_settings: string
  learning_reminders: boolean
  profile_photo: string
}

export interface AuthSession {
  userId: number
  token: string
  email: string
  name: string
  isGuest: boolean
}

export interface LoginPayload {
  email: string
  password: string
}

export interface SignupPayload {
  full_name: string
  email: string
  password: string
}

export interface AuthResponse {
  success: boolean
  message: string
  token: string
  user_id: number
  user: AuthUser
  profile: UserProfile
}
