import { memo, useState } from 'react'
import type { ChartBar } from '@/types'
import { EmptyStateCard } from '../common/DashboardStates'

interface WeeklyActivityChartProps {
  bars: ChartBar[]
  weeklyGoalDoneHours: number
  weeklyGoalTotalHours: number
  weeklyGoalPercent: number
}

export const WeeklyActivityChart = memo(function WeeklyActivityChart({
  bars,
  weeklyGoalDoneHours,
  weeklyGoalTotalHours,
  weeklyGoalPercent,
}: WeeklyActivityChartProps) {
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null)

  if (!bars.length) {
    return (
      <EmptyStateCard
        title="No weekly activity recorded yet"
        description="Complete a video lesson or quiz session to start tracking your daily study minutes."
      />
    )
  }

  const maxMinutes = Math.max(...bars.map((b) => Number(b.minutes) || 0), 1)

  return (
    <div className="space-y-5">
      <div className="flex h-44 items-end justify-between gap-2 pt-6 sm:gap-4">
        {bars.map((bar, index) => {
          const mins = Number(bar.minutes) || 0
          const ratio =
            bar.heightRatio > 0 ? Math.min(1, Math.max(0.1, bar.heightRatio)) : Math.max(0.1, mins / maxMinutes)
          const isPeak = mins === maxMinutes && mins > 0
          const isHovered = hoveredIdx === index

          return (
            <div
              key={`${bar.day}-${index}`}
              onMouseEnter={() => setHoveredIdx(index)}
              onMouseLeave={() => setHoveredIdx(null)}
              className="relative flex h-full flex-1 flex-col items-center justify-end"
            >
              {isHovered && (
                <div className="absolute -top-2 z-10 rounded-lg bg-[#0F172A] px-2 py-1 text-[10px] font-bold whitespace-nowrap text-white shadow">
                  {mins} min
                </div>
              )}
              <span className="mb-1.5 text-[10px] font-semibold text-slate-500">{mins}m</span>
              <div className="flex h-28 w-full max-w-[36px] items-end justify-center rounded-lg bg-slate-100 p-0.5">
                <div
                  style={{ height: `${Math.round(ratio * 100)}%` }}
                  className={`w-full rounded-md transition-all duration-300 ${
                    isPeak
                      ? 'bg-gradient-to-t from-[#7C3AED] to-[#8B5CF6]'
                      : 'bg-gradient-to-t from-[#2563EB] to-[#3B82F6]'
                  } ${isHovered ? 'opacity-90 ring-2 ring-blue-300' : ''}`}
                />
              </div>
              <span className="mt-2 text-xs font-bold text-[#0F172A]">{bar.day}</span>
            </div>
          )
        })}
      </div>

      <div className="rounded-xl border border-slate-100 bg-slate-50 p-3.5">
        <div className="flex items-center justify-between text-xs">
          <span className="font-semibold text-slate-600">
            Weekly Goal · {weeklyGoalDoneHours}h / {weeklyGoalTotalHours}h
          </span>
          <span className="font-bold text-[#2563EB]">{weeklyGoalPercent}%</span>
        </div>
        <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-200">
          <div
            style={{ width: `${Math.min(100, Math.max(0, weeklyGoalPercent))}%` }}
            className="h-full rounded-full bg-gradient-to-r from-[#2563EB] to-[#7C3AED] transition-all duration-500"
          />
        </div>
      </div>
    </div>
  )
})
