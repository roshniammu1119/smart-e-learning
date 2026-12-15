import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, CheckCircle2, MapPin, PlayCircle, Sparkles } from 'lucide-react'
import { DashboardSkeleton, ErrorStateCard, StatusBadge } from '@/components'
import { useAuth } from '@/hooks'
import { aiService, enrollmentService, profileService } from '@/services'
import type { CourseItem, EnrolledCourse, UserProfile } from '@/types'
import { extractErrorMessage } from '@/utils'

export function LearningPathPage() {
  const { session } = useAuth()
  const userId = session?.userId ?? 0

  const [profile, setProfile] = useState<UserProfile | null>(null)
  const [enrolled, setEnrolled] = useState<EnrolledCourse[]>([])
  const [recommended, setRecommended] = useState<CourseItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadRoadmap = useCallback(async () => {
    if (userId <= 0) return
    setLoading(true)
    setError(null)
    try {
      const [profRes, enrRes, recRes] = await Promise.all([
        profileService.getProfile(userId),
        enrollmentService.getEnrolledCourses(userId, 'All'),
        aiService.getRecommendations({ userId }),
      ])
      setProfile(profRes)
      setEnrolled(enrRes.courses)
      setRecommended(recRes.recommendations)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load learning roadmap.'))
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    Promise.all([
      profileService.getProfile(userId),
      enrollmentService.getEnrolledCourses(userId, 'All'),
      aiService.getRecommendations({ userId }),
    ])
      .then(([profRes, enrRes, recRes]) => {
        if (!active) return
        setProfile(profRes)
        setEnrolled(enrRes.courses)
        setRecommended(recRes.recommendations)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load learning roadmap.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [userId])

  if (loading) return <DashboardSkeleton />
  if (error) {
    return (
      <ErrorStateCard
        title="Unable to load learning path"
        message={error}
        onRetry={() => void loadRoadmap()}
      />
    )
  }

  const enrolledIds = new Set(enrolled.map((e) => e.course_id))
  const upcomingRecommendations = recommended.filter((r) => !enrolledIds.has(r.id)).slice(0, 3)

  return (
    <div className="space-y-6">
      <header className="rounded-2xl bg-gradient-to-r from-[#0F172A] to-[#1E293B] p-6 text-white">
        <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-violet-300 uppercase">
          <MapPin className="h-3.5 w-3.5" />
          <span>Personalized Roadmap</span>
        </span>
        <h1 className="mt-1 text-2xl font-bold">
          {profile?.learning_goals || 'Your Learning Path'}
        </h1>
        <p className="mt-1 text-xs text-slate-300">
          {profile?.weekly_commitment} · Interests: {profile?.interests}
        </p>
      </header>

      <section className="space-y-3">
        <h2 className="text-base font-bold text-[#0F172A]">Active &amp; Completed Milestones</h2>
        {enrolled.map((course, idx) => (
          <div
            key={course.course_id}
            className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5"
          >
            <div className="flex items-start gap-3.5">
              <div
                className={`mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
                  course.is_completed
                    ? 'bg-emerald-100 text-emerald-700'
                    : 'bg-blue-50 text-[#2563EB]'
                }`}
              >
                {course.is_completed ? (
                  <CheckCircle2 className="h-5 w-5" />
                ) : (
                  <PlayCircle className="h-5 w-5" />
                )}
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-[11px] font-bold text-slate-400">STEP {idx + 1}</span>
                  <StatusBadge variant={course.is_completed ? 'success' : 'primary'}>
                    {course.status}
                  </StatusBadge>
                </div>
                <h3 className="mt-1 text-base font-bold text-[#0F172A]">{course.title}</h3>
                <p className="text-xs text-slate-500">
                  {course.completed_lessons}/{course.total_lessons} lessons · {course.current_lesson}
                </p>
              </div>
            </div>

            <Link
              to={`/courses/${course.course_id}/learn`}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white hover:bg-blue-700"
            >
              <span>{course.is_completed ? 'Review' : 'Continue'}</span>
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        ))}
      </section>

      {upcomingRecommendations.length > 0 && (
        <section className="space-y-3">
          <div className="flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-[#7C3AED]" />
            <h2 className="text-base font-bold text-[#0F172A]">Recommended Next Steps</h2>
          </div>
          {upcomingRecommendations.map((course) => (
            <div
              key={course.id}
              className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-violet-200 bg-violet-50/40 p-5"
            >
              <div>
                <StatusBadge variant="purple">{course.match_percentage || 'AI Match'}</StatusBadge>
                <h3 className="mt-1.5 text-base font-bold text-[#0F172A]">{course.title}</h3>
                <p className="text-xs text-slate-600">{course.match_reason}</p>
              </div>
              <Link
                to={`/courses/${course.id}`}
                className="inline-flex items-center gap-1.5 rounded-xl border border-violet-300 bg-white px-4 py-2 text-xs font-bold text-[#7C3AED] hover:bg-violet-50"
              >
                <span>Preview Step</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            </div>
          ))}
        </section>
      )}
    </div>
  )
}
