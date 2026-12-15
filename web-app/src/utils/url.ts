const RAW_API_BASE = import.meta.env.VITE_API_BASE_URL?.trim() || '/api'
const RAW_BACKEND_URL =
  import.meta.env.VITE_BACKEND_URL?.trim() || 'http://localhost/E_LEARNING_BE'

export const API_BASE_URL = RAW_API_BASE.replace(/\/+$/, '')
export const BACKEND_ORIGIN_URL = RAW_BACKEND_URL.replace(/\/+$/, '')

const KNOWN_COURSE_THUMBNAILS = new Set([
  'ai1',
  'c1',
  'exp1',
  'exp2',
  'exp3',
  'exp4',
  'exp5',
  'exp6',
])

/**
 * Resolves a relative backend asset path (e.g. `upload/profiles/avatar.jpg` or
 * `upload/videos/lesson.mp4`) so it works seamlessly through the Vite `/api` proxy
 * in development and against `VITE_BACKEND_URL` / `VITE_API_BASE_URL` in production.
 */
export function resolveBackendUrl(assetPath?: string | null): string {
  if (!assetPath) return ''
  const trimmed = assetPath.trim()
  if (!trimmed) return ''
  if (
    /^https?:\/\//i.test(trimmed) ||
    trimmed.startsWith('blob:') ||
    trimmed.startsWith('data:')
  ) {
    return trimmed
  }
  const cleanPath = trimmed.replace(/^\/+/, '')
  const mediaBase = API_BASE_URL.startsWith('/') ? API_BASE_URL : BACKEND_ORIGIN_URL
  return `${mediaBase}/${cleanPath}`
}

/**
 * Resolves a course thumbnail URL, falling back to the verified static course
 * artwork in `upload/courses/` when `courses.thumbnail_url` is empty in MySQL.
 */
export function resolveCourseThumbnailUrl(courseId: string, thumbnailUrl?: string | null): string {
  if (thumbnailUrl && thumbnailUrl.trim()) {
    return resolveBackendUrl(thumbnailUrl)
  }
  if (KNOWN_COURSE_THUMBNAILS.has(courseId)) {
    return resolveBackendUrl(`upload/courses/course_${courseId}.jpg`)
  }
  return ''
}
