import { Link } from 'react-router-dom'
import { ROUTE_PATHS } from '@/routes/routePaths'

export function NotFoundPage() {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-slate-200 bg-white p-10 text-center">
      <span className="text-xs font-bold tracking-wider text-[#7C3AED] uppercase">404</span>
      <h1 className="mt-2 text-2xl font-bold text-[#0F172A]">Page not found</h1>
      <p className="mt-2 max-w-md text-sm text-slate-600">
        This route has not been implemented yet in the initial project setup stage.
      </p>
      <Link
        to={ROUTE_PATHS.HOME}
        className="mt-5 rounded-xl bg-[#2563EB] px-4 py-2 text-sm font-semibold text-white transition hover:bg-blue-700"
      >
        Back to Home
      </Link>
    </div>
  )
}
