import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, CheckCircle2, Eye, EyeOff, Loader2 } from 'lucide-react'
import { useAuth } from '@/hooks'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { authService } from '@/services'
import { extractErrorMessage, isValidEmail } from '@/utils'

interface SignInLocationState {
  from?: { pathname?: string }
  guestRestricted?: boolean
  resetSuccessMessage?: string
}

export function SignInPage() {
  const { setSessionData, enterGuestMode, authNotice, clearAuthNotice } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const locationState = (location.state as SignInLocationState | null) ?? null

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [emailError, setEmailError] = useState<string | null>(null)
  const [passwordError, setPasswordError] = useState<string | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const infoBanner =
    locationState?.resetSuccessMessage ||
    (locationState?.guestRestricted
      ? 'Sign in with a learner account to access your saved courses, progress, and profile.'
      : authNotice)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    clearAuthNotice()
    setServerError(null)

    const trimmedEmail = email.trim()
    let hasError = false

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
    }

    if (hasError) return

    setIsLoading(true)
    try {
      const res = await authService.login({
        email: trimmedEmail,
        password,
      })

      setSessionData(
        {
          userId: res.user_id || res.user.id,
          token: res.token,
          email: res.user?.email || trimmedEmail.toLowerCase(),
          name: res.user?.name || res.profile?.full_name || '',
          isGuest: false,
        },
        res.profile,
      )

      const redirectTarget = locationState?.from?.pathname || ROUTE_PATHS.HOME
      navigate(redirectTarget, { replace: true })
    } catch (err) {
      setServerError(extractErrorMessage(err, 'Invalid email or password'))
    } finally {
      setIsLoading(false)
    }
  }

  const handleGuestContinue = () => {
    clearAuthNotice()
    enterGuestMode()
    navigate(ROUTE_PATHS.HOME, { replace: true })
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
        <span className="text-xs font-semibold text-slate-400">LearnAI Account</span>
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Welcome back</h1>
      <p className="mt-1 text-sm text-slate-600">
        Sign in with your LearnAI account to continue your learning journey.
      </p>

      {infoBanner && !serverError && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-blue-200 bg-blue-50 px-3.5 py-2.5 text-xs font-medium text-blue-800">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#2563EB]" />
          <span>{infoBanner}</span>
        </div>
      )}

      {serverError && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{serverError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="mt-5 space-y-4">
        <div>
          <label htmlFor="signin-email" className="block text-xs font-bold text-slate-700">
            Email address
          </label>
          <input
            id="signin-email"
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
          <div className="flex items-center justify-between">
            <label htmlFor="signin-password" className="block text-xs font-bold text-slate-700">
              Password
            </label>
            <Link
              to={ROUTE_PATHS.FORGOT_PASSWORD}
              className="text-xs font-semibold text-[#2563EB] hover:underline"
            >
              Forgot password?
            </Link>
          </div>
          <div className="relative mt-1.5">
            <input
              id="signin-password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value)
                setPasswordError(null)
                setServerError(null)
              }}
              placeholder="Enter your password"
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

        <button
          type="submit"
          disabled={isLoading}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
        >
          {isLoading && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{isLoading ? 'Signing In...' : 'Sign In'}</span>
        </button>
      </form>

      <div className="mt-6 space-y-3 border-t border-slate-100 pt-5 text-center text-xs">
        <p className="text-slate-600">
          Don&apos;t have an account?{' '}
          <Link to={ROUTE_PATHS.SIGN_UP} className="font-bold text-[#2563EB] hover:underline">
            Create Account
          </Link>
        </p>
        <button
          type="button"
          onClick={handleGuestContinue}
          className="font-semibold text-slate-500 transition hover:text-[#0F172A]"
        >
          Explore as Guest
        </button>
      </div>
    </AuthLayout>
  )
}
