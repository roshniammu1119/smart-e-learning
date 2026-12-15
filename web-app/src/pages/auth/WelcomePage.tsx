import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, BookOpen, Compass, Sparkles, TrendingUp, UserCheck } from 'lucide-react'
import { AppLogo, StatusBadge } from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'

const ONBOARDING_HIGHLIGHTS = [
  {
    tag: 'AI RECOMMENDATIONS',
    title: 'Your potential. Your pace.',
    subtitle: 'Adaptive course matching tailored to your career goals, skill level, and weekly hours.',
    icon: Sparkles,
  },
  {
    tag: 'FOCUSED LESSONS',
    title: 'Bite-sized clarity.',
    subtitle: 'Interactive video lectures, transcripts, timestamped notes, and instant AI explanations.',
    icon: BookOpen,
  },
  {
    tag: 'REAL PROGRESS',
    title: 'Progress that sticks.',
    subtitle: 'Track study streaks, practice quizzes, skill growth, and earned completion certificates.',
    icon: TrendingUp,
  },
] as const

export function WelcomePage() {
  const { enterGuestMode } = useAuth()
  const navigate = useNavigate()
  const [slideIndex, setSlideIndex] = useState(0)

  const currentSlide = ONBOARDING_HIGHLIGHTS[slideIndex]
  const SlideIcon = currentSlide.icon

  const handleGuestContinue = () => {
    enterGuestMode()
    navigate(ROUTE_PATHS.HOME, { replace: true })
  }

  return (
    <div className="flex min-h-screen flex-col justify-between bg-[#F8F9FE] px-4 py-8 sm:px-8">
      <header className="mx-auto flex w-full max-w-5xl items-center justify-between">
        <AppLogo />
        <div className="flex items-center gap-3">
          <Link
            to={ROUTE_PATHS.SIGN_IN}
            className="rounded-xl px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white hover:text-[#0F172A]"
          >
            Sign In
          </Link>
          <Link
            to={ROUTE_PATHS.SIGN_UP}
            className="rounded-xl bg-[#2563EB] px-4 py-2 text-sm font-semibold text-white transition hover:bg-blue-700"
          >
            Create Account
          </Link>
        </div>
      </header>

      <main className="mx-auto my-10 grid w-full max-w-5xl items-center gap-8 lg:grid-cols-2">
        <div className="space-y-6">
          <StatusBadge variant="purple">Smart E-Learning Platform</StatusBadge>
          <h1 className="text-4xl font-extrabold tracking-tight text-[#0F172A] sm:text-5xl">
            Your future starts with one lesson.
          </h1>
          <p className="max-w-lg text-base leading-relaxed text-slate-600">
            Master UI/UX design, generative AI, Python, Java, databases, and full-stack web
            development with an adaptive curriculum built around your pace.
          </p>

          <div className="flex flex-col gap-3 sm:flex-row">
            <Link
              to={ROUTE_PATHS.SIGN_UP}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-6 py-3.5 text-sm font-bold text-white shadow-sm transition hover:bg-blue-700"
            >
              <span>Create Account</span>
              <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to={ROUTE_PATHS.SIGN_IN}
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-300 bg-white px-6 py-3.5 text-sm font-bold text-[#0F172A] transition hover:bg-slate-50"
            >
              <UserCheck className="h-4 w-4 text-[#2563EB]" />
              <span>Sign In</span>
            </Link>
          </div>

          <button
            type="button"
            onClick={handleGuestContinue}
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 transition hover:text-[#2563EB]"
          >
            <Compass className="h-4 w-4" />
            <span>Continue as Guest (Explore Catalog)</span>
          </button>
        </div>

        <div className="rounded-3xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
          <div className="flex items-center justify-between">
            <span className="text-[11px] font-bold tracking-wider text-[#7C3AED] uppercase">
              {currentSlide.tag}
            </span>
            <span className="text-xs font-semibold text-slate-400">
              {slideIndex + 1} / {ONBOARDING_HIGHLIGHTS.length}
            </span>
          </div>

          <div className="my-6 flex h-36 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-50 via-indigo-50 to-violet-50">
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-white shadow-md">
              <SlideIcon className="h-8 w-8" />
            </div>
          </div>

          <h2 className="text-xl font-bold text-[#0F172A]">{currentSlide.title}</h2>
          <p className="mt-2 min-h-[3rem] text-sm leading-relaxed text-slate-600">
            {currentSlide.subtitle}
          </p>

          <div className="mt-6 flex items-center justify-between">
            <div className="flex items-center gap-2">
              {ONBOARDING_HIGHLIGHTS.map((item, idx) => (
                <button
                  key={item.tag}
                  type="button"
                  aria-label={`Highlight ${idx + 1}`}
                  onClick={() => setSlideIndex(idx)}
                  className={`h-2 rounded-full transition-all ${
                    idx === slideIndex ? 'w-6 bg-[#2563EB]' : 'w-2 bg-slate-200 hover:bg-slate-300'
                  }`}
                />
              ))}
            </div>
            <button
              type="button"
              onClick={() => setSlideIndex((prev) => (prev + 1) % ONBOARDING_HIGHLIGHTS.length)}
              className="text-xs font-bold text-[#2563EB] hover:underline"
            >
              Next highlight →
            </button>
          </div>
        </div>
      </main>

      <footer className="mx-auto w-full max-w-5xl text-center text-xs text-slate-400">
        Powered by your curiosity · Connected to LearnAI PHP &amp; MySQL backend
      </footer>
    </div>
  )
}
