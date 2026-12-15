import { useCallback, useEffect, useRef, useState } from 'react'
import { Award, Check, Download, Share2, Sparkles, Trophy } from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { achievementsService, type AchievementsResponse } from '@/services'
import { extractErrorMessage } from '@/utils'

export function AchievementsPage() {
  const { session, profile } = useAuth()
  const { showToast } = useToast()
  const userId = session?.userId ?? 0

  const [data, setData] = useState<AchievementsResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [copiedCert, setCopiedCert] = useState(false)
  const copyTimerRef = useRef<number | null>(null)

  useEffect(() => {
    return () => {
      if (copyTimerRef.current !== null) {
        window.clearTimeout(copyTimerRef.current)
      }
    }
  }, [])

  const loadAchievements = useCallback(async () => {
    if (userId <= 0) return
    setLoading(true)
    setError(null)
    try {
      const res = await achievementsService.getAchievements(userId)
      setData(res)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load achievements.'))
    } finally {
      setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    achievementsService
      .getAchievements(userId)
      .then((res) => {
        if (!active) return
        setData(res)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load achievements.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [userId])

  const handlePrintPdf = () => {
    window.print()
  }

  const handleShare = async () => {
    if (!data) return
    const shareText = `${profile?.full_name || data.certificate.recipient_name} earned ${data.certificate.course_name} (${data.certificate.credential_id}) on LearnAI!`
    if (navigator.share) {
      try {
        await navigator.share({
          title: data.certificate.title,
          text: shareText,
        })
        return
      } catch {
        // Fallback to clipboard
      }
    }
    try {
      await navigator.clipboard.writeText(shareText)
      setCopiedCert(true)
      showToast('Certificate credential copied to clipboard.')
      if (copyTimerRef.current !== null) {
        window.clearTimeout(copyTimerRef.current)
      }
      copyTimerRef.current = window.setTimeout(() => {
        setCopiedCert(false)
        copyTimerRef.current = null
      }, 2000)
    } catch {
      showToast('Clipboard access unavailable.', 'error')
    }
  }

  if (loading) return <DashboardSkeleton />
  if (error || !data) {
    return (
      <ErrorStateCard
        title="Unable to load achievements"
        message={error || 'Achievements data unavailable.'}
        onRetry={() => void loadAchievements()}
      />
    )
  }

  const nextPct = Math.round((data.next_up.progress || 0) * 100)

  return (
    <div className="space-y-6">
      <header className="print-hide rounded-2xl border border-slate-200 bg-white p-6">
        <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-amber-600 uppercase">
          <Trophy className="h-3.5 w-3.5" />
          <span>Your Well-Earned Wins</span>
        </span>
        <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">Achievements &amp; Certificates</h1>

        <div className="mt-5 grid gap-4 sm:grid-cols-2">
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="text-xs font-semibold text-slate-500">Badges Earned</div>
            <div className="mt-1 text-2xl font-extrabold text-[#0F172A]">
              {data.badges_earned_count}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="text-xs font-semibold text-slate-500">Certificates Unlocked</div>
            <div className="mt-1 text-2xl font-extrabold text-[#2563EB]">
              {data.certificates_unlocked_count}
            </div>
          </div>
        </div>
      </header>

      {/* Badges Grid */}
      <section className="print-hide space-y-3">
        <h2 className="text-base font-bold text-[#0F172A]">Earned Badges</h2>
        {data.badges.length > 0 ? (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {data.badges.map((badge) => (
              <div
                key={badge.id}
                className="flex items-start gap-3.5 rounded-2xl border border-slate-200 bg-white p-5"
              >
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-amber-50 text-amber-600">
                  <Award className="h-5 w-5" />
                </div>
                <div>
                  <h3 className="text-sm font-bold text-[#0F172A]">{badge.title}</h3>
                  <p className="text-xs text-slate-600">{badge.subtitle}</p>
                  <p className="mt-1 text-[11px] font-medium text-slate-400">{badge.earned_date}</p>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <EmptyStateCard
            title="No badges earned yet"
            description="Complete lessons and quizzes to unlock your first badge."
          />
        )}
      </section>

      {/* Certificate Card */}
      <section className="rounded-3xl border-2 border-blue-200 bg-gradient-to-br from-white via-blue-50/40 to-violet-50/60 p-6 sm:p-8">
        <span className="text-[11px] font-bold tracking-widest text-[#2563EB] uppercase">
          {data.certificate.title}
        </span>
        <h2 className="mt-3 text-2xl font-extrabold text-[#0F172A]">
          {profile?.full_name || data.certificate.recipient_name}
        </h2>
        <p className="mt-1 text-sm text-slate-600">
          Successfully completed <strong className="text-[#0F172A]">{data.certificate.course_name}</strong>
        </p>
        <p className="mt-2 font-mono text-xs font-semibold text-slate-500">
          {data.certificate.credential_id}
        </p>

        <div className="mt-6 flex flex-wrap gap-3 print:hidden">
          <button
            type="button"
            onClick={handlePrintPdf}
            className="inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-4 py-2.5 text-xs font-bold text-white hover:bg-blue-700"
          >
            <Download className="h-4 w-4" />
            <span>Print / Save PDF</span>
          </button>
          <button
            type="button"
            onClick={() => void handleShare()}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-xs font-bold text-[#0F172A] hover:bg-slate-50"
          >
            {copiedCert ? (
              <Check className="h-4 w-4 text-emerald-600" />
            ) : (
              <Share2 className="h-4 w-4" />
            )}
            <span>{copiedCert ? 'Credential Copied' : 'Share Credential'}</span>
          </button>
        </div>
      </section>

      {/* Next Up Banner */}
      <section className="rounded-2xl border border-violet-200 bg-violet-50/70 p-5">
        <div className="flex items-center gap-2 text-xs font-bold text-[#7C3AED]">
          <Sparkles className="h-4 w-4" />
          <span>{data.next_up.title}</span>
        </div>
        <p className="mt-1 text-xs text-slate-600">{data.next_up.subtitle}</p>
        <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-violet-200">
          <div
            style={{ width: `${Math.min(100, Math.max(0, nextPct))}%` }}
            className="h-full rounded-full bg-[#7C3AED]"
          />
        </div>
      </section>
    </div>
  )
}
