import type { ReactNode } from 'react'
import { AppLogo } from '@/components'

export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center overflow-hidden bg-[#F8F9FE] px-4 py-10">
      <div className="pointer-events-none absolute -top-28 left-1/2 h-80 w-80 -translate-x-1/2 rounded-full bg-blue-200/35 blur-3xl" />
      <div className="relative mb-6">
        <AppLogo />
      </div>
      <div className="animate-ui-fade-up relative w-full max-w-md rounded-2xl border border-slate-200/90 bg-white p-6 shadow-lg shadow-slate-900/5 sm:p-8">
        {children}
      </div>
      <p className="relative mt-6 text-center text-xs text-slate-400">
        LearnAI · Personalized Learning Platform
      </p>
    </div>
  )
}
