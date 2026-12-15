import type { AuthResponse, LoginPayload, SignupPayload, UserProfile } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface ValidateSessionResponse {
  success: boolean
  valid: boolean
  message: string
  user_id: number
  user: {
    id: number
    name: string
    email: string
  }
  profile: UserProfile
}

export interface ForgotPasswordResponse {
  success: boolean
  message: string
  email: string
  reset_token: string
}

export interface ResetPasswordResponse {
  success: boolean
  message: string
  user_id: number
}

export interface LogoutResponse {
  success: boolean
  message: string
}

export const authService = {
  signup(payload: SignupPayload): Promise<AuthResponse> {
    return apiPost<AuthResponse>(API_ENDPOINTS.AUTH.SIGNUP, {
      full_name: payload.full_name.trim(),
      email: payload.email.trim().toLowerCase(),
      password: payload.password,
    })
  },

  login(payload: LoginPayload): Promise<AuthResponse> {
    return apiPost<AuthResponse>(API_ENDPOINTS.AUTH.LOGIN, {
      email: payload.email.trim().toLowerCase(),
      password: payload.password,
    })
  },

  validateSession(userId: number, token?: string): Promise<ValidateSessionResponse> {
    return apiGet<ValidateSessionResponse>(API_ENDPOINTS.AUTH.VALIDATE_SESSION, {
      params: {
        user_id: userId,
        ...(token ? { token } : {}),
      },
    })
  },

  logout(userId: number): Promise<LogoutResponse> {
    return apiPost<LogoutResponse>(API_ENDPOINTS.AUTH.LOGOUT, {
      user_id: userId,
    })
  },

  forgotPassword(email: string): Promise<ForgotPasswordResponse> {
    return apiPost<ForgotPasswordResponse>(API_ENDPOINTS.AUTH.FORGOT_PASSWORD, {
      email: email.trim().toLowerCase(),
    })
  },

  resetPassword(email: string, password: string): Promise<ResetPasswordResponse> {
    return apiPost<ResetPasswordResponse>(API_ENDPOINTS.AUTH.RESET_PASSWORD, {
      email: email.trim().toLowerCase(),
      password,
    })
  },
}
