import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, Eye, EyeOff, Loader2 } from 'lucide-react'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { authService } from '@/services'
import { extractErrorMessage, isValidEmail } from '@/utils'

interface ResetLocationState {
  email?: string
}

export function ResetPasswordPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const locationState = (location.state as ResetLocationState | null) ?? null

  const [email, setEmail] = useState(locationState?.email ?? '')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setErrorMessage(null)

    const trimmedEmail = email.trim()
    if (!trimmedEmail || !isValidEmail(trimmedEmail)) {
      setErrorMessage('A valid registered email is required')
      return
    }

    if (newPassword.length < 6) {
      setErrorMessage('Password must be at least 6 characters')
      return
    }

    if (newPassword !== confirmPassword) {
      setErrorMessage('Passwords do not match')
      return
    }

    setIsLoading(true)
    try {
      const res = await authService.resetPassword(trimmedEmail, newPassword)
      navigate(ROUTE_PATHS.SIGN_IN, {
        replace: true,
        state: {
          resetSuccessMessage:
            res.message || 'Password reset successfully! Please sign in with your new password.',
        },
      })
    } catch (err) {
      setErrorMessage(extractErrorMessage(err, 'Could not reset password'))
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <AuthLayout>
      <div className="mb-6 flex items-center justify-between">
        <Link
          to={ROUTE_PATHS.FORGOT_PASSWORD}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 transition hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back</span>
        </Link>
        <span className="text-xs font-semibold text-slate-400">Reset Password</span>
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Create New Password</h1>
      <p className="mt-1 text-sm text-slate-600">
        Define a new password for your LearnAI account.
      </p>

      {errorMessage && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{errorMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="mt-5 space-y-4">
        <div>
          <label htmlFor="reset-email" className="block text-xs font-bold text-slate-700">
            Account email
          </label>
          <input
            id="reset-email"
            type="email"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value)
              setErrorMessage(null)
            }}
            placeholder="you@example.com"
            className="mt-1.5 w-full rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none transition focus:border-[#2563EB] focus:bg-white"
          />
        </div>

        <div>
          <label htmlFor="reset-password" className="block text-xs font-bold text-slate-700">
            New Password
          </label>
          <div className="relative mt-1.5">
            <input
              id="reset-password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="new-password"
              value={newPassword}
              onChange={(e) => {
                setNewPassword(e.target.value)
                setErrorMessage(null)
              }}
              placeholder="Minimum 6 characters"
              className="w-full rounded-xl border border-slate-200 py-2.5 pr-10 pl-3.5 text-sm text-[#0F172A] outline-none transition focus:border-[#2563EB]"
            />
            <button
              type="button"
              onClick={() => setShowPassword((prev) => !prev)}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
              className="absolute inset-y-0 right-2.5 flex items-center text-slate-400 hover:text-slate-600"
            >
              {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>

        <div>
          <label htmlFor="reset-confirm" className="block text-xs font-bold text-slate-700">
            Confirm New Password
          </label>
          <div className="relative mt-1.5">
            <input
              id="reset-confirm"
              type={showConfirmPassword ? 'text' : 'password'}
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => {
                setConfirmPassword(e.target.value)
                setErrorMessage(null)
              }}
              placeholder="Re-enter new password"
              className="w-full rounded-xl border border-slate-200 py-2.5 pr-10 pl-3.5 text-sm text-[#0F172A] outline-none transition focus:border-[#2563EB]"
            />
            <button
              type="button"
              onClick={() => setShowConfirmPassword((prev) => !prev)}
              aria-label={showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'}
              className="absolute inset-y-0 right-2.5 flex items-center text-slate-400 hover:text-slate-600"
            >
              {showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>

        <button
          type="submit"
          disabled={isLoading}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
        >
          {isLoading && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{isLoading ? 'Saving Password...' : 'Save New Password'}</span>
        </button>
      </form>

      <div className="mt-5 text-center text-xs">
        <Link to={ROUTE_PATHS.SIGN_IN} className="font-semibold text-slate-500 hover:text-[#0F172A]">
          Back to Sign In
        </Link>
      </div>
    </AuthLayout>
  )
}
