import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  Bell,
  ChevronRight,
  Flame,
  HelpCircle,
  Info,
  Lock,
  LogOut,
  Sparkles,
  User,
  Wifi,
} from 'lucide-react'
import { ConfirmDialog } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { profileService } from '@/services'
import type { UserProfile } from '@/types'
import { extractErrorMessage, getUserInitials, resolveBackendUrl } from '@/utils'

const LOCAL_PREFS_KEY = 'learnai_web_settings_prefs'

interface LocalSettingsPrefs {
  offlinePreloading: boolean
  streakAlerts: boolean
}

function readLocalPrefs(): LocalSettingsPrefs {
  try {
    const raw = localStorage.getItem(LOCAL_PREFS_KEY)
    if (!raw) return { offlinePreloading: false, streakAlerts: true }
    const parsed = JSON.parse(raw) as Partial<LocalSettingsPrefs>
    return {
      offlinePreloading: Boolean(parsed.offlinePreloading),
      streakAlerts: parsed.streakAlerts ?? true,
    }
  } catch {
    return { offlinePreloading: false, streakAlerts: true }
  }
}

export function SettingsPage() {
  const { session, profile: authProfile, updateProfileData, signOut } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [profile, setProfile] = useState<UserProfile | null>(authProfile)
  const [localPrefs, setLocalPrefs] = useState<LocalSettingsPrefs>(() => readLocalPrefs())
  const [savingKey, setSavingKey] = useState<string | null>(null)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [modalView, setModalView] = useState<'privacy' | 'about' | 'signout' | null>(null)
  const [signingOut, setSigningOut] = useState(false)

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    profileService
      .getProfile(userId)
      .then((fresh) => {
        if (!active) return
        setProfile(fresh)
        updateProfileData(fresh)
      })
      .catch(() => {
        // Retain authProfile fallback silently
      })
    return () => {
      active = false
    }
  }, [userId, updateProfileData])

  const aiEnabled = !(profile?.personalization_settings || '')
    .toLowerCase()
    .includes('ai recommendations: off')

  const persistProfileUpdate = async (next: UserProfile, key: string, confirmation: string) => {
    setSavingKey(key)
    setStatusMessage(null)
    try {
      const saved = await profileService.updateProfile(next)
      setProfile(saved)
      updateProfileData(saved)
      setStatusMessage(confirmation)
      showToast(confirmation, 'info')
    } catch (err) {
      const errMsg = extractErrorMessage(err, 'Failed to update setting.')
      setStatusMessage(errMsg)
      showToast(errMsg, 'error')
    } finally {
      setSavingKey(null)
    }
  }

  const handleToggleAi = () => {
    if (!profile) return
    const currentSettings = profile.personalization_settings || 'Level: Beginner, AI Recommendations: ON'
    const levelMatch = currentSettings.match(/Level:\s*(Beginner|Intermediate|Advanced)/i)
    const level = levelMatch ? levelMatch[1] : 'Beginner'
    const nextSettings = `Level: ${level}, AI Recommendations: ${aiEnabled ? 'OFF' : 'ON'}`
    void persistProfileUpdate(
      { ...profile, personalization_settings: nextSettings },
      'ai',
      `AI Recommendations ${aiEnabled ? 'disabled' : 'enabled'}.`,
    )
  }

  const handleToggleReminders = () => {
    if (!profile) return
    const nextVal = !profile.learning_reminders
    void persistProfileUpdate(
      { ...profile, learning_reminders: nextVal },
      'reminders',
      `Daily learning reminders ${nextVal ? 'enabled' : 'paused'}.`,
    )
  }

  const handleToggleLocalPref = (key: keyof LocalSettingsPrefs) => {
    setLocalPrefs((prev) => {
      const next = { ...prev, [key]: !prev[key] }
      try {
        localStorage.setItem(LOCAL_PREFS_KEY, JSON.stringify(next))
      } catch {
        // Ignore storage failure
      }
      return next
    })
  }

  const handleSignOut = async () => {
    setSigningOut(true)
    try {
      await signOut()
      navigate(ROUTE_PATHS.SIGN_IN, { replace: true })
    } finally {
      setSigningOut(false)
    }
  }

  const displayName = profile?.full_name || session?.name || 'LearnAI Student'
  const displayEmail = profile?.email || session?.email || ''
  const avatarUrl = resolveBackendUrl(profile?.profile_photo)

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-[#0F172A]">Settings</h1>
        <p className="mt-1 text-sm text-slate-500">
          Manage your LearnAI account preferences, notifications, and AI recommendations.
        </p>
      </div>

      {/* Account Overview */}
      <section className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-5">
        <div className="flex items-center gap-4">
          {avatarUrl ? (
            <img
              src={avatarUrl}
              alt={displayName}
              className="h-12 w-12 rounded-full object-cover"
            />
          ) : (
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-sm font-bold text-white">
              {getUserInitials(displayName)}
            </div>
          )}
          <div>
            <div className="text-sm font-bold text-[#0F172A]">{displayName}</div>
            <div className="text-xs text-slate-500">{displayEmail}</div>
          </div>
        </div>
        <Link
          to={ROUTE_PATHS.PROFILE_EDIT}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50"
        >
          <User className="h-3.5 w-3.5" />
          <span>Edit Account</span>
        </Link>
      </section>

      {statusMessage && (
        <div className="rounded-xl border border-blue-200 bg-blue-50 px-4 py-2.5 text-xs font-semibold text-[#2563EB]">
          {statusMessage}
        </div>
      )}

      {/* Synced Preferences */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="mb-3 text-xs font-bold tracking-wider text-slate-400 uppercase">
          Learning &amp; Notifications (Synced)
        </h2>

        <div className="divide-y divide-slate-100">
          <div className="flex items-center justify-between py-3.5">
            <div className="flex items-center gap-3">
              <Sparkles className="h-4 w-4 text-[#2563EB]" />
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">AI Recommendations</div>
                <div className="text-xs text-slate-500">
                  Personalize course ranking using your skills and goals
                </div>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={aiEnabled}
              disabled={!profile || savingKey === 'ai'}
              onClick={handleToggleAi}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                aiEnabled ? 'bg-[#2563EB]' : 'bg-slate-200'
              } disabled:opacity-60`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  aiEnabled ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <div className="flex items-center justify-between py-3.5">
            <div className="flex items-center gap-3">
              <Bell className="h-4 w-4 text-[#7C3AED]" />
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">Daily Learning Reminders</div>
                <div className="text-xs text-slate-500">
                  Sync scheduled study reminder flag across devices
                </div>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={Boolean(profile?.learning_reminders)}
              disabled={!profile || savingKey === 'reminders'}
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
        </div>
      </section>

      {/* Browser Device Preferences */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="mb-3 text-xs font-bold tracking-wider text-slate-400 uppercase">
          Browser Preferences
        </h2>
        <div className="divide-y divide-slate-100">
          <div className="flex items-center justify-between py-3.5">
            <div className="flex items-center gap-3">
              <Wifi className="h-4 w-4 text-slate-600" />
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">Lesson Media Preloading</div>
                <div className="text-xs text-slate-500">
                  Prefetch next lesson metadata on Wi-Fi connections
                </div>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={localPrefs.offlinePreloading}
              onClick={() => handleToggleLocalPref('offlinePreloading')}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                localPrefs.offlinePreloading ? 'bg-[#2563EB]' : 'bg-slate-200'
              }`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  localPrefs.offlinePreloading ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <div className="flex items-center justify-between py-3.5">
            <div className="flex items-center gap-3">
              <Flame className="h-4 w-4 text-amber-500" />
              <div>
                <div className="text-sm font-semibold text-[#0F172A]">Study Streak Highlights</div>
                <div className="text-xs text-slate-500">
                  Display streak milestones in notifications and workspace
                </div>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={localPrefs.streakAlerts}
              onClick={() => handleToggleLocalPref('streakAlerts')}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                localPrefs.streakAlerts ? 'bg-[#2563EB]' : 'bg-slate-200'
              }`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  localPrefs.streakAlerts ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>
        </div>
      </section>

      {/* Support & Info */}
      <section className="rounded-2xl border border-slate-200 bg-white p-5">
        <h2 className="mb-3 text-xs font-bold tracking-wider text-slate-400 uppercase">
          Support &amp; About
        </h2>
        <div className="divide-y divide-slate-100">
          <Link
            to={ROUTE_PATHS.HELP}
            className="flex items-center justify-between py-3 text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
          >
            <span className="flex items-center gap-3">
              <HelpCircle className="h-4 w-4 text-slate-600" />
              <span>Help Center &amp; FAQs</span>
            </span>
            <ChevronRight className="h-4 w-4 text-slate-400" />
          </Link>
          <button
            type="button"
            onClick={() => setModalView('privacy')}
            className="flex w-full items-center justify-between py-3 text-left text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
          >
            <span className="flex items-center gap-3">
              <Lock className="h-4 w-4 text-slate-600" />
              <span>Privacy Policy</span>
            </span>
            <ChevronRight className="h-4 w-4 text-slate-400" />
          </button>
          <button
            type="button"
            onClick={() => setModalView('about')}
            className="flex w-full items-center justify-between py-3 text-left text-sm font-semibold text-[#0F172A] hover:text-[#2563EB]"
          >
            <span className="flex items-center gap-3">
              <Info className="h-4 w-4 text-slate-600" />
              <span>About LearnAI Web</span>
            </span>
            <ChevronRight className="h-4 w-4 text-slate-400" />
          </button>
        </div>

        <button
          type="button"
          onClick={() => setModalView('signout')}
          className="mt-4 flex w-full items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-bold text-red-600 hover:bg-red-100"
        >
          <LogOut className="h-4 w-4" />
          <span>Sign Out</span>
        </button>
      </section>

      {modalView === 'privacy' && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#0F172A]">Privacy Policy</h3>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              LearnAI stores only your learner profile, enrollments, lesson notes, quiz attempts,
              and study sessions in the configured PHP/MySQL backend. We never share personal data
              with third-party advertisers.
            </p>
            <div className="mt-5 flex justify-end">
              <button
                type="button"
                onClick={() => setModalView(null)}
                className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {modalView === 'about' && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#0F172A]">About LearnAI Web</h3>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">
              LearnAI Web v1.0 — AI-powered personalized e-learning companion built with React,
              TypeScript, and Tailwind CSS, sharing real-time data with LearnAI Android via the PHP
              &amp; MySQL backend.
            </p>
            <div className="mt-5 flex justify-end">
              <button
                type="button"
                onClick={() => setModalView(null)}
                className="rounded-xl bg-[#2563EB] px-4 py-2 text-xs font-bold text-white"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={modalView === 'signout'}
        title="Sign out of LearnAI?"
        description="Are you sure you want to end your current session?"
        confirmLabel="Sign Out"
        pending={signingOut}
        onConfirm={() => void handleSignOut()}
        onCancel={() => setModalView(null)}
      />
    </div>
  )
}
