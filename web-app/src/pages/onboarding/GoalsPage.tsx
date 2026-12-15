import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, Loader2 } from 'lucide-react'
import { useAuth } from '@/hooks'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { profileService } from '@/services'
import { extractErrorMessage } from '@/utils'

const LEVELS = ['Beginner', 'Intermediate', 'Advanced'] as const
const COMMITMENTS = [
  { value: '2 hours / week', note: 'Slow & steady' },
  { value: '4 hours / week', note: 'Recommended for your goal' },
  { value: '6 hours / week', note: 'Make faster progress' },
] as const

interface InterestsState {
  interests?: string[]
}

export function GoalsPage() {
  const { session, profile, updateProfileData } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const state = (location.state as InterestsState | null) ?? null
  const interestsList = state?.interests ?? ['UI/UX Design', 'Artificial Intelligence']

  const [careerGoal, setCareerGoal] = useState(
    profile?.learning_goals || 'Become a product designer',
  )
  const [level, setLevel] = useState<(typeof LEVELS)[number]>('Beginner')
  const [weeklyCommitment, setWeeklyCommitment] = useState(
    profile?.weekly_commitment || '4 hours / week',
  )
  const [isSaving, setIsSaving] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!session || session.userId <= 0) {
      navigate(ROUTE_PATHS.ONBOARDING_PLAN_READY, { replace: true })
      return
    }

    setErrorMessage(null)
    setIsSaving(true)
    try {
      const updated = await profileService.updateProfile({
        user_id: session.userId,
        full_name: profile?.full_name || session.name || 'LearnAI Student',
        email: profile?.email || session.email,
        profile_description: profile?.profile_description || 'Aspiring product designer',
        learning_goals: careerGoal.trim() || 'Master AI & Product Design',
        interests: interestsList.join(' · '),
        weekly_commitment: weeklyCommitment,
        personalization_settings: `Level: ${level}, AI Recommendations: ON`,
        learning_reminders: profile?.learning_reminders ?? true,
        profile_photo: profile?.profile_photo ?? '',
      })
      updateProfileData(updated)
      navigate(ROUTE_PATHS.ONBOARDING_PLAN_READY, {
        replace: true,
        state: {
          careerGoal: updated.learning_goals,
          weeklyCommitment: updated.weekly_commitment,
          interests: interestsList,
          level,
        },
      })
    } catch (err) {
      setErrorMessage(extractErrorMessage(err, 'Could not save learning goals'))
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <AuthLayout>
      <div className="mb-4 flex items-center justify-between text-xs font-semibold">
        <button
          type="button"
          onClick={() => navigate(ROUTE_PATHS.ONBOARDING_INTERESTS)}
          className="inline-flex items-center gap-1 text-slate-500 hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>Back</span>
        </button>
        <span className="text-[#2563EB]">Step 2 of 2 · Your direction</span>
      </div>

      <div className="mb-5 h-1.5 w-full overflow-hidden rounded-full bg-slate-100">
        <div className="h-full w-full rounded-full bg-[#2563EB]" />
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Your learning goals</h1>
      <p className="mt-1 text-sm text-slate-600">
        We&apos;ll save your pace and level directly to your LearnAI profile.
      </p>

      {errorMessage && (
        <div className="mt-4 flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{errorMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="mt-5 space-y-5">
        <div>
          <label htmlFor="career-goal" className="block text-xs font-bold text-slate-700">
            My career goal
          </label>
          <input
            id="career-goal"
            type="text"
            value={careerGoal}
            onChange={(e) => setCareerGoal(e.target.value)}
            placeholder="e.g. Become a product designer"
            className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB]"
          />
        </div>

        <div>
          <span className="block text-xs font-bold text-slate-700">My experience level</span>
          <div className="mt-2 grid grid-cols-3 gap-2">
            {LEVELS.map((lvl) => (
              <button
                key={lvl}
                type="button"
                onClick={() => setLevel(lvl)}
                className={`rounded-xl border py-2 text-xs font-bold transition ${
                  level === lvl
                    ? 'border-[#7C3AED] bg-violet-50 text-[#7C3AED]'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                {lvl}
              </button>
            ))}
          </div>
        </div>

        <div>
          <span className="block text-xs font-bold text-slate-700">
            Time I can make each week
          </span>
          <div className="mt-2 space-y-2">
            {COMMITMENTS.map((opt) => {
              const active = weeklyCommitment === opt.value
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => setWeeklyCommitment(opt.value)}
                  className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-2.5 text-left transition ${
                    active
                      ? 'border-[#2563EB] bg-blue-50'
                      : 'border-slate-200 bg-white hover:bg-slate-50'
                  }`}
                >
                  <div>
                    <div className="text-xs font-bold text-[#0F172A]">{opt.value}</div>
                    <div className="text-[11px] text-slate-500">{opt.note}</div>
                  </div>
                  <span
                    className={`h-4 w-4 rounded-full border-2 ${
                      active ? 'border-[#2563EB] bg-[#2563EB]' : 'border-slate-300'
                    }`}
                  />
                </button>
              )
            })}
          </div>
        </div>

        <button
          type="submit"
          disabled={isSaving}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
        >
          {isSaving && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{isSaving ? 'Saving Plan...' : 'Build my learning plan'}</span>
        </button>
      </form>
    </AuthLayout>
  )
}
