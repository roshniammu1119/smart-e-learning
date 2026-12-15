import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, BrainCircuit, Sparkles } from 'lucide-react'
import { DashboardSkeleton, ErrorStateCard } from '@/components'
import { useAuth } from '@/hooks'
import { aiService, analyticsService, enrollmentService } from '@/services'
import type { AnalyticsData, CourseItem, EnrolledCourse } from '@/types'
import { extractErrorMessage } from '@/utils'

export function SkillsPage() {
  const { session } = useAuth()
  const userId = session?.userId ?? 0

  const [analytics, setAnalytics] = useState<AnalyticsData | null>(null)
  const [enrolled, setEnrolled] = useState<EnrolledCourse[]>([])
  const [catalog, setCatalog] = useState<CourseItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadSkillsData = useCallback(async () => {
    if (userId <= 0) return
    setLoading(true)
    setError(null)
    try {
      const [anaRes, enrRes, recRes] = await Promise.all([
        analyticsService.getAnalytics(userId, 'All time'),
        enrollmentService.getEnrolledCourses(userId, 'All'),
        aiService.getRecommendations({ userId }),
      ])
      setAnalytics(anaRes.analytics)
      setEnrolled(enrRes.courses)
      setCatalog(recRes.recommendations)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load skill toolkit.'))
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    Promise.all([
      analyticsService.getAnalytics(userId, 'All time'),
      enrollmentService.getEnrolledCourses(userId, 'All'),
      aiService.getRecommendations({ userId }),
    ])
      .then(([anaRes, enrRes, recRes]) => {
        if (!active) return
        setAnalytics(anaRes.analytics)
        setEnrolled(enrRes.courses)
        setCatalog(recRes.recommendations)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load skill toolkit.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [userId])

  const derivedSkills = useMemo(() => {
    const enrolledMap = new Map(enrolled.map((e) => [e.course_id, e]))
    const skillScores = new Map<string, { total: number; count: number }>()

    catalog.forEach((course) => {
      const enr = enrolledMap.get(course.id)
      if (!enr) return
      const pct = Math.round(
        Math.max(25, enr.progress_percent * 70 + (analytics?.average_quiz_accuracy ?? 70) * 0.3),
      )
      const list =
        course.skills_list && course.skills_list.length > 0
          ? course.skills_list
          : typeof course.skills === 'string'
            ? course.skills.split(',').map((s) => s.trim())
            : []

      list.slice(0, 3).forEach((skill) => {
        if (!skill) return
        const prev = skillScores.get(skill) ?? { total: 0, count: 0 }
        skillScores.set(skill, { total: prev.total + Math.min(100, pct), count: prev.count + 1 })
      })
    })

    return Array.from(skillScores.entries())
      .map(([name, val]) => {
        const score = Math.round(val.total / val.count)
        const status = score >= 80 ? 'Strong' : score >= 60 ? 'Growing' : 'Developing'
        return { name, score, status }
      })
      .slice(0, 6)
  }, [enrolled, catalog, analytics?.average_quiz_accuracy])

  if (loading) return <DashboardSkeleton />
  if (error) {
    return (
      <ErrorStateCard
        title="Unable to load skills"
        message={error}
        onRetry={() => void loadSkillsData()}
      />
    )
  }

  return (
    <div className="space-y-6">
      <header className="rounded-2xl border border-slate-200 bg-white p-6">
        <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#7C3AED] uppercase">
          <BrainCircuit className="h-3.5 w-3.5" />
          <span>Skill Toolkit</span>
        </span>
        <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">From Knowing to Doing</h1>
        <p className="mt-1 text-xs text-slate-500">
          Skill proficiency derived from your enrolled courses and {analytics?.average_quiz_accuracy ?? 0}% average quiz accuracy.
        </p>
      </header>

      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <h2 className="text-base font-bold text-[#0F172A]">Active Skill Breakdown</h2>
        <div className="mt-4 space-y-4">
          {derivedSkills.length > 0 ? (
            derivedSkills.map((sk) => (
              <div key={sk.name} className="space-y-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-bold text-[#0F172A]">{sk.name}</span>
                  <span className="font-semibold text-[#2563EB]">
                    {sk.score}% · {sk.status}
                  </span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
                  <div
                    style={{ width: `${sk.score}%` }}
                    className="h-full rounded-full bg-gradient-to-r from-[#2563EB] to-[#7C3AED]"
                  />
                </div>
              </div>
            ))
          ) : (
            <p className="text-xs text-slate-500">
              Enroll in courses and complete lessons to measure your skill mastery.
            </p>
          )}
        </div>
      </section>

      <section className="space-y-3">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-[#2563EB]" />
          <h2 className="text-base font-bold text-[#0F172A]">Practice Quizzes for Your Courses</h2>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          {enrolled.slice(0, 4).map((course) => (
            <Link
              key={course.course_id}
              to={`/courses/${course.course_id}/quiz`}
              className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 transition hover:border-blue-300"
            >
              <div>
                <div className="text-[10px] font-bold tracking-wider text-[#7C3AED] uppercase">
                  {course.category}
                </div>
                <div className="mt-1 text-sm font-bold text-[#0F172A]">{course.title}</div>
                <div className="text-xs text-slate-500">Practice knowledge check</div>
              </div>
              <ArrowRight className="h-4 w-4 text-[#2563EB]" />
            </Link>
          ))}
        </div>
      </section>
    </div>
  )
}
