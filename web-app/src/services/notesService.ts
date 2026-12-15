import type { LessonNote } from '@/types'
import { apiGet, apiPost } from './apiClient'
import { API_ENDPOINTS } from './endpoints'

export interface NotesListResponse {
  success: boolean
  user_id: number
  count: number
  notes: LessonNote[]
}

export interface AddNoteResponse {
  success: boolean
  note_id: number
  message: string
}

export interface DeleteNoteResponse {
  success: boolean
  note_id: number
  message: string
}

export const notesService = {
  getNotes(userId: number, courseId?: string, lessonId?: string): Promise<NotesListResponse> {
    return apiGet<NotesListResponse>(API_ENDPOINTS.NOTES.LIST, {
      params: {
        user_id: userId,
        ...(courseId ? { course_id: courseId } : {}),
        ...(lessonId ? { lesson_id: lessonId } : {}),
      },
    })
  },

  addNote(payload: {
    user_id: number
    course_id: string
    lesson_id: string
    timestamp_marker: string
    title: string
    content: string
  }): Promise<AddNoteResponse> {
    return apiPost<AddNoteResponse>(API_ENDPOINTS.NOTES.ADD, payload)
  },

  deleteNote(userId: number, noteId: number | string): Promise<DeleteNoteResponse> {
    return apiPost<DeleteNoteResponse>(API_ENDPOINTS.NOTES.DELETE, {
      user_id: userId,
      note_id: Number(noteId),
    })
  },
}
