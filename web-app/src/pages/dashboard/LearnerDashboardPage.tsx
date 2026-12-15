import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  Award,
  BarChart3,
  Bell,
  BookOpen,
  Bot,
  Calendar,
  CheckCheck,
  Clock,
  Flame,
  Play,
  RefreshCw,
  Search,
  Sparkles,
  Target,
} from 'lucide-react'
import {
  CourseCard,
  DashboardSkeleton,
  EmptyStateCard,
  ErrorStateCard,
  StatusBadge,
  WeeklyActivityChart,
} from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import {
  achievementsService,
  aiService,
  analyticsService,
  courseService,
  enrollmentService,
  notificationsService,
  plannerService,
  profileService,
  type AchievementsResponse,
  type NotificationsResponse,
  type PlannerResponse,
  type RecommendationsResponse,
} from '@/services'
import type { AnalyticsData, CourseItem, EnrolledCourse, UserProfile } from '@/types'
import { extractErrorMessage, getUserInitials, resolveBackendUrl } from '@/utils'

const ANALYTICS_FILTERS = ['This week', 'This month', 'All time'] as const
const ENROLLMENT_FILTERS = ['All', 'In Progress', 'Completed'] as const

interface LearnerDashboardState {
  profile: UserProfile | null
  analytics: AnalyticsData | null
  enrolledCourses: EnrolledCourse[]
  enrolledSummary: {
    total: number
    completed: number
    inProgress: number
    overallPercent: number
  }
  recommendations: RecommendationsResponse | null
  popularCourses: CourseItem[]
  planner: PlannerResponse | null
  notifications: NotificationsResponse | null
  achievements: AchievementsResponse | null
}

