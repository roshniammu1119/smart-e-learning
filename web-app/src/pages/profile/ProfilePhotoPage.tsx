import { useEffect, useRef, useState, type ChangeEvent } from 'react'
import { Link } from 'react-router-dom'
import {
  AlertCircle,
  ArrowLeft,
  Camera,
  CheckCircle2,
  Loader2,
  Trash2,
  Upload,
} from 'lucide-react'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { profileService } from '@/services'
import { extractErrorMessage, getUserInitials, resolveBackendUrl } from '@/utils'

const MAX_BYTES = 5 * 1024 * 1024
const ALLOWED_MIME_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp'])

export function ProfilePhotoPage() {
  const { session, profile, updateProfileData } = useAuth()
  const { showToast } = useToast()
  const userId = session?.userId ?? 0
  const fileInputRef = useRef<HTMLInputElement | null>(null)

  const [selectedFile, setSelectedFile] = useState<File | null>(null)
  const [previewUrl, setPreviewUrl] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)

  useEffect(() => {
    return () => {
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl)
      }
    }
  }, [previewUrl])

  const currentAvatarUrl = previewUrl || resolveBackendUrl(profile?.profile_photo)
  const displayName = profile?.full_name || session?.name || 'LearnAI Student'

  const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
    setErrorMessage(null)
    setSuccessMessage(null)
    const file = e.target.files?.[0]
    if (!file) return

    if (!ALLOWED_MIME_TYPES.has(file.type)) {
      setErrorMessage('Please choose a valid JPG, PNG, or WEBP image file.')
      return
    }
    if (file.size > MAX_BYTES) {
      setErrorMessage('Image size exceeds the 5 MB limit.')
      return
    }

    if (previewUrl) {
      URL.revokeObjectURL(previewUrl)
    }
    setSelectedFile(file)
    setPreviewUrl(URL.createObjectURL(file))
  }

  const handleUpload = async () => {
    if (!selectedFile || userId <= 0) return
    setSubmitting(true)
    setErrorMessage(null)
    setSuccessMessage(null)

    try {
      const response = await profileService.uploadProfilePhoto(userId, selectedFile)
      const fresh = await profileService.getProfile(userId).catch(() => null)
      if (fresh) {
        updateProfileData(fresh)
      } else if (profile) {
        updateProfileData({
          ...profile,
          profile_photo: response.photo_url || response.profile_photo,
        })
      }
      setSelectedFile(null)
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl)
        setPreviewUrl(null)
      }
      setSuccessMessage('Profile picture updated successfully.')
      showToast('Profile picture updated!')
    } catch (err) {
      setErrorMessage(extractErrorMessage(err, 'Failed to upload profile picture.'))
    } finally {
      setSubmitting(false)
    }
  }

  const handleRemove = async () => {
    if (userId <= 0) return
    setSubmitting(true)
    setErrorMessage(null)
    setSuccessMessage(null)

    try {
      await profileService.removeProfilePhoto(userId)
      const fresh = await profileService.getProfile(userId).catch(() => null)
      if (fresh) {
        updateProfileData(fresh)
      } else if (profile) {
        updateProfileData({ ...profile, profile_photo: '' })
      }
      setSelectedFile(null)
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl)
        setPreviewUrl(null)
      }
      setSuccessMessage('Profile picture removed.')
      showToast('Profile picture removed.', 'info')
    } catch (err) {
      setErrorMessage(extractErrorMessage(err, 'Could not remove profile picture.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto max-w-xl space-y-6">
      <Link
        to={ROUTE_PATHS.PROFILE}
        className="inline-flex items-center gap-1.5 text-xs font-bold text-slate-600 hover:text-[#0F172A]"
      >
        <ArrowLeft className="h-4 w-4" />
        <span>Back to Profile</span>
      </Link>

      <section className="rounded-2xl border border-slate-200 bg-white p-6 text-center">
        <h1 className="text-xl font-bold text-[#0F172A]">Edit Profile Picture</h1>
        <p className="mt-1 text-sm text-slate-500">
          Upload a JPG, PNG, or WEBP image up to 5 MB. Changes sync immediately to your profile.
        </p>

        <div className="mt-6 flex justify-center">
          {currentAvatarUrl ? (
            <img
              src={currentAvatarUrl}
              alt={displayName}
              className="h-36 w-36 rounded-full border-4 border-blue-50 object-cover shadow-sm"
            />
          ) : (
            <div className="flex h-36 w-36 items-center justify-center rounded-full bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-4xl font-bold text-white shadow-sm">
              {getUserInitials(displayName)}
            </div>
          )}
        </div>

        <input
          ref={fileInputRef}
          type="file"
          accept="image/jpeg,image/png,image/webp"
          onChange={handleFileChange}
          className="hidden"
        />

        {selectedFile && (
          <p className="mt-3 text-xs font-semibold text-slate-600">
            Selected: {selectedFile.name} ({Math.round(selectedFile.size / 1024)} KB)
          </p>
        )}

        {errorMessage && (
          <div className="mt-4 flex items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
            <AlertCircle className="h-4 w-4 shrink-0" />
            <span>{errorMessage}</span>
          </div>
        )}

        {successMessage && (
          <div className="mt-4 flex items-center justify-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2.5 text-xs font-semibold text-emerald-700">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            <span>{successMessage}</span>
          </div>
        )}

        <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:justify-center">
          <button
            type="button"
            disabled={submitting}
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-xs font-bold text-slate-700 hover:bg-slate-50 disabled:opacity-60"
          >
            <Camera className="h-4 w-4" />
            <span>{selectedFile ? 'Choose Another Image' : 'Choose Image'}</span>
          </button>

          {selectedFile && (
            <button
              type="button"
              disabled={submitting}
              onClick={handleUpload}
              className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-5 py-2.5 text-xs font-bold text-white hover:bg-blue-700 disabled:opacity-60"
            >
              {submitting ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Upload className="h-4 w-4" />
              )}
              <span>{submitting ? 'Uploading...' : 'Save Photo'}</span>
            </button>
          )}

          {profile?.profile_photo && (
            <button
              type="button"
              disabled={submitting}
              onClick={handleRemove}
              className="inline-flex items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs font-bold text-red-600 hover:bg-red-100 disabled:opacity-60"
            >
              <Trash2 className="h-4 w-4" />
              <span>Remove Photo</span>
            </button>
          )}
        </div>
      </section>
    </div>
  )
}
