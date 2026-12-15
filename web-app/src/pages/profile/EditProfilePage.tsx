import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, CheckCircle2, Loader2, Save } from 'lucide-react'
import { ConfirmDialog, DashboardSkeleton, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { profileService } from '@/services'
import type { UserProfile } from '@/types'
import { extractErrorMessage, isValidEmail } from '@/utils'

const INTEREST_OPTIONS = [
  'Artificial Intelligence',
  'Machine Learning',
  'Web Development',
  'App Development',
  'UI/UX Design',
  'Data Science',
  'Programming',
] as const

const WEEKLY_COMMITMENT_OPTIONS = [
  '2 hours / week',
  '4 hours / week',
  '6 hours / week',
  '8 hours / week',
  '10 hours / week',
] as const

const SKILL_LEVELS = ['Beginner', 'Intermediate', 'Advanced'] as const

function parsePersonalization(raw: string): {
  level: (typeof SKILL_LEVELS)[number]
  aiRecommendations: boolean
} {
  const matchedLevel =
    SKILL_LEVELS.find((lvl) => raw.toLowerCase().includes(lvl.toLowerCase())) ?? 'Beginner'
  const aiOff = raw.toLowerCase().includes('ai recommendations: off')
  return {
    level: matchedLevel,
    aiRecommendations: !aiOff,
  }
}

export function EditProfilePage() {
  const { session, profile: authProfile, updateProfileData } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const userId = session?.userId ?? 0

  const [loadedProfile, setLoadedProfile] = useState<UserProfile | null>(authProfile)
  const [loading, setLoading] = useState(!authProfile)
  const [loadError, setLoadError] = useState<string | null>(null)

  const initialParsed = parsePersonalization(authProfile?.personalization_settings || '')

  const [fullName, setFullName] = useState(authProfile?.full_name || session?.name || '')
  const [email, setEmail] = useState(authProfile?.email || session?.email || '')
  const [description, setDescription] = useState(authProfile?.profile_description || '')
  const [learningGoals, setLearningGoals] = useState(authProfile?.learning_goals || '')
  const [selectedInterests, setSelectedInterests] = useState<string[]>(() =>
    (authProfile?.interests || '')
      .split(/[·,]/)
      .map((item) => item.trim())
      .filter(Boolean),
  )
  const [weeklyCommitment, setWeeklyCommitment] = useState(
    authProfile?.weekly_commitment || '4 hours / week',
  )
  const [skillLevel, setSkillLevel] = useState<(typeof SKILL_LEVELS)[number]>(initialParsed.level)
  const [aiRecommendations, setAiRecommendations] = useState(initialParsed.aiRecommendations)
  const [learningReminders, setLearningReminders] = useState(
    authProfile?.learning_reminders ?? true,
  )

  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState<string | null>(null)
  const [saveSuccess, setSaveSuccess] = useState(false)
  const [isDirty, setIsDirty] = useState(false)
  const [showLeavePrompt, setShowLeavePrompt] = useState(false)

  const applyLoadedProfile = (data: UserProfile) => {
    setLoadedProfile(data)
    setFullName(data.full_name)
    setEmail(data.email)
    setDescription(data.profile_description)
    setLearningGoals(data.learning_goals)
    setSelectedInterests(
      (data.interests || '')
        .split(/[·,]/)
        .map((item) => item.trim())
        .filter(Boolean),
    )
    setWeeklyCommitment(data.weekly_commitment || '4 hours / week')
    const parsed = parsePersonalization(data.personalization_settings || '')
    setSkillLevel(parsed.level)
    setAiRecommendations(parsed.aiRecommendations)
    setLearningReminders(data.learning_reminders)
    setIsDirty(false)
  }

  useEffect(() => {
    if (userId <= 0) return
    let active = true

    profileService
      .getProfile(userId)
      .then((fresh) => {
        if (!active) return
        applyLoadedProfile(fresh)
        updateProfileData(fresh)
        setLoadError(null)
      })
      .catch((err) => {
        if (!active) return
        setLoadError(extractErrorMessage(err, 'Failed to load profile for editing.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [userId, updateProfileData])

  const toggleInterest = (interest: string) => {
    setIsDirty(true)
    setSaveSuccess(false)
    setSelectedInterests((prev) =>
      prev.includes(interest) ? prev.filter((item) => item !== interest) : [...prev, interest],
    )
  }

  const handleBack = () => {
    if (isDirty) {
      setShowLeavePrompt(true)
    } else {
      navigate(ROUTE_PATHS.PROFILE)
    }
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setSaveError(null)
    setSaveSuccess(false)

    const trimmedName = fullName.trim()
    const trimmedEmail = email.trim()

    if (!trimmedName) {
      setSaveError('Full name is required.')
      return
    }
    if (!isValidEmail(trimmedEmail)) {
      setSaveError('Please enter a valid email address.')
      return
    }

    setSaving(true)
    try {
      const updated = await profileService.updateProfile({
        user_id: userId,
        full_name: trimmedName,
        email: trimmedEmail,
        profile_description: description.trim() || 'Active LearnAI Student',
        learning_goals: learningGoals.trim(),
        interests: selectedInterests.join(' · '),
        weekly_commitment: weeklyCommitment,
        personalization_settings: `Level: ${skillLevel}, AI Recommendations: ${aiRecommendations ? 'ON' : 'OFF'}`,
        learning_reminders: learningReminders,
        profile_photo: loadedProfile?.profile_photo ?? authProfile?.profile_photo ?? '',
      })
      setLoadedProfile(updated)
      updateProfileData(updated)
      setIsDirty(false)
      setSaveSuccess(true)
      showToast('Profile saved successfully!')
    } catch (err) {
      setSaveError(extractErrorMessage(err, 'Unable to save profile changes.'))
    } finally {
      setSaving(false)
    }
  }

  if (loading && !loadedProfile) {
    return <DashboardSkeleton />
  }

  if (loadError && !loadedProfile) {
    return (
      <ErrorStateCard
        title="Unable to edit profile"
        message={loadError}
        onRetry={() => navigate(ROUTE_PATHS.PROFILE)}
      />
    )
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div className="flex items-center justify-between">
        <button
          type="button"
          onClick={handleBack}
          className="inline-flex items-center gap-1.5 text-xs font-bold text-slate-600 hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back to Profile</span>
        </button>
        <Link
          to={ROUTE_PATHS.PROFILE_PHOTO}
          className="text-xs font-bold text-[#2563EB] hover:underline"
        >
          Change Profile Picture
        </Link>
      </div>

      <form
        onSubmit={handleSubmit}
        className="space-y-6 rounded-2xl border border-slate-200 bg-white p-6"
      >
        <div>
          <h1 className="text-xl font-bold text-[#0F172A]">Edit Profile</h1>
          <p className="mt-1 text-sm text-slate-500">
            Keep your contact information, career goals, and AI personalization preferences up to
            date.
          </p>
        </div>

        {saveError && (
          <div className="flex items-start gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{saveError}</span>
          </div>
        )}

        {saveSuccess && (
          <div className="flex items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2.5 text-xs font-semibold text-emerald-700">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>Profile updated and synced with your LearnAI account.</span>
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="fullName" className="mb-1.5 block text-xs font-bold text-slate-700">
              Full Name
            </label>
            <input
              id="fullName"
              type="text"
              value={fullName}
              onChange={(e) => {
                setFullName(e.target.value)
                setIsDirty(true)
              }}
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:ring-2 focus:ring-blue-100"
              placeholder="Your full name"
            />
          </div>

          <div>
            <label htmlFor="email" className="mb-1.5 block text-xs font-bold text-slate-700">
              Email Address
            </label>
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value)
                setIsDirty(true)
              }}
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:ring-2 focus:ring-blue-100"
              placeholder="you@example.com"
            />
          </div>
        </div>

        <div>
          <label htmlFor="description" className="mb-1.5 block text-xs font-bold text-slate-700">
            Role / Bio Description
          </label>
          <input
            id="description"
            type="text"
            value={description}
            onChange={(e) => {
              setDescription(e.target.value)
              setIsDirty(true)
            }}
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:ring-2 focus:ring-blue-100"
            placeholder="e.g., Aspiring AI Engineer & Computer Science Student"
          />
        </div>

        <div>
          <label htmlFor="learningGoals" className="mb-1.5 block text-xs font-bold text-slate-700">
            Learning Goals
          </label>
          <textarea
            id="learningGoals"
            rows={2}
            value={learningGoals}
            onChange={(e) => {
              setLearningGoals(e.target.value)
              setIsDirty(true)
            }}
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB] focus:ring-2 focus:ring-blue-100"
            placeholder="What career or learning milestone are you working toward?"
          />
        </div>

        {/* Interests Chips */}
        <div>
          <div className="mb-2 text-xs font-bold text-slate-700">Topics of Interest</div>
          <div className="flex flex-wrap gap-2">
            {INTEREST_OPTIONS.map((interest) => {
              const selected = selectedInterests.includes(interest)
              return (
                <button
                  key={interest}
                  type="button"
                  onClick={() => toggleInterest(interest)}
                  className={`rounded-full border px-3.5 py-1.5 text-xs font-semibold transition ${
                    selected
                      ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  {interest}
                </button>
              )
            })}
          </div>
        </div>

        {/* Weekly Commitment & Skill Level */}
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label
              htmlFor="weeklyCommitment"
              className="mb-1.5 block text-xs font-bold text-slate-700"
            >
              Weekly Commitment
            </label>
            <select
              id="weeklyCommitment"
              value={weeklyCommitment}
              onChange={(e) => {
                setWeeklyCommitment(e.target.value)
                setIsDirty(true)
              }}
              className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-[#0F172A] outline-none focus:border-[#2563EB]"
            >
              {WEEKLY_COMMITMENT_OPTIONS.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </select>
          </div>

          <div>
            <div className="mb-1.5 text-xs font-bold text-slate-700">Experience Level</div>
            <div className="grid grid-cols-3 gap-2">
              {SKILL_LEVELS.map((lvl) => (
                <button
                  key={lvl}
                  type="button"
                  onClick={() => {
                    setSkillLevel(lvl)
                    setIsDirty(true)
                  }}
                  className={`rounded-xl border px-2 py-2.5 text-xs font-bold transition ${
                    skillLevel === lvl
                      ? 'border-[#2563EB] bg-[#2563EB] text-white'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  {lvl}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Switches */}
        <div className="space-y-3 rounded-xl bg-slate-50 p-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="text-sm font-semibold text-[#0F172A]">AI Recommendations</div>
              <div className="text-xs text-slate-500">
                Use your profile level &amp; goals to rank suggested courses
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={aiRecommendations}
              onClick={() => {
                setAiRecommendations((v) => !v)
                setIsDirty(true)
              }}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                aiRecommendations ? 'bg-[#2563EB]' : 'bg-slate-300'
              }`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  aiRecommendations ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>

          <div className="flex items-center justify-between border-t border-slate-200 pt-3">
            <div>
              <div className="text-sm font-semibold text-[#0F172A]">Learning Reminders</div>
              <div className="text-xs text-slate-500">
                Receive scheduled study alerts and weekly goal notifications
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={learningReminders}
              onClick={() => {
                setLearningReminders((v) => !v)
                setIsDirty(true)
              }}
              className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors ${
                learningReminders ? 'bg-[#2563EB]' : 'bg-slate-300'
              }`}
            >
              <span
                className={`inline-block h-5 w-5 transform rounded-full bg-white shadow transition ${
                  learningReminders ? 'translate-x-5' : 'translate-x-0'
                }`}
              />
            </button>
          </div>
        </div>

        <div className="flex items-center justify-end gap-3 pt-2">
          <button
            type="button"
            onClick={handleBack}
            className="rounded-xl border border-slate-200 px-4 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center gap-2 rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white hover:bg-blue-700 disabled:opacity-60"
          >
            {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            <span>{saving ? 'Saving...' : 'Save Changes'}</span>
          </button>
        </div>
      </form>

      <ConfirmDialog
        open={showLeavePrompt}
        title="Discard unsaved changes?"
        description="You have modified profile fields that have not been saved yet."
        confirmLabel="Discard Changes"
        cancelLabel="Keep Editing"
        onConfirm={() => navigate(ROUTE_PATHS.PROFILE)}
        onCancel={() => setShowLeavePrompt(false)}
      />
    </div>
  )
}
