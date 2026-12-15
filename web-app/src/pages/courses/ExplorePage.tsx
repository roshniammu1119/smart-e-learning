import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { Check, Compass, Search, Sparkles, X } from 'lucide-react'
import {
  CourseCard,
  CourseGridSkeleton,
  EmptyStateCard,
  ErrorStateCard,
} from '@/components'
import { useAuth, useDebounce, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { aiService, courseService, enrollmentService } from '@/services'
import type { CourseItem } from '@/types'
import { extractErrorMessage } from '@/utils'

const CATEGORIES = [
  'All',
  'Natural Language Processing',
  'Programming',
  'Web Development',
  'Artificial Intelligence',
  'Data Science',
  'Database',
  'App Development',
  'UI/UX Design',
  'Cloud & DevOps',
  'Cybersecurity',
  'Computer Science',
] as const

const LEVELS = ['All Levels', 'Beginner', 'Intermediate', 'Advanced'] as const

export function ExplorePage() {
  const { session, isGuest } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const userId = session && !session.isGuest ? session.userId : 0

  const [searchQuery, setSearchQuery] = useState(searchParams.get('q') ?? '')
  const [selectedCategory, setSelectedCategory] = useState('All')
  const [selectedLevel, setSelectedLevel] = useState<(typeof LEVELS)[number]>('All Levels')
  const debouncedQuery = useDebounce(searchQuery, 300)

  const [courses, setCourses] = useState<CourseItem[]>([])
  const [personalized, setPersonalized] = useState<CourseItem[]>([])
  const [loading, setLoading] = useState(true)
  const [filtering, setFiltering] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [bookmarkPending, setBookmarkPending] = useState<Record<string, boolean>>({})
  const [enrollPending, setEnrollPending] = useState<Record<string, boolean>>({})

  const fetchCatalog = useCallback(
    async (category: string, search: string, uid: number, initial = false) => {
      if (initial) {
        setLoading(true)
      } else {
        setFiltering(true)
      }
      setError(null)
      try {
        const [coursesRes, recsRes] = await Promise.all([
          courseService.getCourses({ category, search, userId: uid, allowAi: search.trim().length >= 3 }),
          initial && uid > 0
            ? aiService.getRecommendations({ userId: uid })
            : Promise.resolve(null),
        ])
        setCourses(coursesRes.courses)
        if (recsRes) {
          const bookmarkMap = new Map(
            coursesRes.courses.map((c) => [c.id, Boolean(c.is_bookmarked)]),
          )
          setPersonalized(
            recsRes.recommendations.slice(0, 3).map((c) => ({
              ...c,
              is_bookmarked: bookmarkMap.get(c.id) ?? false,
            })),
          )
        }
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load courses catalog.'))
      } finally {
        setLoading(false)
        setFiltering(false)
      }
    },
    [],
  )

  // Initial load + category/debounced search sync
  useEffect(() => {
    let active = true
    const search = debouncedQuery.trim()
    const isInitial = courses.length === 0 && loading

    Promise.all([
      courseService.getCourses({ category: selectedCategory, search, userId, allowAi: search.length >= 3 }),
      isInitial && userId > 0
        ? aiService.getRecommendations({ userId })
        : Promise.resolve(null),
    ])
      .then(([coursesRes, recsRes]) => {
        if (!active) return
        setCourses(coursesRes.courses)
        if (recsRes) {
          const bookmarkMap = new Map(
            coursesRes.courses.map((c) => [c.id, Boolean(c.is_bookmarked)]),
          )
          setPersonalized(
            recsRes.recommendations.slice(0, 3).map((c) => ({
              ...c,
              is_bookmarked: bookmarkMap.get(c.id) ?? false,
            })),
          )
        }
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load courses catalog.'))
      })
      .finally(() => {
        if (!active) return
        setLoading(false)
        setFiltering(false)
      })

    return () => {
      active = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedCategory, debouncedQuery, userId])

  const handleSearchChange = (val: string) => {
    setSearchQuery(val)
    if (val.trim()) {
      setSearchParams({ q: val.trim() }, { replace: true })
    } else {
      setSearchParams({}, { replace: true })
    }
  }

  const handleClearFilters = () => {
    setSearchQuery('')
    setSelectedCategory('All')
    setSelectedLevel('All Levels')
    setSearchParams({}, { replace: true })
  }

  const handleToggleBookmark = async (courseId: string, nextValue: boolean) => {
    if (isGuest || userId <= 0) {
      navigate(ROUTE_PATHS.SIGN_IN, { state: { guestRestricted: true } })
      return
    }
    setBookmarkPending((prev) => ({ ...prev, [courseId]: true }))
    try {
      const res = await courseService.bookmarkCourse(userId, courseId, nextValue)
      setCourses((prev) =>
        prev.map((c) => (c.id === courseId ? { ...c, is_bookmarked: res.is_bookmarked } : c)),
      )
      setPersonalized((prev) =>
        prev.map((c) => (c.id === courseId ? { ...c, is_bookmarked: res.is_bookmarked } : c)),
      )
      showToast(res.message || (res.is_bookmarked ? 'Course bookmarked.' : 'Bookmark removed.'))
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update bookmark.'), 'error')
    } finally {
      setBookmarkPending((prev) => ({ ...prev, [courseId]: false }))
    }
  }

  const handleEnroll = async (courseId: string) => {
    if (isGuest || userId <= 0) {
      navigate(ROUTE_PATHS.SIGN_IN, { state: { guestRestricted: true } })
      return
    }
    setEnrollPending((prev) => ({ ...prev, [courseId]: true }))
    try {
      const res = await enrollmentService.enrollCourse(userId, courseId)
      setCourses((prev) =>
        prev.map((c) => (c.id === courseId ? { ...c, is_enrolled: true } : c)),
      )
      showToast(res.message || 'Enrolled successfully!')
      navigate(`/courses/${courseId}`)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not enroll in course.'), 'error')
    } finally {
      setEnrollPending((prev) => ({ ...prev, [courseId]: false }))
    }
  }

  const visibleCourses = useMemo(() => {
    if (selectedLevel === 'All Levels') return courses
    return courses.filter((c) => c.level.toLowerCase().includes(selectedLevel.toLowerCase()))
  }, [courses, selectedLevel])

  if (loading) {
    return <CourseGridSkeleton />
  }

  if (error) {
    return (
      <ErrorStateCard
        title="Could not load Explore catalog"
        message={error}
        onRetry={() => void fetchCatalog(selectedCategory, debouncedQuery.trim(), userId, true)}
      />
    )
  }

  return (
    <div className="space-y-6">
      <header className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
              <Compass className="h-3.5 w-3.5" />
              <span>Explore Catalog</span>
            </span>
            <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">Find your next skill</h1>
            <p className="mt-0.5 text-xs text-slate-500">
              Search courses by title, topic, description, or skill tag.
            </p>
          </div>
        </div>

        {/* Search & Level Filter */}
        <div className="mt-5 flex flex-col gap-3 sm:flex-row">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => handleSearchChange(e.target.value)}
              placeholder="Search AI courses, UI/UX, Python, SQL, React..."
              className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pr-9 pl-10 text-sm text-[#0F172A] outline-none transition focus:border-[#2563EB] focus:bg-white"
            />
            {searchQuery && (
              <button
                type="button"
                aria-label="Clear search"
                onClick={() => handleSearchChange('')}
                className="absolute top-1/2 right-3 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>

          <select
            aria-label="Filter by difficulty level"
            value={selectedLevel}
            onChange={(e) => setSelectedLevel(e.target.value as (typeof LEVELS)[number])}
            className="rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs font-semibold text-[#0F172A] outline-none focus:border-[#2563EB]"
          >
            {LEVELS.map((lvl) => (
              <option key={lvl} value={lvl}>
                {lvl}
              </option>
            ))}
          </select>
        </div>

        {/* Category Filter Chips */}
        <div className="mt-4 flex flex-wrap gap-2">
          {CATEGORIES.map((cat) => {
            const active = selectedCategory === cat
            return (
              <button
                key={cat}
                type="button"
                onClick={() => setSelectedCategory(cat)}
                className={`rounded-full border px-3.5 py-1.5 text-xs font-semibold transition ${
                  active
                    ? 'border-[#2563EB] bg-[#2563EB] text-white'
                    : 'border-slate-200 bg-slate-50 text-slate-700 hover:bg-slate-100'
                }`}
              >
                {cat}
              </button>
            )
          })}
        </div>
      </header>

      {/* Personalized AI Strip (Learners only when unfiltered) */}
      {!isGuest &&
        selectedCategory === 'All' &&
        !debouncedQuery.trim() &&
        selectedLevel === 'All Levels' &&
        personalized.length > 0 && (
          <section className="space-y-3">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[#7C3AED]" />
              <h2 className="text-base font-bold text-[#0F172A]">Tailored for Your Path</h2>
            </div>
            <div className="grid gap-4 md:grid-cols-3">
              {personalized.map((course) => (
                <CourseCard
                  key={`rec-${course.id}`}
                  course={course}
                  showBookmark
                  bookmarkPending={Boolean(bookmarkPending[course.id])}
                  onToggleBookmark={(id, val) => void handleToggleBookmark(id, val)}
                />
              ))}
            </div>
          </section>
        )}

      {/* All Filtered Courses */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-[#0F172A]">
            {selectedCategory === 'All' ? 'All Available Courses' : selectedCategory} (
            {visibleCourses.length})
          </h2>
          {filtering && <span className="text-xs font-medium text-slate-400">Updating...</span>}
        </div>

        {visibleCourses.length > 0 ? (
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {visibleCourses.map((course) => (
              <div key={course.id} className="flex flex-col gap-2">
                <CourseCard
                  course={course}
                  showBookmark={!isGuest}
                  bookmarkPending={Boolean(bookmarkPending[course.id])}
                  onToggleBookmark={(id, val) => void handleToggleBookmark(id, val)}
                />
                {!isGuest && (
                  <button
                    type="button"
                    disabled={Boolean(enrollPending[course.id])}
                    onClick={() =>
                      course.is_enrolled
                        ? navigate(`/courses/${course.id}/learn`)
                        : void handleEnroll(course.id)
                    }
                    className={`inline-flex items-center justify-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-bold transition ${
                      course.is_enrolled
                        ? 'border border-emerald-200 bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                        : 'bg-[#2563EB] text-white hover:bg-blue-700'
                    }`}
                  >
                    {course.is_enrolled && <Check className="h-3.5 w-3.5" />}
                    <span>
                      {enrollPending[course.id]
                        ? 'Enrolling...'
                        : course.is_enrolled
                          ? 'Enrolled · Continue Learning'
                          : 'Enroll Now'}
                    </span>
                  </button>
                )}
              </div>
            ))}
          </div>
        ) : (
          <EmptyStateCard
            title="No courses found"
            description="Try a different keyword, difficulty level, or clear your active filters."
            action={
              <button
                type="button"
                onClick={handleClearFilters}
                className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
              >
                Clear Search &amp; Filters
              </button>
            }
          />
        )}
      </section>
    </div>
  )
}
