import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { AlertCircle, Bell, Calendar, Clock, Loader2, Plus } from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { plannerService, type PlannerResponse } from '@/services'
import { extractErrorMessage } from '@/utils'

export function StudyPlannerPage() {
  const { session } = useAuth()
  const { showToast } = useToast()
  const userId = session?.userId ?? 0

  const [planner, setPlanner] = useState<PlannerResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [dateStr, setDateStr] = useState('Today · Monday')
  const [timeStr, setTimeStr] = useState('7:00 PM')
  const [title, setTitle] = useState('')
  const [details, setDetails] = useState('')
  const [reminderEnabled, setReminderEnabled] = useState(true)
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const loadPlanner = useCallback(async () => {
    if (userId <= 0) return
    setError(null)
    try {
      const res = await plannerService.getPlanner(userId)
      setPlanner(res)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load study planner.'))
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    plannerService
      .getPlanner(userId)
      .then((res) => {
        if (!active) return
        setPlanner(res)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load study planner.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [userId])

  const handleSchedule = async (e: FormEvent) => {
    e.preventDefault()
    setFormError(null)
    if (!title.trim()) {
      setFormError('Session title is required.')
      return
    }
    if (!timeStr.trim()) {
      setFormError('Session time is required.')
      return
    }
    if (userId <= 0) return

    setSubmitting(true)
    try {
      await plannerService.scheduleSession({
        user_id: userId,
        date_str: dateStr.trim() || 'Today',
        time_str: timeStr.trim(),
        title: title.trim(),
        details: details.trim() || 'Focused practice · 30 min',
        reminder_enabled: reminderEnabled,
      })
      setTitle('')
      setDetails('')
      showToast('Study session scheduled!')
      await loadPlanner()
    } catch (err) {
      setFormError(extractErrorMessage(err, 'Could not schedule study session.'))
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <DashboardSkeleton />
  if (error || !planner) {
    return (
      <ErrorStateCard
        title="Unable to load Study Planner"
        message={error || 'Planner unavailable.'}
        onRetry={() => void loadPlanner()}
      />
    )
  }

  const commitmentPct = Math.round((planner.commitment_progress || 0) * 100)

  return (
    <div className="space-y-6">
      <header className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
              <Calendar className="h-3.5 w-3.5" />
              <span>{planner.month_title}</span>
            </span>
            <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">Make Room for Growth</h1>
            <p className="mt-0.5 text-xs text-slate-500">{planner.date_header}</p>
          </div>
          <div className="rounded-xl border border-blue-100 bg-blue-50 px-4 py-2.5 text-xs">
            <div className="font-semibold text-slate-600">{planner.commitment_title}</div>
            <div className="font-bold text-[#2563EB]">
              {planner.commitment_done} ({commitmentPct}%)
            </div>
          </div>
        </div>

        <div className="mt-4">
          <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
            <div
              style={{ width: `${Math.min(100, Math.max(0, commitmentPct))}%` }}
              className="h-full rounded-full bg-[#2563EB]"
            />
          </div>
          <p className="mt-2 text-xs text-slate-500">{planner.commitment_note}</p>
        </div>
      </header>

      <div className="grid gap-6 lg:grid-cols-3">
        {/* Schedule Form */}
        <form
          onSubmit={handleSchedule}
          className="h-fit space-y-4 rounded-2xl border border-slate-200 bg-white p-5"
        >
          <h2 className="text-sm font-bold text-[#0F172A]">Schedule Study Session</h2>

          {formError && (
            <div className="flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs font-medium text-red-700">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{formError}</span>
            </div>
          )}

          <div>
            <label htmlFor="plan-date" className="block text-xs font-bold text-slate-700">
              Day / Date
            </label>
            <input
              id="plan-date"
              type="text"
              value={dateStr}
              onChange={(e) => setDateStr(e.target.value)}
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <div>
            <label htmlFor="plan-time" className="block text-xs font-bold text-slate-700">
              Time
            </label>
            <input
              id="plan-time"
              type="text"
              value={timeStr}
              onChange={(e) => setTimeStr(e.target.value)}
              placeholder="7:00 PM"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <div>
            <label htmlFor="plan-title" className="block text-xs font-bold text-slate-700">
              Session Title
            </label>
            <input
              id="plan-title"
              type="text"
              value={title}
              onChange={(e) => {
                setTitle(e.target.value)
                setFormError(null)
              }}
              placeholder="e.g. Prompt Engineering Practice"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <div>
            <label htmlFor="plan-details" className="block text-xs font-bold text-slate-700">
              Details &amp; Duration
            </label>
            <input
              id="plan-details"
              type="text"
              value={details}
              onChange={(e) => setDetails(e.target.value)}
              placeholder="Module 2 review · 30 min"
              className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs text-[#0F172A] outline-none focus:border-[#2563EB]"
            />
          </div>

          <label className="flex cursor-pointer items-center gap-2 text-xs font-medium text-slate-700">
            <input
              type="checkbox"
              checked={reminderEnabled}
              onChange={(e) => setReminderEnabled(e.target.checked)}
              className="h-4 w-4 rounded border-slate-300 text-[#2563EB]"
            />
            <span>Enable 10-minute session reminder</span>
          </label>

          <button
            type="submit"
            disabled={submitting}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
          >
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Plus className="h-4 w-4" />}
            <span>{submitting ? 'Scheduling...' : 'Schedule Session'}</span>
          </button>
        </form>

        {/* Sessions List */}
        <div className="space-y-3 lg:col-span-2">
          {planner.sessions.length > 0 ? (
            planner.sessions.map((sess) => (
              <div
                key={sess.id}
                className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="inline-flex items-center gap-1 text-xs font-bold text-[#2563EB]">
                      <Clock className="h-3.5 w-3.5" />
                      {sess.time}
                    </span>
                    <span className="rounded bg-blue-50 px-2 py-0.5 text-[10px] font-bold text-[#2563EB]">
                      {sess.tag}
                    </span>
                  </div>
                  <h3 className="mt-1.5 text-base font-bold text-[#0F172A]">{sess.title}</h3>
                  <p className="mt-0.5 text-xs text-slate-600">{sess.details}</p>
                </div>

                <div
                  className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-semibold ${
                    sess.reminder_enabled
                      ? 'bg-emerald-50 text-emerald-700'
                      : 'bg-slate-100 text-slate-500'
                  }`}
                >
                  <Bell className="h-3.5 w-3.5" />
                  <span>{sess.reminder_enabled ? 'Reminder On' : 'Reminder Off'}</span>
                </div>
              </div>
            ))
          ) : (
            <EmptyStateCard
              title="No sessions scheduled yet"
              description="Use the form on the left to schedule your next focused study session."
            />
          )}
        </div>
      </div>
    </div>
  )
}
