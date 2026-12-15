import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  ArrowRight,
  Bookmark,
  BookOpen,
  CheckCircle2,
  Clock,
  GraduationCap,
  Layers,
  Loader2,
  Sparkles,
  Star,
} from 'lucide-react'
import { DashboardSkeleton, ErrorStateCard, StatusBadge } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { courseService, enrollmentService, lessonService } from '@/services'
import type { CourseItem, CourseModule } from '@/types'
import { extractErrorMessage, getUserInitials, resolveCourseThumbnailUrl } from '@/utils'

export function CourseDetailsPage() {
  const { courseId = 'c1' } = useParams()
  const { session, isGuest } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const userId = session && !session.isGuest ? session.userId : 0

  const [course, setCourse] = useState<CourseItem | null>(null)
  const [modules, setModules] = useState<CourseModule[]>([])
  const [isEnrolled, setIsEnrolled] = useState(false)
  const [isBookmarked, setIsBookmarked] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [enrolling, setEnrolling] = useState(false)
  const [bookmarking, setBookmarking] = useState(false)
  const [imgFailed, setImgFailed] = useState(false)

  const loadDetails = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const [detailsRes, lessonsRes] = await Promise.all([
        courseService.getCourseDetails(courseId, userId),
        lessonService.getCourseLessons(courseId, userId),
      ])
      setCourse(detailsRes.course)
      setIsEnrolled(detailsRes.is_enrolled)
      setIsBookmarked(detailsRes.is_bookmarked)
      setModules(lessonsRes.modules)
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not load course details.'))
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
        setIsEnrolled(detailsRes.is_enrolled)
        setIsBookmarked(detailsRes.is_bookmarked)
        setModules(lessonsRes.modules)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Could not load course details.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [courseId, userId])

  const handleToggleBookmark = async () => {
    if (isGuest || userId <= 0) {
      navigate(ROUTE_PATHS.SIGN_IN, { state: { guestRestricted: true } })
      return
    }
    setBookmarking(true)
    try {
      const res = await courseService.bookmarkCourse(userId, courseId, !isBookmarked)
      setIsBookmarked(res.is_bookmarked)
      showToast(res.is_bookmarked ? 'Course bookmarked.' : 'Bookmark removed.')
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update bookmark.'), 'error')
    } finally {
      setBookmarking(false)
    }
  }

  const handleEnrollOrContinue = async () => {
    if (isGuest || userId <= 0) {
      navigate(ROUTE_PATHS.SIGN_IN, { state: { guestRestricted: true } })
      return
    }
    if (isEnrolled) {
      navigate(`/courses/${courseId}/learn`)
      return
    }
    setEnrolling(true)
    try {
      await enrollmentService.enrollCourse(userId, courseId)
      setIsEnrolled(true)
      showToast('Enrolled! Starting course lessons.')
      navigate(`/courses/${courseId}/learn`)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to enroll in course.'))
    } finally {
      setEnrolling(false)
    }
  }

  if (loading) return <DashboardSkeleton />
  if (error || !course) {
    return (
      <ErrorStateCard
        title="Course unavailable"
        message={error || 'Course not found.'}
        onRetry={() => void loadDetails()}
      />
    )
  }

  const takeaways =
    course.takeaways_list && course.takeaways_list.length > 0
      ? course.takeaways_list
      : (course.takeaways ?? '')
          .split(/\n|·/)
          .map((t) => t.trim())
          .filter(Boolean)

  const thumbUrl = resolveCourseThumbnailUrl(course.id, course.thumbnail_url)
  const skills =
    typeof course.skills === 'string'
      ? course.skills
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean)
      : course.skills ?? []

  return (
    <div className="space-y-6">
      {/* Top Bar */}
      <div className="flex items-center justify-between">
        <button
          type="button"
          onClick={() => navigate(-1)}
          className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-bold text-[#0F172A] transition hover:bg-slate-50"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back</span>
        </button>

        <button
          type="button"
          disabled={bookmarking}
          onClick={() => void handleToggleBookmark()}
          className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-xs font-bold transition ${
            isBookmarked
              ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
              : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
          }`}
        >
          <Bookmark className={`h-4 w-4 ${isBookmarked ? 'fill-current' : ''}`} />
          <span>{isBookmarked ? 'Bookmarked' : 'Bookmark'}</span>
        </button>
      </div>

      {/* Hero Course Overview */}
      <section className="grid gap-6 rounded-3xl border border-slate-200 bg-white p-6 lg:grid-cols-3">
        <div className="space-y-4 lg:col-span-2">
          <div className="flex flex-wrap items-center gap-2">
            <StatusBadge variant="primary">{course.category}</StatusBadge>
            <StatusBadge variant="neutral">{course.level}</StatusBadge>
            {isEnrolled && <StatusBadge variant="success">Enrolled</StatusBadge>}
          </div>

          <h1 className="text-2xl font-extrabold text-[#0F172A] sm:text-3xl">{course.title}</h1>
          {course.subtitle && <p className="text-sm font-medium text-slate-600">{course.subtitle}</p>}
          <p className="text-sm leading-relaxed text-slate-600">{course.description}</p>

          <div className="flex flex-wrap items-center gap-5 pt-2 text-xs font-semibold text-slate-600">
            <span className="inline-flex items-center gap-1 text-[#0F172A]">
              <Star className="h-4 w-4 fill-amber-400 text-amber-400" />
              <span>
                {Number(course.rating).toFixed(1)} ({course.reviews_count || '1k+'} reviews)
              </span>
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Clock className="h-4 w-4 text-[#2563EB]" />
              <span>{course.duration}</span>
            </span>
            <span className="inline-flex items-center gap-1.5">
              <BookOpen className="h-4 w-4 text-[#7C3AED]" />
              <span>{course.total_lessons ?? 0} interactive topics</span>
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Layers className="h-4 w-4 text-emerald-600" />
              <span>{modules.length || course.modules_count || 1} modules</span>
            </span>
          </div>

          {course.match_reason && (
            <div className="flex items-center gap-2.5 rounded-xl border border-violet-200 bg-violet-50 px-4 py-3 text-xs font-semibold text-violet-900">
              <Sparkles className="h-4 w-4 shrink-0 text-[#7C3AED]" />
              <span>{course.match_reason}</span>
            </div>
          )}
        </div>

        <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-slate-50 p-4">
          <div className="h-40 overflow-hidden rounded-xl bg-gradient-to-br from-blue-100 to-violet-100">
            {thumbUrl && !imgFailed ? (
              <img
                src={thumbUrl}
                alt={course.title}
                onError={() => setImgFailed(true)}
                className="h-full w-full object-cover"
              />
            ) : (
              <div className="flex h-full items-center justify-center text-[#2563EB]">
                <GraduationCap className="h-10 w-10" />
              </div>
            )}
          </div>

          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-blue-100 text-xs font-bold text-[#2563EB]">
              {getUserInitials(course.instructor_name)}
            </div>
            <div>
              <div className="text-sm font-bold text-[#0F172A]">
                {course.instructor_name || 'LearnAI Instructor'}
              </div>
              <div className="text-xs text-slate-500">
                {course.instructor_role || 'Course Instructor'}
              </div>
            </div>
          </div>

          <div className="space-y-2">
            <button
              type="button"
              disabled={enrolling}
              onClick={() => void handleEnrollOrContinue()}
              className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
            >
              {enrolling && <Loader2 className="h-4 w-4 animate-spin" />}
              <span>
                {isGuest
                  ? 'Sign In to Enroll'
                  : isEnrolled
                    ? 'Continue Learning'
                    : enrolling
                      ? 'Enrolling...'
                      : 'Enroll for free'}
              </span>
              {!enrolling && <ArrowRight className="h-4 w-4" />}
            </button>

            <Link
              to={`/courses/${course.id}/curriculum`}
              className="inline-flex w-full items-center justify-center rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-bold text-[#0F172A] transition hover:bg-slate-100"
            >
              View Curriculum · {modules.length || course.modules_count || 1} modules
            </Link>
          </div>
          <p className="text-center text-[11px] text-slate-400">
            Lifetime access · Certificate of completion
          </p>
        </div>
      </section>

      {/* Takeaways & Skills */}
      <div className="grid gap-6 lg:grid-cols-2">
        <section className="rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-base font-bold text-[#0F172A]">What you&apos;ll walk away with</h2>
          <ul className="mt-4 space-y-3">
            {takeaways.length > 0 ? (
              takeaways.map((item) => (
                <li key={item} className="flex items-start gap-2.5 text-sm text-slate-700">
                  <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#2563EB]" />
                  <span>{item}</span>
                </li>
              ))
            ) : (
              <li className="text-xs text-slate-500">Structured lessons and hands-on concepts.</li>
            )}
          </ul>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-base font-bold text-[#0F172A]">Skills &amp; Curriculum Preview</h2>
          {skills.length > 0 && (
            <div className="mt-3 flex flex-wrap gap-2">
              {skills.map((skill) => (
                <span
                  key={skill}
                  className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1 text-xs font-semibold text-slate-700"
                >
                  {skill}
                </span>
              ))}
            </div>
          )}

          <div className="mt-4 space-y-2">
            {modules.slice(0, 3).map((mod) => (
              <div
                key={mod.id}
                className="flex items-center justify-between rounded-xl border border-slate-100 bg-slate-50 px-3.5 py-2.5 text-xs"
              >
                <span className="font-bold text-[#0F172A]">
                  {String(mod.module_number).padStart(2, '0')}. {mod.title}
                </span>
                <span className="text-slate-500">{mod.lessons.length} topics</span>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  )
}
