import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  Award,
  Bell,
  Camera,
  ChevronRight,
  Clock,
  Compass,
  Edit3,
  HelpCircle,
  Lock,
  LogOut,
  Settings,
  ShieldCheck,
  Sparkles,
  Target,
  TrendingUp,
} from 'lucide-react'
import { ConfirmDialog, DashboardSkeleton, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { achievementsService, profileService, type AchievementsResponse } from '@/services'
import type { UserProfile } from '@/types'
import { extractErrorMessage, getUserInitials, resolveBackendUrl } from '@/utils'

export function ProfilePage() {
  const { session, profile: authProfile, updateProfileData, signOut } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [profile, setProfile] = useState<UserProfile | null>(authProfile)
  const [achievements, setAchievements] = useState<AchievementsResponse | null>(null)
  const [loading, setLoading] = useState(!authProfile)
  const [error, setError] = useState<string | null>(null)
  const [reminderSaving, setReminderSaving] = useState(false)
  const [reminderNotice, setReminderNotice] = useState<string | null>(null)
  const [showAccessibilityModal, setShowAccessibilityModal] = useState(false)
  const [showPrivacyModal, setShowPrivacyModal] = useState(false)
  const [showSignOutConfirm, setShowSignOutConfirm] = useState(false)
  const [signingOut, setSigningOut] = useState(false)

  useEffect(() => {
    if (userId <= 0) return
    let active = true

    Promise.all([
      profileService.getProfile(userId),
      achievementsService.getAchievements(userId).catch(() => null),
    ])
      .then(([freshProfile, achievementsData]) => {
        if (!active) return
        setProfile(freshProfile)
        updateProfileData(freshProfile)
        setAchievements(achievementsData)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Unable to load profile details.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [userId, updateProfileData])

  const retryLoad = async () => {
    if (userId <= 0) return
    setLoading(true)
    setError(null)
    try {
      const [freshProfile, achievementsData] = await Promise.all([
        profileService.getProfile(userId),
        achievementsService.getAchievements(userId).catch(() => null),
      ])
      setProfile(freshProfile)
      updateProfileData(freshProfile)
      setAchievements(achievementsData)
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load profile details.'))
    } finally {
      setLoading(false)
    }
  }

  const handleToggleReminders = async () => {
    if (!profile || reminderSaving) return
    const nextValue = !profile.learning_reminders
    const optimistic: UserProfile = { ...profile, learning_reminders: nextValue }
    setProfile(optimistic)
    setReminderSaving(true)
    setReminderNotice(null)

    try {
      const saved = await profileService.updateProfile(optimistic)
      setProfile(saved)
      updateProfileData(saved)
      const msg = nextValue ? 'Learning reminders enabled.' : 'Learning reminders paused.'
      setReminderNotice(msg)
      showToast(msg, 'info')
    } catch (err) {
      setProfile(profile)
      const errMsg = extractErrorMessage(err, 'Could not update reminder preference.')
      setReminderNotice(errMsg)
      showToast(errMsg, 'error')
    } finally {
      setReminderSaving(false)
    }
  }

  const handleConfirmSignOut = async () => {
    setSigningOut(true)
    try {
      await signOut()
      navigate(ROUTE_PATHS.SIGN_IN, { replace: true })
    } finally {
      setSigningOut(false)
    }
  }

  if (loading && !profile) {
    return <DashboardSkeleton />
  }

  if (error && !profile) {
    return <ErrorStateCard title="Profile unavailable" message={error} onRetry={retryLoad} />
  }

  const displayName = profile?.full_name || session?.name || 'LearnAI Student'
  const displayEmail = profile?.email || session?.email || ''
  const avatarUrl = resolveBackendUrl(profile?.profile_photo)
  const interestsList = (profile?.interests || '')
    .split(/[·,]/)
    .map((item) => item.trim())
    .filter(Boolean)

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      {/* Header Banner Card */}
      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <Link
              to={ROUTE_PATHS.PROFILE_PHOTO}
              className="group relative shrink-0"
              title="Change profile picture"
            >
              {avatarUrl ? (
                <img
                  src={avatarUrl}
                  alt={displayName}
                  className="h-20 w-20 rounded-full border-2 border-blue-100 object-cover"
                />
              ) : (
                <div className="flex h-20 w-20 items-center justify-center rounded-full bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-xl font-bold text-white">
                  {getUserInitials(displayName)}
                </div>
              )}
              <span className="absolute right-0 bottom-0 flex h-7 w-7 items-center justify-center rounded-full border-2 border-white bg-[#2563EB] text-white shadow-sm transition group-hover:bg-blue-700">
                <Camera className="h-3.5 w-3.5" />
              </span>
            </Link>

            <div className="min-w-0">
              <h1 className="truncate text-xl font-bold text-[#0F172A]">{displayName}</h1>
              <p className="mt-0.5 truncate text-sm text-slate-500">{displayEmail}</p>
              <p className="mt-1 text-xs font-medium text-slate-600">
                {profile?.profile_description || 'Active LearnAI Student'}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <Link
              to={ROUTE_PATHS.PROFILE_PHOTO}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50"
            >
              <Camera className="h-3.5 w-3.5" />
              <span>Photo</span>
            </Link>
            <Link
              to={ROUTE_PATHS.PROFILE_EDIT}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white hover:bg-blue-700"
            >
              <Edit3 className="h-3.5 w-3.5" />
              <span>Edit Profile</span>
            </Link>
          </div>
        </div>
      </section>

      {/* Achievement Spotlight Banner */}
      <Link
        to={ROUTE_PATHS.ACHIEVEMENTS}
        className="flex flex-col gap-3 rounded-2xl bg-gradient-to-r from-[#2563EB] to-[#7C3AED] p-5 text-white transition hover:opacity-95 sm:flex-row sm:items-center sm:justify-between"
      >
        <div className="flex items-center gap-4">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-white/15">
            <Award className="h-6 w-6 text-white" />
          </div>
          <div>
            <div className="text-[11px] font-bold tracking-wider text-blue-100 uppercase">
              Learning Milestone
            </div>
            <div className="text-base font-bold">
              {achievements
                ? `${achievements.badges_earned_count} of ${achievements.badges.length} Badges Earned`
                : 'View Certificates & Badges'}
            </div>
            <p className="text-xs text-blue-100">
              {achievements?.next_up?.subtitle ||
                achievements?.next_up?.title ||
                'Track your certificates, skills, and completed modules.'}
            </p>
          </div>
        </div>
        <span className="inline-flex items-center gap-1 text-xs font-bold text-white">
          <span>Open Achievements</span>
          <ChevronRight className="h-4 w-4" />
        </span>
      </Link>

      {/* Learning Preferences Summary */}
      <section className="rounded-2xl border border-slate-200 bg-white p-6">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-bold text-[#0F172A]">Learning Profile &amp; Goals</h2>
          <Link
            to={ROUTE_PATHS.PROFILE_EDIT}
            className="text-xs font-bold text-[#2563EB] hover:underline"
          >
            Update Preferences
          </Link>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="rounded-xl bg-slate-50 p-4">
            <div className="flex items-center gap-2 text-xs font-bold text-slate-500">
              <Target className="h-4 w-4 text-[#2563EB]" />
              <span>Career &amp; Learning Goal</span>
            </div>
            <p className="mt-1.5 text-sm font-semibold text-[#0F172A]">
              {profile?.learning_goals || 'No learning goal saved yet'}
            </p>
          </div>

          <div className="rounded-xl bg-slate-50 p-4">
            <div className="flex items-center gap-2 text-xs font-bold text-slate-500">
              <Clock className="h-4 w-4 text-[#7C3AED]" />
              <span>Weekly Study Commitment</span>
            </div>
            <p className="mt-1.5 text-sm font-semibold text-[#0F172A]">
              {profile?.weekly_commitment || '4 hours / week'}
            </p>
          </div>
        </div>

        <div className="mt-4 rounded-xl bg-slate-50 p-4">
          <div className="flex items-center gap-2 text-xs font-bold text-slate-500">
            <Sparkles className="h-4 w-4 text-[#2563EB]" />
            <span>Personalization &amp; Interests</span>
          </div>
          <p className="mt-1.5 text-xs font-medium text-slate-700">
            {profile?.personalization_settings || 'Level: Beginner, AI Recommendations: ON'}
          </p>
          {interestsList.length > 0 && (
            <div className="mt-2.5 flex flex-wrap gap-2">
              {interestsList.map((interest) => (
                <span
                  key={interest}
                  className="rounded-full border border-blue-200 bg-blue-50 px-3 py-1 text-xs font-semibold text-[#2563EB]"
                >
                  {interest}
                </span>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Growth & Account Shortcuts */}
      <section className="grid gap-4 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="mb-3 text-xs font-bold tracking-wider text-slate-400 uppercase">
            Growth &amp; Pathways
          </h2>
          <div className="divide-y divide-slate-100">
            <Link
              to={ROUTE_PATHS.LEARNING_PATH}
              className="flex items-center justify-between py-3 text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <Compass className="h-4 w-4 text-[#2563EB]" />
                <span>Personalized Learning Path</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </Link>
            <Link
              to={ROUTE_PATHS.SKILLS}
              className="flex items-center justify-between py-3 text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <TrendingUp className="h-4 w-4 text-[#7C3AED]" />
                <span>Skill Progress &amp; Assessments</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </Link>
            <Link
              to={ROUTE_PATHS.SETTINGS}
              className="flex items-center justify-between py-3 text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <Settings className="h-4 w-4 text-slate-600" />
                <span>App Settings &amp; Preferences</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </Link>
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5">
          <h2 className="mb-3 text-xs font-bold tracking-wider text-slate-400 uppercase">
            Preferences &amp; Support
          </h2>

          <div className="flex items-center justify-between border-b border-slate-100 py-3">
            <div className="flex items-center gap-3">
              <Bell className="h-4 w-4 text-[#2563EB]" />
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">Learning Reminders</div>
                <div className="text-xs text-slate-500">Sync study reminder status with your profile</div>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={Boolean(profile?.learning_reminders)}
              disabled={reminderSaving || !profile}
              onClick={handleToggleReminders}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                profile?.learning_reminders ? 'bg-[#2563EB]' : 'bg-slate-200'
              } disabled:opacity-60`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  profile?.learning_reminders ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>
          {reminderNotice && (
            <p className="mt-2 text-xs font-medium text-[#2563EB]">{reminderNotice}</p>
          )}

          <div className="divide-y divide-slate-100">
            <Link
              to={ROUTE_PATHS.HELP}
              className="flex items-center justify-between py-3 text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <HelpCircle className="h-4 w-4 text-slate-600" />
                <span>Help &amp; Support</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </Link>
            <button
              type="button"
              onClick={() => setShowAccessibilityModal(true)}
              className="flex w-full items-center justify-between py-3 text-left text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <ShieldCheck className="h-4 w-4 text-slate-600" />
                <span>Accessibility &amp; Display</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </button>
            <button
              type="button"
              onClick={() => setShowPrivacyModal(true)}
              className="flex w-full items-center justify-between py-3 text-left text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
            >
              <span className="flex items-center gap-3">
                <Lock className="h-4 w-4 text-slate-600" />
                <span>Privacy &amp; Data</span>
              </span>
              <ChevronRight className="h-4 w-4 text-slate-400" />
            </button>
          </div>
        </div>
      </section>

      {/* Sign Out Button */}
      <section className="rounded-2xl border border-red-200 bg-white p-5">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-sm font-bold text-[#0F172A]">Account Session</h3>
            <p className="text-xs text-slate-500">
              Signing out ends your active session token on this browser.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowSignOutConfirm(true)}
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-bold text-red-600 hover:bg-red-100"
          >
            <LogOut className="h-4 w-4" />
            <span>Sign Out</span>
          </button>
        </div>
      </section>

      {/* Accessibility Modal */}
      {showAccessibilityModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#0F172A]">Accessibility Features</h3>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              LearnAI Web includes synchronized video playback speeds (0.75x to 2x), interactive
              searchable transcripts, high-contrast keyboard-focusable controls, and responsive
              typography across desktop and mobile viewports.
            </p>
            <div className="mt-5 flex justify-end">
              <button
                type="button"
                onClick={() => setShowAccessibilityModal(false)}
                className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Privacy Modal */}
      {showPrivacyModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#0F172A]">Privacy &amp; Data Protection</h3>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              Your learning records, notes, quiz scores, and profile settings are stored in your
              LearnAI MySQL account and used solely to personalize recommendations and track
              progress across Android and Web.
            </p>
            <div className="mt-5 flex justify-end">
              <button
                type="button"
                onClick={() => setShowPrivacyModal(false)}
                className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
              >
                Got It
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Sign Out Confirmation Modal */}
      <ConfirmDialog
        open={showSignOutConfirm}
        title="Sign out of LearnAI?"
        description="You will need to sign back in to access your courses, notes, and study planner."
        confirmLabel="Sign Out"
        pending={signingOut}
        onConfirm={() => void handleConfirmSignOut()}
        onCancel={() => setShowSignOutConfirm(false)}
      />
    </div>
  )
}
