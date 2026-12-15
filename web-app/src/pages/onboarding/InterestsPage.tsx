import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Check, Sparkles } from 'lucide-react'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'

const SUBJECT_OPTIONS = [
  'UI/UX Design',
  'Artificial Intelligence',
  'Product Management',
  'Programming',
  'Data Science',
  'Web Development',
] as const

export function InterestsPage() {
  const navigate = useNavigate()
  const [selected, setSelected] = useState<string[]>([
    'UI/UX Design',
    'Artificial Intelligence',
  ])

  const toggleSubject = (subject: string) => {
    setSelected((prev) =>
      prev.includes(subject) ? prev.filter((item) => item !== subject) : [...prev, subject],
    )
  }

  const canContinue = selected.length >= 2

  const handleContinue = () => {
    if (!canContinue) return
    navigate(ROUTE_PATHS.ONBOARDING_GOALS, {
      state: { interests: selected },
    })
  }

  return (
    <AuthLayout>
      <div className="mb-4 flex items-center justify-between text-xs font-semibold">
        <span className="text-[#2563EB]">Step 1 of 2 · Your interests</span>
        <Link to={ROUTE_PATHS.HOME} className="text-slate-400 hover:text-slate-600">
          Skip
        </Link>
      </div>

      <div className="mb-5 h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
        <div className="h-full w-1/2 rounded-full bg-[#2563EB]" />
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Make it yours</h1>
      <p className="mt-1 text-sm text-slate-600">
        Pick at least 2 subjects to tailor your AI course recommendations.
      </p>

      <div className="mt-5 grid grid-cols-2 gap-2.5">
        {SUBJECT_OPTIONS.map((subject) => {
          const isSelected = selected.includes(subject)
          return (
            <button
              key={subject}
              type="button"
              onClick={() => toggleSubject(subject)}
              className={`flex items-center justify-between rounded-xl border px-3.5 py-3 text-left text-xs font-bold transition ${
                isSelected
                  ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                  : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
              }`}
            >
              <span>{subject}</span>
              {isSelected && <Check className="h-4 w-4 shrink-0" />}
            </button>
          )
        })}
      </div>

      <p className="mt-4 text-xs font-medium text-slate-500">
        {canContinue
          ? `${selected.length} subjects selected`
          : 'Pick at least 2 subjects to continue'}
      </p>

      <button
        type="button"
        disabled={!canContinue}
        onClick={handleContinue}
        className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
      >
        <Sparkles className="h-4 w-4" />
        <span>Continue</span>
      </button>
    </AuthLayout>
  )
}
