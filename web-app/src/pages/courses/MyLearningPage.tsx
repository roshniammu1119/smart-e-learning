import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { BookOpen, CheckCircle2, Clock, ListChecks, Play } from 'lucide-react'
import {
  CourseGridSkeleton,
  EmptyStateCard,
  ErrorStateCard,
  StatusBadge,
} from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { enrollmentService, type EnrolledCoursesResponse } from '@/services'
import { extractErrorMessage } from '@/utils'

const FILTERS = ['All', 'Currently Learning', 'Completed'] as const

export function MyLearningPage() {
  const { session } = useAuth()
  const userId = session?.userId ?? 0

  const [selectedFilter, setSelectedFilter] = useState<(typeof FILTERS)[number]>('All')
  const [payload, setPayload] = useState<EnrolledCoursesResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadEnrolled = useCallback(
    async (filter: string, initial = false) => {
      if (userId <= 0) return
      if (initial) setLoading(true)
      setError(null)
      try {
        const res = await enrollmentService.getEnrolledCourses(userId, filter)
        setPayload(res)
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load enrolled courses.'))
      } finally {
        setLoading(false)
      }
    },
    [userId],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    enrollmentService
      .getEnrolledCourses(userId, selectedFilter)
      .then((res) => {
        if (!active) return
        setPayload(res)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load enrolled courses.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [selectedFilter, userId])

  if (loading) return <CourseGridSkeleton />
  if (error || !payload) {
    return (
      <ErrorStateCard
        title="Unable to load My Learning"
        message={error || 'Enrollment data unavailable.'}
        onRetry={() => void loadEnrolled(selectedFilter, true)}
      />
    )
  }

  const overallPct = Math.round((payload.overall_completion_percent || 0) * 100)

  return (
    <div className="space-y-6">
      <header className="rounded-2xl bg-gradient-to-r from-[#0F172A] to-[#1E293B] p-6 text-white">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <span className="text-[11px] font-bold tracking-wider text-slate-400 uppercase">
              Your Study Desk
            </span>
            <h1 className="mt-1 text-2xl font-bold sm:text-3xl">My Learning</h1>
            <p className="mt-1 text-sm text-slate-300">
              {payload.in_progress_count} in progress · {payload.completed_count} completed ·{' '}
              {payload.total_enrolled} total enrolled
            </p>
          </div>
          <div className="flex items-center gap-3 rounded-2xl border border-slate-700 bg-slate-800/70 px-5 py-3">
            <div>
              <div className="text-[10px] font-bold tracking-wider text-slate-400 uppercase">
                Overall Progress
              </div>
              <div className="text-2xl font-extrabold text-white">{overallPct}%</div>
            </div>
          </div>
        </div>
      </header>

      {/* Filter Tabs */}
      <div className="flex flex-wrap items-center gap-2">
        {FILTERS.map((filter) => {
          const active = selectedFilter === filter
          return (
            <button
              key={filter}
              type="button"
              onClick={() => setSelectedFilter(filter)}
              className={`rounded-full border px-4 py-1.5 text-xs font-bold transition ${
                active
                  ? 'border-[#2563EB] bg-[#2563EB] text-white'
                  : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              {filter}
            </button>
          )
        })}
      </div>

      {payload.courses.length > 0 ? (
        <div className="grid gap-4 md:grid-cols-2">
          {payload.courses.map((course) => {
            const pct = Math.round(course.progress_percent * 100)
            const learnUrl = course.current_lesson_id
              ? `/courses/${course.course_id}/learn/${course.current_lesson_id}`
              : `/courses/${course.course_id}/learn`

            return (
              <div
                key={course.course_id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[10px] font-bold tracking-wider text-[#7C3AED] uppercase">
                      {course.category}
                    </span>
                    <StatusBadge variant={course.is_completed ? 'success' : 'primary'}>
                      {course.status}
                    </StatusBadge>
                  </div>

                  <h2 className="mt-2 text-lg font-bold text-[#0F172A]">{course.title}</h2>
                  <p className="mt-1 text-xs text-slate-600">{course.current_lesson}</p>

                  <div className="mt-4 flex items-center justify-between text-xs text-slate-500">
                    <span>
                      {course.completed_lessons} of {course.total_lessons} topics completed
                    </span>
                    <span className="font-bold text-[#2563EB]">{pct}%</span>
                  </div>
                  <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-slate-100">
                    <div
                      style={{ width: `${Math.min(100, pct)}%` }}
                      className={`h-full rounded-full ${
                        course.is_completed ? 'bg-emerald-500' : 'bg-[#2563EB]'
                      }`}
                    />
                  </div>

                  <div className="mt-3 flex items-center gap-4 text-[11px] text-slate-400">
                    <span className="inline-flex items-center gap-1">
                      <Clock className="h-3.5 w-3.5" />
                      <span>Last accessed: {course.last_accessed}</span>
                    </span>
                    {course.duration && (
                      <span className="inline-flex items-center gap-1">
                        <BookOpen className="h-3.5 w-3.5" />
                        <span>{course.duration}</span>
                      </span>
                    )}
                  </div>
                </div>

                <div className="mt-5 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
                  <Link
                    to={learnUrl}
                    className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700"
                  >
                    {course.is_completed ? (
                      <CheckCircle2 className="h-3.5 w-3.5" />
                    ) : (
                      <Play className="h-3.5 w-3.5 fill-current" />
                    )}
                    <span>{course.is_completed ? 'Review Course' : 'Continue Learning'}</span>
                  </Link>
                  <Link
                    to={`/courses/${course.course_id}/curriculum`}
                    className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <ListChecks className="h-3.5 w-3.5" />
                    <span>Curriculum</span>
                  </Link>
                </div>
              </div>
            )
          })}
        </div>
      ) : (
        <EmptyStateCard
          title={`No courses under "${selectedFilter}"`}
          description="Explore the catalog and enroll in a course to start building your learning streak."
          action={
            <Link
              to={ROUTE_PATHS.EXPLORE}
              className="inline-flex rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
            >
              Browse Courses
            </Link>
          }
        />
      )}
    </div>
  )
}
