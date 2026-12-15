import { useLocation, useNavigate } from 'react-router-dom'
import { ArrowRight, CheckCircle2, Sparkles } from 'lucide-react'
import { useAuth } from '@/hooks'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'

interface PlanReadyState {
  careerGoal?: string
  weeklyCommitment?: string
  interests?: string[]
  level?: string
}

export function PlanReadyPage() {
  const { session, profile } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const state = (location.state as PlanReadyState | null) ?? null

  const displayName = profile?.full_name || session?.name || 'Learner'
  const goal = state?.careerGoal || profile?.learning_goals || 'Master AI & Product Design'
  const commitment = state?.weeklyCommitment || profile?.weekly_commitment || '4 hours / week'
  const interests =
    state?.interests?.join(' · ') || profile?.interests || 'UI/UX Design · Artificial Intelligence'

  return (
    <AuthLayout>
      <div className="inline-flex items-center gap-1.5 rounded-full bg-violet-50 px-3 py-1 text-[11px] font-bold tracking-wider text-[#7C3AED] uppercase">
        <Sparkles className="h-3.5 w-3.5" />
        <span>Personalized for {displayName}</span>
      </div>

      <h1 className="mt-4 text-2xl font-bold text-[#0F172A]">Your learning plan is ready!</h1>
      <p className="mt-1 text-sm text-slate-600">
        Your preferences are saved to your account and will power your AI recommendations.
      </p>

      <div className="mt-5 space-y-3 rounded-2xl border border-slate-200 bg-slate-50 p-4 text-xs">
        <div className="flex items-start gap-2">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          <div>
            <div className="font-bold text-[#0F172A]">Goal</div>
            <div className="text-slate-600">{goal}</div>
          </div>
        </div>
        <div className="flex items-start gap-2">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          <div>
            <div className="font-bold text-[#0F172A]">Focus Areas</div>
            <div className="text-slate-600">{interests}</div>
          </div>
        </div>
        <div className="flex items-start gap-2">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          <div>
            <div className="font-bold text-[#0F172A]">Weekly Commitment</div>
            <div className="text-slate-600">{commitment}</div>
          </div>
        </div>
      </div>

      <button
        type="button"
        onClick={() => navigate(ROUTE_PATHS.HOME, { replace: true })}
        className="mt-6 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700"
      >
        <span>Start Learning</span>
        <ArrowRight className="h-4 w-4" />
      </button>
    </AuthLayout>
  )
}
