import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  ArrowRight,
  Layers,
  Loader2,
  PlayCircle,
  RefreshCw,
  SlidersHorizontal,
  Sparkles,
  Star,
} from 'lucide-react'
import {
  DashboardSkeleton,
  EmptyStateCard,
  ErrorStateCard,
  StatusBadge,
} from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { aiService, type RecommendationsResponse } from '@/services'
import { extractErrorMessage } from '@/utils'

export function AiRecommendationsPage() {
  const { session } = useAuth()
  const userId = session?.userId ?? 0

  const [selectedContextCourseId, setSelectedContextCourseId] = useState('')
  const [data, setData] = useState<RecommendationsResponse | null>(null)
  const [courseOptions, setCourseOptions] = useState<Array<{ id: string; title: string }>>([])
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const refreshRecommendations = useCallback(
    async (courseId: string, showFullLoader = false) => {
      if (userId <= 0) return
      if (showFullLoader) {
        setLoading(true)
      } else {
        setRefreshing(true)
      }
      setError(null)
      try {
        const res = await aiService.getRecommendations({
          userId,
          courseId: courseId || undefined,
        })
        setData(res)
        if (!courseId && res.recommendations.length > 0) {
          setCourseOptions(res.recommendations.map((c) => ({ id: c.id, title: c.title })))
        }
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load AI recommendations.'))
      } finally {
        setLoading(false)
        setRefreshing(false)
      }
    },
    [userId],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    aiService
      .getRecommendations({
        userId,
        courseId: selectedContextCourseId || undefined,
      })
      .then((res) => {
        if (!active) return
        setData(res)
        if (!selectedContextCourseId && res.recommendations.length > 0) {
          setCourseOptions(res.recommendations.map((c) => ({ id: c.id, title: c.title })))
        }
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load AI recommendations.'))
      })
      .finally(() => {
        if (!active) return
        setLoading(false)
        setRefreshing(false)
      })
    return () => {
      active = false
    }
  }, [selectedContextCourseId, userId])

  if (loading) return <DashboardSkeleton />
  if (error && !data) {
    return (
      <ErrorStateCard
        title="Could not load recommendations"
        message={error}
        onRetry={() => void refreshRecommendations(selectedContextCourseId, true)}
      />
    )
  }
  if (!data) return null

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6">
        <div>
          <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#7C3AED] uppercase">
            <Sparkles className="h-3.5 w-3.5" />
            <span>Personalized Ranking Engine</span>
          </span>
          <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">AI Course Recommendations</h1>
          <p className="mt-1 text-xs text-slate-600">
            Ranked by your interests ({data.user_interests || 'General'}), skill level (
            {data.user_skill_level}), enrollment history, and course quality.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            disabled={refreshing}
            onClick={() => void refreshRecommendations(selectedContextCourseId)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            {refreshing ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin text-[#7C3AED]" />
            ) : (
              <RefreshCw className="h-3.5 w-3.5 text-[#7C3AED]" />
            )}
            <span>Re-rank</span>
          </button>
          <Link
            to={ROUTE_PATHS.PROFILE_EDIT}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-4 py-2.5 text-xs font-bold text-[#0F172A] hover:bg-slate-100"
          >
            <SlidersHorizontal className="h-3.5 w-3.5 text-[#2563EB]" />
            <span>Refine Interests &amp; Goals</span>
          </Link>
        </div>
      </header>

      {/* Context Course Selector & Scoring Weights */}
      <section className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white px-5 py-4">
        <div className="flex items-center gap-2 text-xs text-slate-600">
          <Layers className="h-4 w-4 text-[#2563EB]" />
          <span>
            <strong className="text-[#0F172A]">Scoring weights:</strong> Interests &amp; Categories
            (40 pts) · Skill Level (25 pts) · History Synergy (20 pts) · Quality &amp; Popularity
            (15 pts)
          </span>
        </div>
        {courseOptions.length > 0 && (
          <div className="flex items-center gap-2">
            <label htmlFor="contextCourse" className="text-xs font-bold text-slate-600">
              Active Course Context:
            </label>
            <select
              id="contextCourse"
              value={selectedContextCourseId}
              onChange={(e) => {
                setRefreshing(true)
                setSelectedContextCourseId(e.target.value)
              }}
              className="rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-[#0F172A] outline-none focus:border-[#7C3AED]"
            >
              <option value="">All Profile Signals</option>
              {courseOptions.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.title}
                </option>
              ))}
            </select>
          </div>
        )}
      </section>

      {error && (
        <div className="flex items-center justify-between rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-medium text-red-700">
          <span>{error}</span>
          <button
            type="button"
            onClick={() => void refreshRecommendations(selectedContextCourseId)}
            className="font-bold underline"
          >
            Retry
          </button>
        </div>
      )}

      {data.recommended_next_topic && (
        <section className="rounded-2xl border border-violet-200 bg-violet-50/70 p-5">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <span className="text-[10px] font-bold tracking-wider text-[#7C3AED] uppercase">
                AI Study Priority · {data.recommended_next_topic.recommended_difficulty}
              </span>
              <h2 className="mt-1 text-base font-bold text-[#0F172A]">
                {data.recommended_next_topic.recommended_action}
              </h2>
              <p className="mt-0.5 text-xs text-slate-600">
                {data.recommended_next_topic.reason}
              </p>
            </div>
            <Link
              to={`/courses/${data.recommended_next_topic.course_id}/learn/${data.recommended_next_topic.topic_id}`}
              className="inline-flex items-center gap-2 rounded-xl bg-[#7C3AED] px-4 py-2.5 text-xs font-bold text-white hover:bg-violet-700"
            >
              <PlayCircle className="h-4 w-4" />
              <span>Open Topic Workspace</span>
            </Link>
          </div>
        </section>
      )}

      {data.topic_recommendations && data.topic_recommendations.length > 0 && (
        <section className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="text-sm font-bold text-[#0F172A]">
            Performance-Driven Topic &amp; Revision Plan
          </h2>
          <div className="mt-3 grid gap-3 sm:grid-cols-2">
            {data.topic_recommendations.slice(0, 4).map((trec) => (
              <Link
                key={`${trec.topic_id}-${trec.recommendation_type}`}
                to={`/courses/${trec.course_id}/learn/${trec.topic_id}`}
                className="rounded-xl border border-slate-200 bg-slate-50 p-3.5 text-xs transition hover:border-blue-300 hover:bg-blue-50/40"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-bold text-[#0F172A]">{trec.recommended_action}</span>
                  <StatusBadge
                    variant={trec.recommendation_type === 'revise_topic' ? 'purple' : 'primary'}
                  >
                    {trec.recommended_difficulty}
                  </StatusBadge>
                </div>
                <p className="mt-1 text-[11px] text-slate-600">{trec.reason}</p>
              </Link>
            ))}
          </div>
        </section>
      )}

      {data.recommendations.length > 0 ? (
        <div className="space-y-3">
          {data.recommendations.map((course, idx) => (
            <Link
              key={course.id}
              to={`/courses/${course.id}`}
              className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-violet-300 sm:flex-row sm:items-center"
            >
              <div className="flex items-start gap-4">
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-violet-50 text-sm font-extrabold text-[#7C3AED]">
                  {String(idx + 1).padStart(2, '0')}
                </div>
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <StatusBadge variant="purple">
                      {course.match_percentage || 'Match'}
                    </StatusBadge>
                    <span className="text-xs font-semibold text-slate-500">
                      {course.category} · {course.level} · {course.duration}
                    </span>
                    <span className="inline-flex items-center gap-1 text-xs font-bold text-[#0F172A]">
                      <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
                      {Number(course.rating).toFixed(1)}
                    </span>
                  </div>
                  <h2 className="mt-1.5 text-base font-bold text-[#0F172A]">{course.title}</h2>
                  <p className="mt-1 text-xs text-slate-600">{course.match_reason}</p>
                  {course.skills_list && course.skills_list.length > 0 && (
                    <div className="mt-2 flex flex-wrap gap-1.5">
                      {course.skills_list.slice(0, 4).map((sk) => (
                        <span
                          key={sk}
                          className="rounded-md bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-600"
                        >
                          {sk}
                        </span>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <span className="inline-flex shrink-0 items-center gap-1 text-xs font-bold text-[#2563EB]">
                <span>{course.is_enrolled ? 'Continue Course' : 'View Course'}</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </span>
            </Link>
          ))}
        </div>
      ) : (
        <EmptyStateCard
          title="No recommendations available yet"
          description="Set your interests and weekly goals to activate AI recommendations."
        />
      )}
    </div>
  )
}