export function LearnerDashboardPage() {
  const { session, profile: authProfile, updateProfileData } = useAuth()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [data, setData] = useState<LearnerDashboardState | null>(null)
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const [searchQuery, setSearchQuery] = useState('')
  const [analyticsFilter, setAnalyticsFilter] = useState<string>('This week')
  const [analyticsLoading, setAnalyticsLoading] = useState(false)
  const [enrollmentFilter, setEnrollmentFilter] =
    useState<(typeof ENROLLMENT_FILTERS)[number]>('All')
  const [bookmarkPendingIds, setBookmarkPendingIds] = useState<Record<string, boolean>>({})
  const [markingRead, setMarkingRead] = useState(false)

  const fetchDashboardPayload = useCallback(
    async (uid: number, filter: string): Promise<LearnerDashboardState> => {
      const [
        profileRes,
        analyticsRes,
        enrolledRes,
        recsRes,
        coursesRes,
        plannerRes,
        notifRes,
        achRes,
      ] = await Promise.all([
        profileService.getProfile(uid),
        analyticsService.getAnalytics(uid, filter),
        enrollmentService.getEnrolledCourses(uid, 'All'),
        aiService.getRecommendations({ userId: uid }),
        courseService.getCourses({ userId: uid }),
        plannerService.getPlanner(uid),
        notificationsService.getNotifications(uid, 'All'),
        achievementsService.getAchievements(uid),
      ])

      updateProfileData(profileRes)

      const bookmarkMap = new Map<string, boolean>()
      coursesRes.courses.forEach((c) => {
        bookmarkMap.set(c.id, Boolean(c.is_bookmarked))
      })
      const enrichedRecs: RecommendationsResponse = {
        ...recsRes,
        recommendations: recsRes.recommendations.map((c) => ({
          ...c,
          is_bookmarked: bookmarkMap.get(c.id) ?? Boolean(c.is_bookmarked),
        })),
      }

      return {
        profile: profileRes,
        analytics: analyticsRes.analytics,
        enrolledCourses: enrolledRes.courses,
        enrolledSummary: {
          total: enrolledRes.total_enrolled,
          completed: enrolledRes.completed_count,
          inProgress: enrolledRes.in_progress_count,
          overallPercent: enrolledRes.overall_completion_percent,
        },
        recommendations: enrichedRecs,
        popularCourses: coursesRes.courses,
        planner: plannerRes,
        notifications: notifRes,
        achievements: achRes,
      }
    },
    [updateProfileData],
  )

  const loadDashboard = useCallback(
    async (isBackgroundRefresh = false) => {
      if (userId <= 0) return
      if (isBackgroundRefresh) {
        setRefreshing(true)
      } else {
        setLoading(true)
      }
      setError(null)

      try {
        const nextState = await fetchDashboardPayload(userId, analyticsFilter)
        setData(nextState)
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load your dashboard data.'))
      } finally {
        setLoading(false)
        setRefreshing(false)
      }
    },
    [userId, analyticsFilter, fetchDashboardPayload],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    fetchDashboardPayload(userId, 'This week')
      .then((nextState) => {
        if (active) setData(nextState)
      })
      .catch((err: unknown) => {
        if (active) {
          setError(extractErrorMessage(err, 'Failed to load your dashboard data.'))
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [userId, fetchDashboardPayload])

  const handleAnalyticsFilterChange = async (nextFilter: string) => {
    if (userId <= 0 || nextFilter === analyticsFilter) return
    setAnalyticsFilter(nextFilter)
    setAnalyticsLoading(true)
    try {
      const res = await analyticsService.getAnalytics(userId, nextFilter)
      setData((prev) => (prev ? { ...prev, analytics: res.analytics } : prev))
    } catch {
      // Keep previous analytics state on transient failure
    } finally {
      setAnalyticsLoading(false)
    }
  }

  const handleToggleBookmark = useCallback(
    async (courseId: string, nextValue: boolean) => {
      if (userId <= 0) return
      setBookmarkPendingIds((prev) => ({ ...prev, [courseId]: true }))
      try {
        const res = await courseService.bookmarkCourse(userId, courseId, nextValue)
        setData((prev) => {
          if (!prev) return prev
          return {
            ...prev,
            popularCourses: prev.popularCourses.map((c) =>
              c.id === courseId ? { ...c, is_bookmarked: res.is_bookmarked } : c,
            ),
            recommendations: prev.recommendations
              ? {
                  ...prev.recommendations,
                  recommendations: prev.recommendations.recommendations.map((c) =>
                    c.id === courseId ? { ...c, is_bookmarked: res.is_bookmarked } : c,
                  ),
                }
              : null,
          }
        })
      } finally {
        setBookmarkPendingIds((prev) => ({ ...prev, [courseId]: false }))
      }
    },
    [userId],
  )

  const handleMarkAllRead = async () => {
    if (userId <= 0) return
    setMarkingRead(true)
    try {
      await notificationsService.markAsRead(userId)
      setData((prev) => {
        if (!prev?.notifications) return prev
        return {
          ...prev,
          notifications: {
            ...prev.notifications,
            unread_count: 0,
            sections: prev.notifications.sections.map((sec) => ({
              ...sec,
              items: sec.items.map((item) => ({ ...item, is_unread: false })),
            })),
          },
        }
      })
    } finally {
      setMarkingRead(false)
    }
  }

  const handleSearchSubmit = (e: FormEvent) => {
    e.preventDefault()
    const trimmed = searchQuery.trim()
    navigate(trimmed ? `${ROUTE_PATHS.EXPLORE}?q=${encodeURIComponent(trimmed)}` : ROUTE_PATHS.EXPLORE)
  }

  const filteredEnrollments = useMemo(() => {
    const list = data?.enrolledCourses ?? []
    if (enrollmentFilter === 'In Progress') return list.filter((c) => !c.is_completed)
    if (enrollmentFilter === 'Completed') return list.filter((c) => c.is_completed)
    return list
  }, [data?.enrolledCourses, enrollmentFilter])

  const continueCourse = useMemo(() => {
    const list = data?.enrolledCourses ?? []
    return list.find((c) => !c.is_completed) ?? list[0] ?? null
  }, [data?.enrolledCourses])

  const recentNotifications = useMemo(() => {
    const sections = data?.notifications?.sections ?? []
    return sections.flatMap((sec) => sec.items).slice(0, 5)
  }, [data?.notifications])

  if (loading) {
    return <DashboardSkeleton />
  }

  if (error || !data) {
    return (
      <ErrorStateCard
        title="Unable to load your LearnAI dashboard"
        message={error || 'Unknown error loading dashboard data.'}
        onRetry={() => void loadDashboard(false)}
      />
    )
  }

  const activeProfile = data.profile || authProfile
  const fullName = activeProfile?.full_name || session?.name || 'Learner'
  const firstName = fullName.split(' ')[0] || fullName
  const avatarUrl = resolveBackendUrl(activeProfile?.profile_photo)
  const unreadCount = data.notifications?.unread_count ?? 0
  const streakDays = data.analytics?.streak_days ?? 0
  const commitmentPct = Math.round((data.planner?.commitment_progress ?? 0) * 100)

  return (
    <div className="space-y-6">
      {/* Top Welcome Header & Controls */}
      <header className="flex flex-col gap-4 rounded-2xl border border-slate-200 bg-white p-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-3.5">
          <Link to={ROUTE_PATHS.PROFILE} className="shrink-0">
            {avatarUrl ? (
              <img
                src={avatarUrl}
                alt={fullName}
                className="h-12 w-12 rounded-full border-2 border-blue-100 object-cover"
              />
            ) : (
              <div className="flex h-12 w-12 items-center justify-center rounded-full bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-sm font-bold text-white">
                {getUserInitials(fullName)}
              </div>
            )}
          </Link>
          <div>
            <span className="text-[11px] font-bold tracking-wider text-slate-400 uppercase">
              TODAY&apos;S OVERVIEW
            </span>
            <h1 className="text-xl font-bold text-[#0F172A] sm:text-2xl">
              Welcome back, {firstName}
            </h1>
            <p className="text-xs text-slate-500">
              {activeProfile?.profile_description} · Goal: {activeProfile?.learning_goals}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <form onSubmit={handleSearchSubmit} className="relative flex-1 sm:w-64 sm:flex-initial">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search courses, skills..."
              className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 pr-3 pl-9 text-xs text-[#0F172A] outline-none transition focus:border-[#2563EB] focus:bg-white"
            />
          </form>

          <Link
            to={ROUTE_PATHS.AI_ASSISTANT}
            title="AI Learning Companion"
            className="inline-flex items-center gap-1.5 rounded-xl border border-violet-200 bg-violet-50 px-3 py-2 text-xs font-bold text-[#7C3AED] transition hover:bg-violet-100"
          >
            <Bot className="h-4 w-4" />
            <span className="hidden sm:inline">Ask AI</span>
          </Link>

          <Link
            to={ROUTE_PATHS.NOTIFICATIONS}
            title="Notifications"
            className="relative inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50"
          >
            <Bell className="h-4 w-4" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[#2563EB] px-1 text-[10px] font-bold text-white">
                {unreadCount}
              </span>
            )}
          </Link>

          <button
            type="button"
            onClick={() => void loadDashboard(true)}
            disabled={refreshing}
            title="Refresh dashboard"
            className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-600 transition hover:bg-slate-50 disabled:opacity-50"
          >
            <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </header>

      {/* Daily Learning Goal & Streak Banner */}
      <Link
        to={ROUTE_PATHS.PLANNER}
        className="block rounded-2xl bg-gradient-to-r from-[#0F172A] to-[#1E293B] p-5 text-white transition hover:shadow-md sm:p-6"
      >
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <span className="text-[11px] font-bold tracking-wider text-slate-400 uppercase">
              {data.planner?.commitment_title || 'WEEKLY LEARNING COMMITMENT'}
            </span>
            <div className="mt-1 flex flex-wrap items-baseline gap-2">
              <span className="text-lg font-bold sm:text-xl">
                {data.planner?.commitment_done || `${data.analytics?.weekly_goal_done_hours ?? 0}h done`}
              </span>
              <span className="text-xs text-slate-300">{data.planner?.commitment_note}</span>
            </div>
          </div>

          <div className="inline-flex items-center gap-1.5 rounded-full bg-amber-400/20 px-3.5 py-1.5 text-xs font-bold text-amber-300">
            <Flame className="h-4 w-4" />
            <span>{streakDays}-day streak</span>
          </div>
        </div>

        <div className="mt-4 h-2 w-full overflow-hidden rounded-full bg-slate-700">
          <div
            style={{ width: `${Math.min(100, Math.max(0, commitmentPct))}%` }}
            className="h-full rounded-full bg-gradient-to-r from-[#3B82F6] to-[#8B5CF6]"
          />
        </div>
      </Link>

      {/* 4 Real KPI Metric Cards */}
      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Link
          to={ROUTE_PATHS.ANALYTICS}
          className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
        >
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Weekly Study Time</span>
            <Clock className="h-4 w-4 text-[#2563EB]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {data.analytics?.study_time_week ?? '0h'}
          </div>
          <div className="mt-1 text-xs font-medium text-emerald-600">
            {data.analytics?.study_time_diff ?? 'No prior comparison'}
          </div>
        </Link>

        <Link
          to={ROUTE_PATHS.LEARNING}
          className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
        >
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Enrolled Courses</span>
            <BookOpen className="h-4 w-4 text-[#7C3AED]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {data.enrolledSummary.total}
          </div>
          <div className="mt-1 text-xs text-slate-500">
            {data.enrolledSummary.inProgress} in progress · {data.enrolledSummary.completed} completed
          </div>
        </Link>

        <Link
          to={ROUTE_PATHS.ANALYTICS}
          className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
        >
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Quiz Accuracy</span>
            <Target className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {data.analytics?.average_quiz_accuracy ?? 0}%
          </div>
          <div className="mt-1 text-xs text-slate-500">
            {data.analytics?.completed_courses_count ?? 0} total courses completed
          </div>
        </Link>

        <Link
          to={ROUTE_PATHS.ACHIEVEMENTS}
          className="rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
        >
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Achievements</span>
            <Award className="h-4 w-4 text-amber-500" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {data.achievements?.badges_earned_count ?? 0} Badges
          </div>
          <div className="mt-1 text-xs text-slate-500">
            {data.achievements?.certificates_unlocked_count ?? 0} certificates unlocked
          </div>
        </Link>
      </section>

      {/* Weekly Activity Chart + Continue Learning */}
      <section className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-2">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <div className="flex items-center gap-2">
                <BarChart3 className="h-4 w-4 text-[#2563EB]" />
                <h2 className="text-base font-bold text-[#0F172A]">Weekly Learning Activity</h2>
              </div>
              <p className="text-xs text-slate-500">Minutes learned per day from your analytics</p>
            </div>

            <div className="flex items-center gap-1.5">
              {ANALYTICS_FILTERS.map((filter) => (
                <button
                  key={filter}
                  type="button"
                  disabled={analyticsLoading}
                  onClick={() => void handleAnalyticsFilterChange(filter)}
                  className={`rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                    analyticsFilter === filter
                      ? 'bg-[#2563EB] text-white'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}
                >
                  {filter}
                </button>
              ))}
            </div>
          </div>

          <div className={`mt-2 ${analyticsLoading ? 'opacity-60' : ''}`}>
            <WeeklyActivityChart
              bars={data.analytics?.chart_bars ?? []}
              weeklyGoalDoneHours={data.analytics?.weekly_goal_done_hours ?? 0}
              weeklyGoalTotalHours={data.analytics?.weekly_goal_total_hours ?? 0}
              weeklyGoalPercent={data.analytics?.weekly_goal_percent ?? 0}
            />
          </div>

          <div className="mt-3 text-right">
            <Link
              to={ROUTE_PATHS.ANALYTICS}
              className="text-xs font-bold text-[#7C3AED] hover:underline"
            >
              View detailed analytics ›
            </Link>
          </div>
        </div>

        <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5">
          <div>
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-[#0F172A]">Continue Learning</h2>
              <Link
                to={ROUTE_PATHS.LEARNING}
                className="text-xs font-bold text-[#2563EB] hover:underline"
              >
                All courses ›
              </Link>
            </div>

            {continueCourse ? (
              <div className="mt-4 space-y-4">
                <div className="rounded-xl border border-blue-100 bg-blue-50/50 p-4">
                  <span className="text-[10px] font-bold tracking-wider text-[#7C3AED] uppercase">
                    {continueCourse.category}
                  </span>
                  <h3 className="mt-1 text-base font-bold text-[#0F172A]">
                    {continueCourse.title}
                  </h3>
                  <p className="mt-1 text-xs text-slate-600">{continueCourse.current_lesson}</p>

                  <div className="mt-4 flex items-center justify-between text-xs">
                    <span className="text-slate-600">
                      {continueCourse.completed_lessons} of {continueCourse.total_lessons} lessons
                    </span>
                    <span className="font-bold text-[#2563EB]">
                      {Math.round(continueCourse.progress_percent * 100)}%
                    </span>
                  </div>
                  <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-blue-100">
                    <div
                      style={{
                        width: `${Math.min(100, Math.round(continueCourse.progress_percent * 100))}%`,
                      }}
                      className="h-full rounded-full bg-[#2563EB]"
                    />
                  </div>
                </div>

                <div className="flex flex-col gap-2">
                  <Link
                    to={
                      continueCourse.current_lesson_id
                        ? `/courses/${continueCourse.course_id}/learn/${continueCourse.current_lesson_id}`
                        : `/courses/${continueCourse.course_id}/learn`
                    }
                    className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700"
                  >
                    <Play className="h-3.5 w-3.5 fill-current" />
                    <span>Continue Interactive Study</span>
                  </Link>
                  <Link
                    to={`/courses/${continueCourse.course_id}`}
                    className="inline-flex items-center justify-center rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-semibold text-slate-700 transition hover:bg-slate-50"
                  >
                    Course Overview
                  </Link>
                </div>
              </div>
            ) : (
              <div className="mt-4">
                <EmptyStateCard
                  title="No active enrollments yet"
                  description="Enroll in a course from the catalog to begin tracking your lessons."
                  action={
                    <Link
                      to={ROUTE_PATHS.EXPLORE}
                      className="inline-flex rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
                    >
                      Explore Catalog
                    </Link>
                  }
                />
              </div>
            )}
          </div>

          {data.recommendations?.recommended_next_topic && (
            <Link
              to={`/courses/${data.recommendations.recommended_next_topic.course_id}/learn/${data.recommendations.recommended_next_topic.topic_id}`}
              className="mt-4 block rounded-xl border border-violet-200 bg-violet-50/70 p-3 text-xs transition hover:border-violet-300"
            >
              <div className="font-bold text-[#7C3AED]">
                AI Recommended Topic · {data.recommendations.recommended_next_topic.recommended_difficulty}
              </div>
              <div className="mt-0.5 font-semibold text-[#0F172A]">
                {data.recommendations.recommended_next_topic.recommended_action}
              </div>
              <div className="mt-0.5 text-[11px] text-slate-600">
                {data.recommendations.recommended_next_topic.reason}
              </div>
            </Link>
          )}
        </div>
      </section>

      {/* AI-Recommended Courses */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Sparkles className="h-5 w-5 text-[#7C3AED]" />
            <div>
              <h2 className="text-lg font-bold text-[#0F172A]">Recommended for You</h2>
              {data.recommendations?.user_interests && (
                <p className="text-xs text-slate-500">
                  Tailored for {data.recommendations.user_interests} ({data.recommendations.user_skill_level})
                </p>
              )}
            </div>
          </div>
          <Link
            to={ROUTE_PATHS.RECOMMENDATIONS}
            className="text-xs font-bold text-[#2563EB] hover:underline"
          >
            Explore all ›
          </Link>
        </div>

        {data.recommendations?.recommendations.length ? (
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {data.recommendations.recommendations.slice(0, 3).map((course) => (
              <CourseCard
                key={course.id}
                course={course}
                showBookmark
                bookmarkPending={Boolean(bookmarkPendingIds[course.id])}
                onToggleBookmark={(id, nextVal) => void handleToggleBookmark(id, nextVal)}
              />
            ))}
          </div>
        ) : (
          <EmptyStateCard
            title="No recommendations available"
            description="Update your interests in your profile to receive personalized course matches."
          />
        )}
      </section>

      {/* Enrolled Courses Progress Table */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-base font-bold text-[#0F172A]">My Enrolled Courses</h2>
            <p className="text-xs text-slate-500">
              Live enrollment records and lesson completion progress
            </p>
          </div>
          <div className="flex items-center gap-1.5">
            {ENROLLMENT_FILTERS.map((filter) => (
              <button
                key={filter}
                type="button"
                onClick={() => setEnrollmentFilter(filter)}
                className={`rounded-lg px-3 py-1 text-xs font-semibold transition ${
                  enrollmentFilter === filter
                    ? 'bg-[#0F172A] text-white'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                }`}
              >
                {filter}
              </button>
            ))}
          </div>
        </div>

        {filteredEnrollments.length ? (
          <div className="mt-4 overflow-x-auto">
            <table className="w-full min-w-[640px] text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-[11px] font-bold tracking-wider text-slate-400 uppercase">
                  <th className="py-2.5 pr-4">Course</th>
                  <th className="py-2.5 pr-4">Current Lesson</th>
                  <th className="py-2.5 pr-4">Progress</th>
                  <th className="py-2.5 pr-4">Status</th>
                  <th className="py-2.5 pr-4">Last Accessed</th>
                  <th className="py-2.5 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredEnrollments.map((item) => {
                  const pct = Math.round(item.progress_percent * 100)
                  return (
                    <tr key={item.course_id} className="hover:bg-slate-50/70">
                      <td className="py-3 pr-4">
                        <div className="font-bold text-[#0F172A]">{item.title}</div>
                        <div className="text-[11px] text-slate-500">{item.category}</div>
                      </td>
                      <td className="py-3 pr-4 text-slate-600">{item.current_lesson}</td>
                      <td className="py-3 pr-4">
                        <div className="flex items-center gap-2">
                          <div className="h-1.5 w-20 overflow-hidden rounded-full bg-slate-200">
                            <div
                              style={{ width: `${Math.min(100, pct)}%` }}
                              className={`h-full rounded-full ${
                                item.is_completed ? 'bg-emerald-500' : 'bg-[#2563EB]'
                              }`}
                            />
                          </div>
                          <span className="font-semibold text-[#0F172A]">
                            {item.completed_lessons}/{item.total_lessons} ({pct}%)
                          </span>
                        </div>
                      </td>
                      <td className="py-3 pr-4">
                        <StatusBadge variant={item.is_completed ? 'success' : 'primary'}>
                          {item.status}
                        </StatusBadge>
                      </td>
                      <td className="py-3 pr-4 text-slate-500">{item.last_accessed}</td>
                      <td className="py-3 text-right">
                        <Link
                          to={
                            item.current_lesson_id
                              ? `/courses/${item.course_id}/learn/${item.current_lesson_id}`
                              : `/courses/${item.course_id}`
                          }
                          className="font-bold text-[#2563EB] hover:underline"
                        >
                          {item.is_completed ? 'Review' : 'Resume'}
                        </Link>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="mt-4">
            <EmptyStateCard
              title={`No ${enrollmentFilter.toLowerCase()} courses`}
              description="Enroll in courses from Explore or switch filters to see your records."
            />
          </div>
        )}
      </section>

      {/* Upcoming Study Sessions & Recent Notifications */}
      <section className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Calendar className="h-4 w-4 text-[#2563EB]" />
              <h2 className="text-base font-bold text-[#0F172A]">Upcoming Study Sessions</h2>
            </div>
            <Link
              to={ROUTE_PATHS.PLANNER}
              className="text-xs font-bold text-[#2563EB] hover:underline"
            >
              Open Planner ›
            </Link>
          </div>
          <p className="mt-0.5 text-xs text-slate-500">
            {data.planner?.date_header} · {data.planner?.month_title}
          </p>

          {data.planner?.sessions.length ? (
            <div className="mt-4 space-y-2.5">
              {data.planner.sessions.map((sess) => (
                <div
                  key={sess.id}
                  className="flex items-center justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-3.5"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-[#2563EB]">{sess.time}</span>
                      <span className="rounded bg-blue-100 px-1.5 py-0.5 text-[10px] font-bold text-[#2563EB]">
                        {sess.tag}
                      </span>
                    </div>
                    <div className="mt-1 text-sm font-bold text-[#0F172A]">{sess.title}</div>
                    <div className="text-xs text-slate-500">{sess.details}</div>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="mt-4">
              <EmptyStateCard
                title="No scheduled study sessions"
                description="Plan focused sessions in Study Planner to stay on track."
              />
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Bell className="h-4 w-4 text-[#7C3AED]" />
              <h2 className="text-base font-bold text-[#0F172A]">Recent Activity &amp; Updates</h2>
            </div>
            <div className="flex items-center gap-3">
              {unreadCount > 0 && (
                <button
                  type="button"
                  disabled={markingRead}
                  onClick={() => void handleMarkAllRead()}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-slate-600 hover:text-[#2563EB]"
                >
                  <CheckCheck className="h-3.5 w-3.5" />
                  <span>Mark read</span>
                </button>
              )}
              <Link
                to={ROUTE_PATHS.NOTIFICATIONS}
                className="text-xs font-bold text-[#2563EB] hover:underline"
              >
                View all ›
              </Link>
            </div>
          </div>

          {recentNotifications.length ? (
            <div className="mt-4 space-y-2.5">
              {recentNotifications.map((notif) => (
                <div
                  key={notif.id}
                  className="flex items-start justify-between gap-3 rounded-xl border border-slate-100 bg-slate-50/70 p-3"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      {notif.is_unread && (
                        <span className="h-2 w-2 shrink-0 rounded-full bg-[#2563EB]" />
                      )}
                      <span className="text-xs font-bold text-[#0F172A]">{notif.title}</span>
                    </div>
                    <p className="mt-0.5 text-xs text-slate-600">{notif.description}</p>
                  </div>
                  <span className="shrink-0 text-[11px] text-slate-400">{notif.time_ago}</span>
                </div>
              ))}
            </div>
          ) : (
            <div className="mt-4">
              <EmptyStateCard
                title="No recent notifications"
                description="Study reminders, streak milestones, and course updates will appear here."
              />
            </div>
          )}
        </div>
      </section>

      {/* Popular Courses */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-[#0F172A]">Popular Courses in Catalog</h2>
          <Link to={ROUTE_PATHS.EXPLORE} className="text-xs font-bold text-[#2563EB] hover:underline">
            Browse full catalog ›
          </Link>
        </div>

        {data.popularCourses.length ? (
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {data.popularCourses.slice(0, 3).map((course) => (
              <CourseCard
                key={course.id}
                course={course}
                showBookmark
                bookmarkPending={Boolean(bookmarkPendingIds[course.id])}
                onToggleBookmark={(id, nextVal) => void handleToggleBookmark(id, nextVal)}
              />
            ))}
          </div>
        ) : (
          <EmptyStateCard
            title="No courses available"
            description="Courses added to the catalog will appear here."
          />
        )}
      </section>
    </div>
  )
}
