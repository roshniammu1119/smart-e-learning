import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, Eye, EyeOff, Loader2 } from 'lucide-react'
import { useAuth } from '@/hooks'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { authService } from '@/services'
import { extractErrorMessage, isValidEmail } from '@/utils'

export function SignUpPage() {
  const { setSessionData, clearAuthNotice } = useAuth()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [termsAccepted, setTermsAccepted] = useState(true)
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)

  const [fullNameError, setFullNameError] = useState<string | null>(null)
  const [emailError, setEmailError] = useState<string | null>(null)
  const [passwordError, setPasswordError] = useState<string | null>(null)
  const [confirmPasswordError, setConfirmPasswordError] = useState<string | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    clearAuthNotice()
    setServerError(null)

    const name = fullName.trim()
    const trimmedEmail = email.trim()
    let hasError = false

    if (!name) {
      setFullNameError('Full name is required')
      hasError = true
    }

    if (!trimmedEmail) {
      setEmailError('Email address is required')
      hasError = true
    } else if (!isValidEmail(trimmedEmail)) {
      setEmailError('Enter a valid email address')
      hasError = true
    }

    if (!password) {
      setPasswordError('Password is required')
      hasError = true
    } else if (password.length < 6) {
      setPasswordError('Password must be at least 6 characters')
      hasError = true
    }

    if (!confirmPassword) {
      setConfirmPasswordError('Please confirm your password')
      hasError = true
    } else if (password !== confirmPassword) {
      setConfirmPasswordError('Passwords do not match')
      hasError = true
    }

    if (!termsAccepted) {
      setServerError('Please accept the Terms of Service to continue')
      hasError = true
    }

    if (hasError) return

    setIsLoading(true)
    try {
      const res = await authService.signup({
        full_name: name,
        email: trimmedEmail,
        password,
      })

      setSessionData(
        {
          userId: res.user_id || res.user.id,
          token: res.token,
          email: res.user?.email || trimmedEmail.toLowerCase(),
          name: res.user?.name || name,
          isGuest: false,
        },
        res.profile,
      )

      navigate(ROUTE_PATHS.ONBOARDING_INTERESTS, { replace: true })
    } catch (err) {
      setServerError(extractErrorMessage(err, 'Registration failed. Please try again.'))
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <AuthLayout>
      <div className="mb-6 flex items-center justify-between">
        <Link
          to={ROUTE_PATHS.WELCOME}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 transition hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Welcome</span>
        </Link>
        <span className="text-xs font-semibold text-slate-400">Create Account</span>
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Start learning today</h1>
      <p className="mt-1 text-sm text-slate-600">
        Create your LearnAI account to personalize courses and save progress.
      </p>

      {serverError && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{serverError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="mt-5 space-y-4">
        <div>
          <label htmlFor="signup-name" className="block text-xs font-bold text-slate-700">
            Full name
          </label>
          <input
            id="signup-name"
            type="text"
            autoComplete="name"
            value={fullName}
            onChange={(e) => {
              setFullName(e.target.value)
              setFullNameError(null)
              setServerError(null)
            }}
            placeholder="Maya Chen"
            className={`mt-1.5 w-full rounded-xl border px-3.5 py-2.5 text-sm text-[#0F172A] outline-none transition ${
              fullNameError
                ? 'border-red-400 focus:border-red-500'
                : 'border-slate-200 focus:border-[#2563EB]'
            }`}
          />
          {fullNameError && (
            <p className="mt-1 text-xs font-medium text-red-600">{fullNameError}</p>
          )}
        </div>

        <div>
          <label htmlFor="signup-email" className="block text-xs font-bold text-slate-700">
            Email address
          </label>
          <input
            id="signup-email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value)
              setEmailError(null)
              setServerError(null)
            }}
            placeholder="you@example.com"
            className={`mt-1.5 w-full rounded-xl border px-3.5 py-2.5 text-sm text-[#0F172A] outline-none transition ${
              emailError
                ? 'border-red-400 focus:border-red-500'
                : 'border-slate-200 focus:border-[#2563EB]'
            }`}
          />
          {emailError && <p className="mt-1 text-xs font-medium text-red-600">{emailError}</p>}
        </div>

        <div>
          <label htmlFor="signup-password" className="block text-xs font-bold text-slate-700">
            Password
          </label>
          <div className="relative mt-1.5">
            <input
              id="signup-password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="new-password"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value)
                setPasswordError(null)
                setServerError(null)
              }}
              placeholder="Minimum 6 characters"
              className={`w-full rounded-xl border py-2.5 pr-10 pl-3.5 text-sm text-[#0F172A] outline-none transition ${
                passwordError
                  ? 'border-red-400 focus:border-red-500'
                  : 'border-slate-200 focus:border-[#2563EB]'
              }`}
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
          {passwordError && (
            <p className="mt-1 text-xs font-medium text-red-600">{passwordError}</p>
          )}
        </div>

        <div>
          <label htmlFor="signup-confirm" className="block text-xs font-bold text-slate-700">
            Confirm password
          </label>
          <div className="relative mt-1.5">
            <input
              id="signup-confirm"
              type={showConfirmPassword ? 'text' : 'password'}
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => {
                setConfirmPassword(e.target.value)
                setConfirmPasswordError(null)
                setServerError(null)
              }}
              placeholder="Re-enter your password"
              className={`w-full rounded-xl border py-2.5 pr-10 pl-3.5 text-sm text-[#0F172A] outline-none transition ${
                confirmPasswordError
                  ? 'border-red-400 focus:border-red-500'
                  : 'border-slate-200 focus:border-[#2563EB]'
              }`}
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
          {confirmPasswordError && (
            <p className="mt-1 text-xs font-medium text-red-600">{confirmPasswordError}</p>
          )}
        </div>

        <label className="flex cursor-pointer items-start gap-2.5 text-xs text-slate-600">
          <input
            type="checkbox"
            checked={termsAccepted}
            onChange={(e) => {
              setTermsAccepted(e.target.checked)
              setServerError(null)
            }}
            className="mt-0.5 h-4 w-4 rounded border-slate-300 text-[#2563EB]"
          />
          <span>I agree to the Terms of Service and Privacy Policy.</span>
        </label>

        <button
          type="submit"
          disabled={isLoading}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
        >
          {isLoading && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{isLoading ? 'Creating Account...' : 'Create Account'}</span>
        </button>
      </form>

      <div className="mt-6 border-t border-slate-100 pt-5 text-center text-xs text-slate-600">
        Already have an account?{' '}
        <Link to={ROUTE_PATHS.SIGN_IN} className="font-bold text-[#2563EB] hover:underline">
          Sign In
        </Link>
      </div>
    </AuthLayout>
  )
}
