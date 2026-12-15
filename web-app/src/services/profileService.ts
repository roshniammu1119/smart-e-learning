import type { UserProfile } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface ProfileResponse {
  success: boolean
  message?: string
  profile: UserProfile
}

export interface ProfileUploadResponse {
  success: boolean
  message: string
  profile_photo: string
  photo_url?: string
  url?: string
}

function normalizeProfile(raw: UserProfile): UserProfile {
  return {
    ...raw,
    user_id: Number(raw.user_id),
    learning_reminders: Boolean(raw.learning_reminders),
    profile_photo: raw.profile_photo ?? '',
  }
}

export const profileService = {
  async getProfile(userId: number): Promise<UserProfile> {
    const data = await apiGet<ProfileResponse>(API_ENDPOINTS.PROFILE.GET, {
      params: { user_id: userId },
    })
    return normalizeProfile(data.profile)
  },

  async updateProfile(profile: UserProfile): Promise<UserProfile> {
    const data = await apiPost<ProfileResponse>(API_ENDPOINTS.PROFILE.UPDATE, {
      user_id: profile.user_id,
      full_name: profile.full_name.trim(),
      email: profile.email.trim().toLowerCase(),
      profile_description: profile.profile_description,
      learning_goals: profile.learning_goals,
      interests: profile.interests,
      weekly_commitment: profile.weekly_commitment,
      personalization_settings: profile.personalization_settings,
      learning_reminders: profile.learning_reminders,
    })
    return normalizeProfile(data.profile)
  },

  uploadProfilePhoto(userId: number, file: File): Promise<ProfileUploadResponse> {
    const formData = new FormData()
    formData.append('user_id', String(userId))
    formData.append('photo', file)

    return apiPost<ProfileUploadResponse, FormData>(
      API_ENDPOINTS.PROFILE.UPLOAD_PHOTO,
      formData,
    )
  },

  removeProfilePhoto(userId: number): Promise<ProfileUploadResponse> {
    const formData = new FormData()
    formData.append('user_id', String(userId))
    formData.append('action', 'remove')

    return apiPost<ProfileUploadResponse, FormData>(
      API_ENDPOINTS.PROFILE.UPLOAD_PHOTO,
      formData,
    )
  },
}
