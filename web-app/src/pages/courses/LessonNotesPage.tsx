import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
  AlertCircle,
  ArrowLeft,
  Clock,
  Loader2,
  NotebookPen,
  Plus,
  Trash2,
} from 'lucide-react'
import { ConfirmDialog, DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { notesService } from '@/services'
import type { LessonNote } from '@/types'
import { extractErrorMessage } from '@/utils'

export function LessonNotesPage() {
  const { courseId = 'c1' } = useParams()
  const { session } = useAuth()
  const { showToast } = useToast()
  const userId = session?.userId ?? 0

  const [scope, setScope] = useState<'course' | 'all'>('course')
  const [notes, setNotes] = useState<LessonNote[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [title, setTitle] = useState('')
  const [timestampMarker, setTimestampMarker] = useState('04:18')
  const [content, setContent] = useState('')
  const [formError, setFormError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [deletingId, setDeletingId] = useState<string | number | null>(null)
  const [pendingDeleteNote, setPendingDeleteNote] = useState<LessonNote | null>(null)

  const fetchNotesList = useCallback(
    async (activeScope: 'course' | 'all') => {
      if (userId <= 0) return
      setError(null)
      try {
        const res = await notesService.getNotes(
          userId,
          activeScope === 'course' ? courseId : undefined,
        )
        setNotes(res.notes)
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to fetch lesson notes.'))
      } finally {
        setLoading(false)
      }
    },
    [courseId, userId],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    notesService
      .getNotes(userId, scope === 'course' ? courseId : undefined)
      .then((res) => {
        if (!active) return
        setNotes(res.notes)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to fetch lesson notes.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [courseId, scope, userId])

  const handleAddNote = async (e: FormEvent) => {
    e.preventDefault()
    setFormError(null)
    if (!content.trim()) {
      setFormError('Note content cannot be empty.')
      return
    }
    if (userId <= 0) return

    setSaving(true)
    try {
      await notesService.addNote({
        user_id: userId,
        course_id: courseId,
        lesson_id: '13',
        timestamp_marker: timestampMarker.trim() || '00:00',
        title: title.trim() || 'Lesson Note',
        content: content.trim(),
      })
      setTitle('')
      setContent('')
      showToast('Lesson note saved.')
      await fetchNotesList(scope)
    } catch (err) {
      setFormError(extractErrorMessage(err, 'Could not save note.'))
    } finally {
      setSaving(false)
    }
  }

  const handleDeleteNote = async () => {
    if (userId <= 0 || !pendingDeleteNote) return
    const targetId = pendingDeleteNote.id
    setDeletingId(targetId)
    try {
      await notesService.deleteNote(userId, targetId)
      setNotes((prev) => prev.filter((n) => String(n.id) !== String(targetId)))
      setPendingDeleteNote(null)
      showToast('Note deleted.', 'info')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not delete note.'), 'error')
    } finally {
      setDeletingId(null)
    }
  }

  if (loading) return <DashboardSkeleton />
  if (error) {
    return (
      <ErrorStateCard
        title="Could not load notes"
        message={error}
        onRetry={() => void fetchNotesList(scope)}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <Link
            to={`/courses/${courseId}/learn`}
            className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-[#0F172A] hover:bg-slate-50"
          >
            <ArrowLeft className="h-4 w-4" />
          </Link>
          <div>
            <h1 className="text-xl font-bold text-[#0F172A]">Your Lesson Notes</h1>
            <p className="text-xs text-slate-500">Course: {courseId.toUpperCase()}</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setScope('course')}
            className={`rounded-full border px-3.5 py-1.5 text-xs font-bold transition ${
              scope === 'course'
                ? 'border-[#2563EB] bg-[#2563EB] text-white'
                : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            This course
          </button>
          <button
            type="button"
            onClick={() => setScope('all')}
            className={`rounded-full border px-3.5 py-1.5 text-xs font-bold transition ${
              scope === 'all'
                ? 'border-[#2563EB] bg-[#2563EB] text-white'
                : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            All notes
          </button>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Add Note Form */}
        <form
          onSubmit={handleAddNote}
          className="h-fit space-y-4 rounded-2xl border border-slate-200 bg-white p-5"
        >
          <div className="flex items-center gap-2 text-sm font-bold text-[#0F172A]">
            <NotebookPen className="h-4 w-4 text-[#2563EB]" />
            <span>Capture a Thought</span>
          </div>

          {formError && (
            <div className="flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-700">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{formError}</span>
            </div>
          )}

          <div>
            <label htmlFor="note-title" className="block text-xs font-bold text-slate-700">
              Title
            </label>
            <input
              id="note-title"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. Key insight on usability"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <div>
            <label htmlFor="note-ts" className="block text-xs font-bold text-slate-700">
              Timestamp marker
            </label>
            <input
              id="note-ts"
              type="text"
              value={timestampMarker}
              onChange={(e) => setTimestampMarker(e.target.value)}
              placeholder="04:18"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <div>
            <label htmlFor="note-content" className="block text-xs font-bold text-slate-700">
              Note content
            </label>
            <textarea
              id="note-content"
              rows={4}
              value={content}
              onChange={(e) => {
                setContent(e.target.value)
                setFormError(null)
              }}
              placeholder="Write your takeaway..."
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <button
            type="submit"
            disabled={saving}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
          >
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Plus className="h-4 w-4" />}
            <span>{saving ? 'Saving...' : 'Add Note'}</span>
          </button>
        </form>

        {/* Notes List */}
        <div className="space-y-3 lg:col-span-2">
          {notes.length > 0 ? (
            notes.map((note) => (
              <div
                key={note.id}
                className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-200"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-2 text-xs font-bold text-[#2563EB]">
                    <Clock className="h-3.5 w-3.5" />
                    <span>{note.timestamp_marker}</span>
                    {note.course_id && (
                      <span className="rounded bg-slate-100 px-2 py-0.5 text-[10px] text-slate-600 uppercase">
                        {note.course_id}
                      </span>
                    )}
                  </div>
                  <button
                    type="button"
                    disabled={deletingId === note.id}
                    onClick={() => setPendingDeleteNote(note)}
                    aria-label="Delete note"
                    className="rounded-lg p-1.5 text-slate-400 transition hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                <h2 className="mt-2 text-sm font-bold text-[#0F172A]">{note.title}</h2>
                <p className="mt-1 text-xs leading-relaxed text-slate-600">{note.content}</p>
              </div>
            ))
          ) : (
            <EmptyStateCard
              title="No notes yet"
              description="Capture your first lesson insight using the form."
            />
          )}
        </div>
      </div>

      <ConfirmDialog
        open={Boolean(pendingDeleteNote)}
        title="Delete this lesson note?"
        description={
          pendingDeleteNote
            ? `"${pendingDeleteNote.title}" will be permanently removed from your account.`
            : ''
        }
        confirmLabel="Delete Note"
        pending={pendingDeleteNote !== null && deletingId === pendingDeleteNote.id}
        onConfirm={() => void handleDeleteNote()}
        onCancel={() => setPendingDeleteNote(null)}
      />
    </div>
  )
}
