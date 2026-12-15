import type { ReactNode } from 'react'

type BadgeVariant = 'primary' | 'purple' | 'success' | 'neutral'

const VARIANT_CLASSES: Record<BadgeVariant, string> = {
  primary: 'bg-blue-50 text-[#2563EB] border-blue-200',
  purple: 'bg-violet-50 text-[#7C3AED] border-violet-200',
  success: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  neutral: 'bg-slate-100 text-slate-700 border-slate-200',
}

interface StatusBadgeProps {
  children: ReactNode
  variant?: BadgeVariant
}

export function StatusBadge({ children, variant = 'primary' }: StatusBadgeProps) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-semibold ${VARIANT_CLASSES[variant]}`}
    >
      {children}
    </span>
  )
}
