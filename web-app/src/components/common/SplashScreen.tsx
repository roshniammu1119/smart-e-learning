import { AppLogo } from './AppLogo'
import { LoadingSpinner } from './LoadingSpinner'

export function SplashScreen() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-[#F8F9FE] px-4 text-center">
      <AppLogo />
      <p className="mt-3 text-sm font-medium text-slate-500">
        Your potential. Your pace. Your AI.
      </p>
      <div className="mt-8">
        <LoadingSpinner label="Verifying your session..." />
      </div>
    </div>
  )
}
