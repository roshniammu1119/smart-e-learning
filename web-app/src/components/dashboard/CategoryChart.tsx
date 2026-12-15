import { memo } from 'react'
import { EmptyStateCard } from '../common/DashboardStates'

export interface CategoryDistributionItem {
  category: string
  count: number
}

export const CategoryChart = memo(function CategoryChart({ items }: { items: CategoryDistributionItem[] }) {
  if (!items.length) {
    return (
      <EmptyStateCard
        title="No course categories found"
        description="Catalog categories will appear here once courses are available."
      />
    )
  }

  const maxCount = Math.max(...items.map((item) => item.count), 1)

  return (
    <div className="space-y-3">
      {items.map((item) => {
        const widthPct = Math.round((item.count / maxCount) * 100)
        return (
          <div key={item.category} className="space-y-1">
            <div className="flex items-center justify-between text-xs">
              <span className="font-semibold text-[#0F172A]">{item.category}</span>
              <span className="font-bold text-[#2563EB]">
                {item.count} {item.count === 1 ? 'course' : 'courses'}
              </span>
            </div>
            <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
              <div
                style={{ width: `${widthPct}%` }}
                className="h-full rounded-full bg-gradient-to-r from-[#2563EB] to-[#7C3AED]"
              />
            </div>
          </div>
        )
      })}
    </div>
  )
})
