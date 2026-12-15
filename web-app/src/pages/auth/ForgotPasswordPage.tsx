import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, ArrowRight, CheckCircle2, KeyRound, Loader2 } from 'lucide-react'
import { AuthLayout } from '@/layouts'
import { ROUTE_PATHS } from '@/routes/routePaths'
import { authService } from '@/services'
import { extractErrorMessage, isValidEmail } from '@/utils'

export function ForgotPasswordPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [verifiedEmail, setVerifiedEmail] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setErrorMessage(null)
    setSuccessMessage(null)

    const trimmed = email.trim()
    if (!trimmed) {
      setErrorMessage('Email address is required')
      return
    }
    if (!isValidEmail(trimmed)) {
      setErrorMessage('Please enter a valid email address')
      return
    }

    setIsLoading(true)
    try {
      const res = await authService.forgotPassword(trimmed)
      setVerifiedEmail(res.email || trimmed.toLowerCase())
      setSuccessMessage(
        res.message || 'Password reset instructions and verification code sent to your email.',
      )
    } catch (err) {
      setVerifiedEmail(null)
      setErrorMessage(extractErrorMessage(err, 'Could not verify your email address'))
    } finally {
      setIsLoading(false)
    }
  }

  const handleProceedToReset = () => {
    navigate(ROUTE_PATHS.RESET_PASSWORD, {
      state: { email: verifiedEmail || email.trim().toLowerCase() },
    })
  }

  return (
    <AuthLayout>
      <div className="mb-6 flex items-center justify-between">
        <Link
          to={ROUTE_PATHS.SIGN_IN}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 transition hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back to Sign In</span>
        </Link>
        <span className="text-xs font-semibold text-slate-400">Account Recovery</span>
      </div>

      <div className="mb-4 inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-blue-50 text-[#2563EB]">
        <KeyRound className="h-5 w-5" />
      </div>

      <h1 className="text-2xl font-bold text-[#0F172A]">Let&apos;s get you back to learning.</h1>
      <p className="mt-1 text-sm text-slate-600">
        Enter your registered email address to verify your account and reset your password.
      </p>

      {errorMessage && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{errorMessage}</span>
        </div>
      )}

      {successMessage && (
        <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 px-3.5 py-2.5 text-xs font-medium text-emerald-800">
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          <span>{successMessage}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="mt-5 space-y-4">
        <div>
          <label htmlFor="forgot-email" className="block text-xs font-bold text-slate-700">
            Registered email address
          </label>
          <input
            id="forgot-email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => {
              setEmail(e.target.value)
              setErrorMessage(null)
              setVerifiedEmail(null)
            }}
            placeholder="you@example.com"
            className="mt-1.5 w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-[#0F172A] outline-none transition focus:border-[#2563EB]"
          />
        </div>

        <button
          type="submit"
          disabled={isLoading}
          className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-4 py-3 text-sm font-bold text-white transition hover:bg-blue-700 disabled:opacity-60"
        >
          {isLoading && <Loader2 className="h-4 w-4 animate-spin" />}
          <span>{isLoading ? 'Verifying...' : 'Send reset instructions'}</span>
        </button>
      </form>

      {verifiedEmail && (
        <button
          type="button"
          onClick={handleProceedToReset}
          className="mt-3 inline-flex w-full items-center justify-center gap-2 rounded-xl border border-[#2563EB] bg-blue-50 px-4 py-3 text-sm font-bold text-[#2563EB] transition hover:bg-blue-100"
        >
          <span>Set New Password Now</span>
          <ArrowRight className="h-4 w-4" />
        </button>
      )}

      <div className="mt-5 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-xs text-slate-600">
        Your reset session is tied to your verified LearnAI account. Need help? Contact{' '}
        <span className="font-semibold text-[#0F172A]">support@learnai.app</span>.
      </div>
    </AuthLayout>
  )
}
