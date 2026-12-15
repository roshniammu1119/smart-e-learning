import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Award, BarChart3, CheckCircle2, Clock, Flame, Sparkles, Target } from 'lucide-react'
import { DashboardSkeleton, ErrorStateCard, WeeklyActivityChart } from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { analyticsService } from '@/services'
import type { AnalyticsData } from '@/types'
import { extractErrorMessage } from '@/utils'

const FILTERS = ['This week', 'This month', 'All time'] as const

export function AnalyticsPage() {
  const { session } = useAuth()
  const userId = session?.userId ?? 0

  const [selectedFilter, setSelectedFilter] = useState<(typeof FILTERS)[number]>('This week')
  const [analytics, setAnalytics] = useState<AnalyticsData | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadAnalytics = useCallback(
    async (filter: string, initial = false) => {
      if (userId <= 0) return
      if (initial) setLoading(true)
      setError(null)
      try {
        const res = await analyticsService.getAnalytics(userId, filter)
        setAnalytics(res.analytics)
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load learning analytics.'))
      } finally {
        setLoading(false)
      }
    },
    [userId],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    analyticsService
      .getAnalytics(userId, selectedFilter)
      .then((res) => {
        if (!active) return
        setAnalytics(res.analytics)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load learning analytics.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [selectedFilter, userId])

  if (loading) return <DashboardSkeleton />
  if (error || !analytics) {
    return (
      <ErrorStateCard
        title="Unable to load analytics"
        message={error || 'Analytics unavailable.'}
        onRetry={() => void loadAnalytics(selectedFilter, true)}
      />
    )
  }

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6">
        <div>
          <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
            <BarChart3 className="h-3.5 w-3.5" />
            <span>Performance Insights</span>
          </span>
          <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">Learning Analytics</h1>
        </div>

        <div className="flex items-center gap-2">
          {FILTERS.map((filter) => (
            <button
              key={filter}
              type="button"
              onClick={() => setSelectedFilter(filter)}
              className={`rounded-full border px-3.5 py-1.5 text-xs font-bold transition ${
                selectedFilter === filter
                  ? 'border-[#2563EB] bg-[#2563EB] text-white'
                  : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
              }`}
            >
              {filter}
            </button>
          ))}
        </div>
      </header>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>Study Time</span>
            <Clock className="h-4 w-4 text-[#2563EB]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">{analytics.study_time_week}</div>
          <div className="mt-1 text-xs font-medium text-emerald-600">{analytics.study_time_diff}</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>Learning Streak</span>
            <Flame className="h-4 w-4 text-amber-500" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">{analytics.streak_days} days</div>
          <div className="mt-1 text-xs text-slate-500">Active consecutive study habit</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>Courses Completed</span>
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {analytics.completed_courses_count}
          </div>
          <div className="mt-1 text-xs text-slate-500">Completed curriculums</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-500">
            <span>Quiz Accuracy</span>
            <Target className="h-4 w-4 text-[#7C3AED]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {analytics.average_quiz_accuracy}%
          </div>
          <div className="mt-1 text-xs text-slate-500">Average across submitted quizzes</div>
        </div>
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <h2 className="text-base font-bold text-[#0F172A]">Your Week in Minutes</h2>
        <p className="text-xs text-slate-500">Daily distribution ({selectedFilter})</p>
        <div className="mt-4">
          <WeeklyActivityChart
            bars={analytics.chart_bars}
            weeklyGoalDoneHours={analytics.weekly_goal_done_hours}
            weeklyGoalTotalHours={analytics.weekly_goal_total_hours}
            weeklyGoalPercent={analytics.weekly_goal_percent}
          />
        </div>
      </section>

      <div className="grid gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-violet-200 bg-violet-50/70 p-5">
          <div className="flex items-center gap-2 text-xs font-bold text-[#7C3AED]">
            <Sparkles className="h-4 w-4" />
            <span>AI Study Insight</span>
          </div>
          <p className="mt-2 text-xs leading-relaxed text-slate-700">
            You&apos;ve reached {analytics.weekly_goal_percent}% of your weekly{' '}
            {analytics.weekly_goal_total_hours}-hour goal with {analytics.average_quiz_accuracy}%
            quiz accuracy. Keeping short daily sessions preserves your {analytics.streak_days}-day
            streak.
          </p>
        </div>

        <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5">
          <div>
            <h3 className="text-sm font-bold text-[#0F172A]">Explore Deeper Breakdown</h3>
            <p className="mt-1 text-xs text-slate-500">
              View your skill toolkit mastery or check earned certificates.
            </p>
          </div>
          <div className="mt-4 flex flex-wrap gap-3">
            <Link
              to={ROUTE_PATHS.SKILLS}
              className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white hover:bg-blue-700"
            >
              Skill Performance →
            </Link>
            <Link
              to={ROUTE_PATHS.ACHIEVEMENTS}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
            >
              <Award className="h-3.5 w-3.5 text-amber-500" />
              <span>Achievements</span>
            </Link>
          </div>
        </div>
      </div>
    </div>
  )
}
