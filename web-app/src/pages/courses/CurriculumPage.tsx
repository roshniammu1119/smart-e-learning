import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  PlayCircle,
  Sparkles,
} from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { courseService, lessonService } from '@/services'
import type { CourseItem, CourseModule } from '@/types'
import { extractErrorMessage } from '@/utils'

export function CurriculumPage() {
  const { courseId = 'c1' } = useParams()
  const { session, isGuest } = useAuth()
  const navigate = useNavigate()
  const userId = session && !session.isGuest ? session.userId : 0

  const [course, setCourse] = useState<CourseItem | null>(null)
  const [modules, setModules] = useState<CourseModule[]>([])
  const [totalLessons, setTotalLessons] = useState(0)
  const [expandedIds, setExpandedIds] = useState<Record<number, boolean>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadCurriculum = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [detailsRes, lessonsRes] = await Promise.all([
        courseService.getCourseDetails(courseId, userId),
        lessonService.getCourseLessons(courseId, userId),
      ])
      setCourse(detailsRes.course)
      setModules(lessonsRes.modules)
      setTotalLessons(lessonsRes.total_lessons)

      const defaultExpanded: Record<number, boolean> = {}
      lessonsRes.modules.forEach((m, idx) => {
        const hasIncomplete = m.lessons.some((l) => !l.is_completed)
        defaultExpanded[m.id] = idx === 0 || hasIncomplete
      })
      setExpandedIds(defaultExpanded)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load course curriculum.'))
    } finally {
      setLoading(false)
    }
  }, [courseId, userId])

  useEffect(() => {
    let active = true
    Promise.all([
      courseService.getCourseDetails(courseId, userId),
      lessonService.getCourseLessons(courseId, userId),
    ])
      .then(([detailsRes, lessonsRes]) => {
        if (!active) return
        setCourse(detailsRes.course)
        setModules(lessonsRes.modules)
        setTotalLessons(lessonsRes.total_lessons)

        const defaultExpanded: Record<number, boolean> = {}
        lessonsRes.modules.forEach((m, idx) => {
          const hasIncomplete = m.lessons.some((l) => !l.is_completed)
          defaultExpanded[m.id] = idx === 0 || hasIncomplete
        })
        setExpandedIds(defaultExpanded)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load course curriculum.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [courseId, userId])

  const stats = useMemo(() => {
    const allLessons = modules.flatMap((m) => m.lessons)
    const completed = allLessons.filter((l) => l.is_completed).length
    const total = totalLessons || allLessons.length
    const current = allLessons.find((l) => !l.is_completed) ?? allLessons[0] ?? null
    const percent = total > 0 ? Math.round((completed / total) * 100) : 0
    return { completed, total, current, percent }
  }, [modules, totalLessons])

  const openLesson = (lessonId: string) => {
    if (isGuest || userId <= 0) {
      navigate(ROUTE_PATHS.SIGN_IN, { state: { guestRestricted: true } })
      return
    }
    navigate(`/courses/${courseId}/learn/${lessonId}`)
  }

  if (loading) return <DashboardSkeleton />
  if (error) {
    return (
      <ErrorStateCard
        title="Could not load curriculum"
        message={error}
        onRetry={() => void loadCurriculum()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <Link
          to={`/courses/${courseId}`}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Course Overview</span>
        </Link>
        {!isGuest && (
          <Link
            to={`/courses/${courseId}/quiz`}
            className="inline-flex items-center gap-1.5 rounded-xl border border-violet-200 bg-violet-50 px-3.5 py-2 text-xs font-bold text-[#7C3AED] hover:bg-violet-100"
          >
            <Sparkles className="h-3.5 w-3.5" />
            <span>Take Course Quiz</span>
          </Link>
        )}
      </div>

      {/* Progress Header Card */}
      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <span className="text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
          Course Curriculum
        </span>
        <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">
          {course?.title || 'Course Modules'}
        </h1>
        <p className="mt-1 text-xs text-slate-500">
          {modules.length} modules · {course?.duration} · Progress synced automatically
        </p>

        <div className="mt-5">
          <div className="flex items-center justify-between text-xs font-semibold">
            <span className="text-slate-600">
              {stats.completed} of {stats.total} lessons complete
            </span>
            <span className="font-bold text-[#2563EB]">{stats.percent}%</span>
          </div>
          <div className="mt-2 h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
            <div
              style={{ width: `${stats.percent}%` }}
              className="h-full rounded-full bg-[#2563EB] transition-all"
            />
          </div>
        </div>

        {stats.current && (
          <button
            type="button"
            onClick={() => openLesson(stats.current!.id)}
            className="mt-5 inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700"
          >
            <PlayCircle className="h-4 w-4" />
            <span>
              {isGuest ? 'Sign In to Start Lesson' : `Continue: ${stats.current.title}`}
            </span>
          </button>
        )}
      </section>

      {/* Expandable Modules */}
      {modules.length > 0 ? (
        <div className="space-y-3">
          {modules.map((mod) => {
            const isOpen = Boolean(expandedIds[mod.id])
            const modComplete =
              mod.lessons.length > 0 && mod.lessons.every((lesson) => lesson.is_completed)

            return (
              <div
                key={mod.id}
                className="overflow-hidden rounded-2xl border border-slate-200 bg-white"
              >
                <button
                  type="button"
                  onClick={() =>
                    setExpandedIds((prev) => ({ ...prev, [mod.id]: !prev[mod.id] }))
                  }
                  className="flex w-full items-center justify-between gap-4 p-5 text-left transition hover:bg-slate-50"
                >
                  <div className="flex items-center gap-3.5">
                    <div
                      className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-xs font-bold ${
                        modComplete
                          ? 'bg-emerald-100 text-emerald-700'
                          : 'bg-blue-50 text-[#2563EB]'
                      }`}
                    >
                      {modComplete ? (
                        <CheckCircle2 className="h-4 w-4" />
                      ) : (
                        String(mod.module_number).padStart(2, '0')
                      )}
                    </div>
                    <div>
                      <h2 className="text-sm font-bold text-[#0F172A]">{mod.title}</h2>
                      <p className="text-xs text-slate-500">
                        {mod.lessons.length} lessons · {mod.duration}
                        {modComplete ? ' · Complete' : ''}
                      </p>
                    </div>
                  </div>
                  {isOpen ? (
                    <ChevronUp className="h-4 w-4 text-slate-400" />
                  ) : (
                    <ChevronDown className="h-4 w-4 text-slate-400" />
                  )}
                </button>

                {isOpen && (
                  <div className="divide-y divide-slate-100 border-t border-slate-100 bg-slate-50/40">
                    {mod.lessons.length > 0 ? (
                      mod.lessons.map((lesson) => {
                        const isCurrent = stats.current?.id === lesson.id
                        return (
                          <button
                            key={lesson.id}
                            type="button"
                            onClick={() => openLesson(lesson.id)}
                            className="flex w-full items-center justify-between px-5 py-3.5 text-left transition hover:bg-blue-50/50"
                          >
                            <div className="flex items-center gap-3">
                              {lesson.is_completed ? (
                                <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
                              ) : (
                                <PlayCircle
                                  className={`h-4 w-4 shrink-0 ${
                                    isCurrent ? 'text-[#2563EB]' : 'text-slate-400'
                                  }`}
                                />
                              )}
                              <div>
                                <div
                                  className={`text-xs font-bold ${
                                    isCurrent ? 'text-[#2563EB]' : 'text-[#0F172A]'
                                  }`}
                                >
                                  Topic {lesson.lesson_number}: {lesson.title}
                                </div>
                                <span className="text-[10px] font-medium text-slate-500">
                                  Flashcards · Structured AI Notes · Dynamic Quiz
                                  {lesson.latest_quiz_score !== null && lesson.latest_quiz_score !== undefined
                                    ? ` · Score: ${lesson.latest_quiz_score}%`
                                    : ''}
                                </span>
                              </div>
                            </div>
                            <span className="text-xs font-medium text-slate-500">
                              {lesson.duration}
                            </span>
                          </button>
                        )
                      })
                    ) : (
                      <div className="px-5 py-4 text-xs text-slate-500">
                        No lessons published in this module yet.
                      </div>
                    )}
                  </div>
                )}
              </div>
            )
          })}
        </div>
      ) : (
        <EmptyStateCard
          title="No curriculum modules found"
          description="Modules and lessons for this course have not been published yet."
        />
      )}
    </div>
  )
}
