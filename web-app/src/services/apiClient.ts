import axios, { type AxiosRequestConfig } from 'axios'
import { API_BASE_URL, clearStoredSession, getStoredSession } from '@/utils'
import { ApiError, normalizeAxiosError, type BackendErrorPayload } from './apiError'

export const SESSION_EXPIRED_EVENT = 'learnai:session-expired'

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const session = getStoredSession()
  if (session?.token && !session.isGuest) {
    config.headers.Authorization = `Bearer ${session.token}`
  }

  // Let the browser automatically generate multipart/form-data boundary for FormData
  if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }

  return config
})

apiClient.interceptors.response.use(
  (response) => {
    const data = response.data as BackendErrorPayload | undefined
    if (data && typeof data === 'object' && data.success === false) {
      throw new ApiError({
        status: response.status,
        message: data.message || 'Request failed',
        isSessionExpired: data.valid === false,
        payload: data,
      })
    }
    return response
  },
  (error) => {
    const normalized = normalizeAxiosError(error)
    if (normalized.isSessionExpired) {
      clearStoredSession()
      if (typeof window !== 'undefined') {
        window.dispatchEvent(
          new CustomEvent(SESSION_EXPIRED_EVENT, { detail: normalized.message }),
        )
      }
    }
    return Promise.reject(normalized)
  },
)

export async function apiGet<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const response = await apiClient.get<T>(url, config)
  return response.data
}

export async function apiPost<T, D = unknown>(
  url: string,
  data?: D,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await apiClient.post<T>(url, data, config)
  return response.data
}
