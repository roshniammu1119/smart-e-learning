import type { AxiosError } from 'axios'

export interface BackendErrorPayload {
  success?: boolean
  valid?: boolean
  message?: string
}

export class ApiError extends Error {
  readonly status: number
  readonly isNetworkError: boolean
  readonly isSessionExpired: boolean
  readonly payload?: BackendErrorPayload

  constructor(options: {
    message: string
    status?: number
    isNetworkError?: boolean
    isSessionExpired?: boolean
    payload?: BackendErrorPayload
  }) {
    super(options.message)
    this.name = 'ApiError'
    this.status = options.status ?? 0
    this.isNetworkError = Boolean(options.isNetworkError)
    this.isSessionExpired = Boolean(options.isSessionExpired)
    this.payload = options.payload
  }
}

export function normalizeAxiosError(error: unknown): ApiError {
  if (error instanceof ApiError) {
    return error
  }

  const axiosErr = error as AxiosError<BackendErrorPayload> | undefined
  if (!axiosErr || !axiosErr.isAxiosError) {
    return new ApiError({
      message: error instanceof Error ? error.message : 'Unexpected error occurred',
    })
  }

  if (!axiosErr.response) {
    const isTimeout = axiosErr.code === 'ECONNABORTED'
    return new ApiError({
      status: 0,
      isNetworkError: true,
      message: isTimeout
        ? 'Backend connection timed out. Please verify XAMPP Apache is running.'
        : 'Cannot reach backend server. Please verify XAMPP Apache is running and proxy/URL settings are correct.',
    })
  }

  const { status, data } = axiosErr.response
  const isSessionExpired =
    (status === 401 || status === 403) && data?.valid === false

  return new ApiError({
    status,
    isNetworkError: false,
    isSessionExpired,
    payload: data,
    message: data?.message || `Server request failed (HTTP ${status})`,
  })
}
