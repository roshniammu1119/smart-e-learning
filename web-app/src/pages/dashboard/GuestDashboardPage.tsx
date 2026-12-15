import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  BookOpen,
  Compass,
  FolderKanban,
  Layers,
  Lock,
  LogIn,
  Search,
  Sparkles,
  Star,
  UserPlus,
} from 'lucide-react'
import {
  CategoryChart,
  CourseCard,
  DashboardSkeleton,
  EmptyStateCard,
  ErrorStateCard,
  StatusBadge,
} from '@/components'
import { useDebounce } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { aiService, courseService } from '@/services'
import type { CourseItem } from '@/types'
import { extractErrorMessage } from '@/utils'

export function GuestDashboardPage() {
  const [courses, setCourses] = useState<CourseItem[]>([])
  const [recommended, setRecommended] = useState<CourseItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [searchQuery, setSearchQuery] = useState('')
  const [selectedCategory, setSelectedCategory] = useState('All')
  const debouncedSearchQuery = useDebounce(searchQuery, 200)

  const fetchCatalogPayload = useCallback(async () => {
    const [coursesRes, recsRes] = await Promise.all([
      courseService.getCourses({ userId: 0 }),
      aiService.getRecommendations({ userId: 0 }),
    ])
    return {
      courses: coursesRes.courses,
      recommended: recsRes.recommendations,
    }
  }, [])

  const handleRetryLoad = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      const payload = await fetchCatalogPayload()
      setCourses(payload.courses)
      setRecommended(payload.recommended)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load catalog data from PHP backend.'))
    } finally {
      setLoading(false)
    }
  }, [fetchCatalogPayload])

  useEffect(() => {
    let active = true
    fetchCatalogPayload()
      .then((payload) => {
        if (!active) return
        setCourses(payload.courses)
        setRecommended(payload.recommended)
      })
      .catch((err: unknown) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load catalog data from PHP backend.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [fetchCatalogPayload])

  const categories = useMemo(() => {
    const unique = Array.from(new Set(courses.map((c) => c.category))).sort()
    return ['All', ...unique]
  }, [courses])

  const categoryDistribution = useMemo(() => {
    const counts = new Map<string, number>()
    courses.forEach((c) => {
      counts.set(c.category, (counts.get(c.category) ?? 0) + 1)
    })
    return Array.from(counts.entries())
      .map(([category, count]) => ({ category, count }))
      .sort((a, b) => b.count - a.count)
  }, [courses])

  const catalogMetrics = useMemo(() => {
    const totalCourses = courses.length
    const totalLessons = courses.reduce((acc, c) => acc + (Number(c.total_lessons) || 0), 0)
    const avgRating =
      totalCourses > 0
        ? (courses.reduce((acc, c) => acc + (Number(c.rating) || 0), 0) / totalCourses).toFixed(1)
        : '0.0'
    return {
      totalCourses,
      categoriesCount: Math.max(0, categories.length - 1),
      totalLessons,
      avgRating,
    }
  }, [courses, categories.length])

  const filteredCatalog = useMemo(() => {
    const q = debouncedSearchQuery.trim().toLowerCase()
    return courses.filter((c) => {
      const catMatch = selectedCategory === 'All' || c.category === selectedCategory
      if (!catMatch) return false
      if (!q) return true
      return (
        c.title.toLowerCase().includes(q) ||
        c.description.toLowerCase().includes(q) ||
        c.category.toLowerCase().includes(q) ||
        (typeof c.skills === 'string' && c.skills.toLowerCase().includes(q))
      )
    })
  }, [courses, debouncedSearchQuery, selectedCategory])

  if (loading) {
    return <DashboardSkeleton />
  }

  if (error) {
    return (
      <ErrorStateCard
        title="Unable to load guest catalog dashboard"
        message={error}
        onRetry={() => void handleRetryLoad()}
      />
    )
  }

  return (
    <div className="space-y-6">
      {/* Guest Mode Banner */}
      <section className="rounded-2xl bg-gradient-to-r from-[#0F172A] to-[#1E293B] p-6 text-white sm:p-7">
        <div className="flex flex-col justify-between gap-5 lg:flex-row lg:items-center">
          <div className="space-y-2">
            <StatusBadge variant="neutral">Guest Browsing Mode</StatusBadge>
            <h1 className="text-2xl font-bold tracking-tight sm:text-3xl">
              Explore LearnAI Courses
            </h1>
            <p className="max-w-2xl text-sm text-slate-300">
              You are previewing the live course catalog as a guest. Create an account or sign in
              to track lesson progress, save notes, take quizzes, and unlock personalized AI paths.
            </p>
          </div>

          <div className="flex flex-wrap gap-2.5">
            <Link
              to={ROUTE_PATHS.SIGN_IN}
              className="inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700"
            >
              <LogIn className="h-4 w-4" />
              <span>Sign In</span>
            </Link>
            <Link
              to={ROUTE_PATHS.SIGN_UP}
              className="inline-flex items-center gap-2 rounded-xl border border-slate-600 bg-slate-800 px-4 py-2.5 text-xs font-bold text-white transition hover:bg-slate-700"
            >
              <UserPlus className="h-4 w-4" />
              <span>Create Account</span>
            </Link>
          </div>
        </div>
      </section>

      {/* 4 Real Catalog KPI Cards */}
      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Available Courses</span>
            <BookOpen className="h-4 w-4 text-[#2563EB]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">{catalogMetrics.totalCourses}</div>
          <div className="mt-1 text-xs text-slate-500">Active courses in catalog</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Subject Categories</span>
            <FolderKanban className="h-4 w-4 text-[#7C3AED]" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">
            {catalogMetrics.categoriesCount}
          </div>
          <div className="mt-1 text-xs text-slate-500">Specialized learning tracks</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Average Rating</span>
            <Star className="h-4 w-4 text-amber-500" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">{catalogMetrics.avgRating} ★</div>
          <div className="mt-1 text-xs text-slate-500">Across all catalog courses</div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500">Total Lessons</span>
            <Layers className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-2xl font-bold text-[#0F172A]">{catalogMetrics.totalLessons}</div>
          <div className="mt-1 text-xs text-slate-500">Structured video &amp; text modules</div>
        </div>
      </section>

      {/* Category Distribution Chart + Account Unlock Card */}
      <section className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-bold text-[#0F172A]">Courses by Category</h2>
              <p className="text-xs text-slate-500">Live distribution across the MySQL course catalog</p>
            </div>
            <Link
              to={ROUTE_PATHS.EXPLORE}
              className="inline-flex items-center gap-1 text-xs font-bold text-[#2563EB] hover:underline"
            >
              <Compass className="h-3.5 w-3.5" />
              <span>Explore all</span>
            </Link>
          </div>
          <CategoryChart items={categoryDistribution} />
        </div>

        <div className="flex flex-col justify-between rounded-2xl border border-violet-200 bg-violet-50/70 p-5">
          <div>
            <div className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-violet-100 text-[#7C3AED]">
              <Lock className="h-5 w-5" />
            </div>
            <h2 className="mt-3 text-base font-bold text-[#0F172A]">
              Unlock Your Personal Study Desk
            </h2>
            <p className="mt-1 text-xs leading-relaxed text-slate-600">
              Sign in with a Learner account to access:
            </p>
            <ul className="mt-3 space-y-1.5 text-xs font-medium text-slate-700">
              <li>• Personal progress tracking &amp; lesson resume</li>
              <li>• AI Assistant Q&amp;A and tailored match scores</li>
              <li>• Study Planner, Quiz grading &amp; Certificates</li>
            </ul>
          </div>
          <Link
            to={ROUTE_PATHS.SIGN_UP}
            className="mt-5 inline-flex items-center justify-center rounded-xl bg-[#7C3AED] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-violet-700"
          >
            Create Free Account
          </Link>
        </div>
      </section>

      {/* Top Ranked Courses */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Sparkles className="h-5 w-5 text-[#7C3AED]" />
            <h2 className="text-lg font-bold text-[#0F172A]">Top Rated Catalog Picks</h2>
          </div>
          <Link to={ROUTE_PATHS.EXPLORE} className="text-xs font-bold text-[#2563EB] hover:underline">
            Explore catalog ›
          </Link>
        </div>

        {recommended.length ? (
          <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
            {recommended.slice(0, 3).map((course) => (
              <CourseCard key={course.id} course={course} />
            ))}
          </div>
        ) : (
          <EmptyStateCard
            title="No featured courses available"
            description="Courses will appear here once seeded in the backend."
          />
        )}
      </section>

      {/* Interactive Catalog Directory Table */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-base font-bold text-[#0F172A]">Course Directory</h2>
            <p className="text-xs text-slate-500">
              Filter and search all {courses.length} courses in the catalog
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-3.5 w-3.5 -translate-y-1/2 text-slate-400" />
              <input
                type="search"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Filter courses..."
                className="rounded-xl border border-slate-200 bg-slate-50 py-1.5 pr-3 pl-8 text-xs text-[#0F172A] outline-none focus:border-[#2563EB] focus:bg-white"
              />
            </div>
            <select
              aria-label="Filter by category"
              value={selectedCategory}
              onChange={(e) => setSelectedCategory(e.target.value)}
              className="rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-[#0F172A] outline-none focus:border-[#2563EB]"
            >
              {categories.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>
        </div>

        {filteredCatalog.length ? (
          <div className="mt-4 overflow-x-auto">
            <table className="w-full min-w-[640px] text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 text-[11px] font-bold tracking-wider text-slate-400 uppercase">
                  <th className="py-2.5 pr-4">Course</th>
                  <th className="py-2.5 pr-4">Category</th>
                  <th className="py-2.5 pr-4">Level</th>
                  <th className="py-2.5 pr-4">Duration</th>
                  <th className="py-2.5 pr-4">Rating</th>
                  <th className="py-2.5 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredCatalog.map((course) => (
                  <tr key={course.id} className="hover:bg-slate-50/70">
                    <td className="py-3 pr-4">
                      <div className="font-bold text-[#0F172A]">{course.title}</div>
                      <div className="line-clamp-1 text-[11px] text-slate-500">
                        {course.subtitle || course.description}
                      </div>
                    </td>
                    <td className="py-3 pr-4 text-slate-600">{course.category}</td>
                    <td className="py-3 pr-4">
                      <StatusBadge variant="neutral">{course.level}</StatusBadge>
                    </td>
                    <td className="py-3 pr-4 text-slate-600">{course.duration}</td>
                    <td className="py-3 pr-4 font-semibold text-[#0F172A]">
                      {Number(course.rating).toFixed(1)} ★
                    </td>
                    <td className="py-3 text-right">
                      <Link
                        to={`/courses/${course.id}`}
                        className="font-bold text-[#2563EB] hover:underline"
                      >
                        Preview
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="mt-4">
            <EmptyStateCard
              title="No matching courses"
              description="Try clearing your search text or selecting All categories."
              action={
                <button
                  type="button"
                  onClick={() => {
                    setSearchQuery('')
                    setSelectedCategory('All')
                  }}
                  className="rounded-xl border border-slate-300 bg-white px-3.5 py-1.5 text-xs font-bold text-[#0F172A]"
                >
                  Reset Filters
                </button>
              }
            />
          </div>
        )}
      </section>
    </div>
  )
}
