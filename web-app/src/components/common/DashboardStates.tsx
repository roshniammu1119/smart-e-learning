import type { ReactNode } from 'react'
import { AlertCircle, Inbox, RefreshCw } from 'lucide-react'

export function DashboardSkeleton() {
  return (
    <div className="animate-pulse space-y-6" aria-label="Loading content">
      <div className="h-36 rounded-2xl bg-slate-200" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {[1, 2, 3, 4].map((item) => (
          <div key={item} className="h-28 rounded-2xl border border-slate-200 bg-white p-5">
            <div className="h-4 w-24 rounded bg-slate-200" />
            <div className="mt-4 h-7 w-16 rounded bg-slate-200" />
            <div className="mt-2 h-3 w-32 rounded bg-slate-100" />
          </div>
        ))}
      </div>
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="h-72 rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-2" />
        <div className="h-72 rounded-2xl border border-slate-200 bg-white p-5" />
      </div>
      <div className="h-64 rounded-2xl border border-slate-200 bg-white p-5" />
    </div>
  )
}

export function CourseGridSkeleton() {
  return (
    <div className="animate-pulse space-y-6" aria-label="Loading courses">
      <div className="h-32 rounded-2xl border border-slate-200 bg-white p-6">
        <div className="h-6 w-52 rounded bg-slate-200" />
        <div className="mt-3 h-4 w-72 max-w-full rounded bg-slate-100" />
        <div className="mt-4 h-10 w-full rounded-xl bg-slate-100" />
      </div>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {[1, 2, 3, 4, 5, 6].map((item) => (
          <div key={item} className="rounded-2xl border border-slate-200 bg-white p-4">
            <div className="h-36 rounded-xl bg-slate-200" />
            <div className="mt-3.5 h-4 w-24 rounded bg-slate-100" />
            <div className="mt-2 h-5 w-4/5 rounded bg-slate-200" />
            <div className="mt-2 h-3 w-full rounded bg-slate-100" />
            <div className="mt-4 h-4 w-28 rounded bg-slate-100" />
          </div>
        ))}
      </div>
    </div>
  )
}

interface ErrorStateCardProps {
  title?: string
  message: string
  onRetry?: () => void
}

export function ErrorStateCard({
  title = 'Could not load data',
  message,
  onRetry,
}: ErrorStateCardProps) {
  return (
    <div className="rounded-2xl border border-red-200 bg-red-50/70 p-6 text-center">
      <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-red-100 text-red-600">
        <AlertCircle className="h-5 w-5" />
      </div>
      <h3 className="mt-3 text-base font-bold text-[#0F172A]">{title}</h3>
      <p className="mx-auto mt-1 max-w-md text-xs text-red-700">{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-4 inline-flex items-center gap-2 rounded-xl bg-red-600 px-4 py-2 text-xs font-bold text-white transition hover:bg-red-700"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          <span>Try Again</span>
        </button>
      )}
    </div>
  )
}

interface EmptyStateCardProps {
  title: string
  description: string
  action?: ReactNode
}

export function EmptyStateCard({ title, description, action }: EmptyStateCardProps) {
  return (
    <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50/60 p-6 text-center">
      <div className="mx-auto flex h-10 w-10 items-center justify-center rounded-full bg-slate-200/70 text-slate-500">
        <Inbox className="h-5 w-5" />
      </div>
      <h3 className="mt-3 text-sm font-bold text-[#0F172A]">{title}</h3>
      <p className="mx-auto mt-1 max-w-sm text-xs text-slate-500">{description}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}
