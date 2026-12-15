import { memo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bookmark, Clock, Sparkles, Star, Users } from 'lucide-react'
import type { CourseItem } from '@/types'
import { resolveCourseThumbnailUrl } from '@/utils'

interface CourseCardProps {
  course: CourseItem
  showBookmark?: boolean
  onToggleBookmark?: (courseId: string, nextValue: boolean) => void
  bookmarkPending?: boolean
}

export const CourseCard = memo(function CourseCard({
  course,
  showBookmark = false,
  onToggleBookmark,
  bookmarkPending = false,
}: CourseCardProps) {
  const [imgFailed, setImgFailed] = useState(false)
  const thumbUrl = resolveCourseThumbnailUrl(course.id, course.thumbnail_url)
  const isBookmarked = Boolean(course.is_bookmarked)

  return (
    <div className="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-4 transition hover:-translate-y-0.5 hover:border-blue-300 hover:shadow-md">
      <div>
        <div className="relative mb-3.5 h-36 overflow-hidden rounded-xl bg-gradient-to-br from-blue-50 via-indigo-50 to-violet-100">
          {thumbUrl && !imgFailed ? (
            <img
              src={thumbUrl}
              alt={course.title}
              loading="lazy"
              decoding="async"
              onError={() => setImgFailed(true)}
              className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center text-[#7C3AED]">
              <Sparkles className="h-8 w-8" />
            </div>
          )}

          {course.match_percentage && (
            <span className="absolute top-2.5 left-2.5 inline-flex items-center gap-1 rounded-full bg-[#0F172A]/85 px-2.5 py-1 text-[10px] font-bold text-white backdrop-blur-sm">
              <Sparkles className="h-3 w-3 text-violet-300" />
              <span>{course.match_percentage} Match</span>
            </span>
          )}

          {showBookmark && onToggleBookmark && (
            <button
              type="button"
              disabled={bookmarkPending}
              onClick={() => onToggleBookmark(course.id, !isBookmarked)}
              aria-label={isBookmarked ? 'Remove bookmark' : 'Bookmark course'}
              className={`absolute top-2.5 right-2.5 flex h-8 w-8 items-center justify-center rounded-lg border transition active:scale-95 ${
                isBookmarked
                  ? 'border-[#2563EB] bg-[#2563EB] text-white'
                  : 'border-white/70 bg-white/90 text-slate-600 hover:text-[#2563EB]'
              }`}
            >
              <Bookmark className={`h-4 w-4 ${isBookmarked ? 'fill-current' : ''}`} />
            </button>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          <span className="rounded-md bg-violet-50 px-2 py-0.5 text-[10px] font-bold tracking-wide text-[#7C3AED] uppercase">
            {course.category}
          </span>
          <span className="rounded-md bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-600">
            {course.level}
          </span>
        </div>

        <Link to={`/courses/${course.id}`} className="mt-2 block">
          <h3 className="line-clamp-1 text-base font-bold text-[#0F172A] transition group-hover:text-[#2563EB]">
            {course.title}
          </h3>
        </Link>

        <p className="mt-1 line-clamp-2 text-xs leading-relaxed text-slate-600">
          {course.match_reason || course.subtitle || course.description}
        </p>
      </div>

      <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
        <div className="flex items-center gap-3">
          <span className="inline-flex items-center gap-1 font-semibold text-[#0F172A]">
            <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" />
            <span>{Number(course.rating).toFixed(1)}</span>
          </span>
          <span className="inline-flex items-center gap-1">
            <Clock className="h-3.5 w-3.5" />
            <span>{course.duration}</span>
          </span>
          {course.learners_count && (
            <span className="hidden items-center gap-1 sm:inline-flex">
              <Users className="h-3.5 w-3.5" />
              <span>{course.learners_count}</span>
            </span>
          )}
        </div>

        <Link
          to={`/courses/${course.id}`}
          className="font-bold text-[#2563EB] hover:underline"
        >
          {course.is_enrolled ? 'Continue ›' : 'View ›'}
        </Link>
      </div>
    </div>
  )
})
