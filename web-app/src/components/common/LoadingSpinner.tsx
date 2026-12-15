import { Loader2 } from 'lucide-react'

interface LoadingSpinnerProps {
  label?: string
}

export function LoadingSpinner({ label }: LoadingSpinnerProps) {
  return (
    <div className="inline-flex items-center gap-2 text-sm text-slate-600">
      <Loader2 className="h-4 w-4 animate-spin text-[#2563EB]" />
      {label && <span>{label}</span>}
    </div>
  )
}
