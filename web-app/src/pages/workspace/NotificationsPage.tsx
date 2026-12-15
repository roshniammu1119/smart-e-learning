import { useCallback, useEffect, useState } from 'react'
import { Bell, CheckCheck } from 'lucide-react'
import { DashboardSkeleton, EmptyStateCard, ErrorStateCard } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { notificationsService, type NotificationsResponse } from '@/services'
import { extractErrorMessage } from '@/utils'

const FILTERS = ['All', 'Unread'] as const

export function NotificationsPage() {
  const { session } = useAuth()
  const { showToast } = useToast()
  const userId = session?.userId ?? 0

  const [selectedFilter, setSelectedFilter] = useState<(typeof FILTERS)[number]>('All')
  const [payload, setPayload] = useState<NotificationsResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [marking, setMarking] = useState(false)

  const loadNotifications = useCallback(
    async (filter: string, initial = false) => {
      if (userId <= 0) return
      if (initial) setLoading(true)
      setError(null)
      try {
        const res = await notificationsService.getNotifications(userId, filter)
        setPayload(res)
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to load notifications.'))
      } finally {
        setLoading(false)
      }
    },
    [userId],
  )

  useEffect(() => {
    if (userId <= 0) return
    let active = true
    notificationsService
      .getNotifications(userId, selectedFilter)
      .then((res) => {
        if (!active) return
        setPayload(res)
        setError(null)
      })
      .catch((err) => {
        if (!active) return
        setError(extractErrorMessage(err, 'Failed to load notifications.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [selectedFilter, userId])

  const handleMarkAllRead = async () => {
    if (userId <= 0) return
    setMarking(true)
    try {
      await notificationsService.markAsRead(userId)
      showToast('All notifications marked as read.', 'info')
      await loadNotifications(selectedFilter)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not mark notifications read.'), 'error')
    } finally {
      setMarking(false)
    }
  }

  const handleMarkSingleRead = async (notificationId: number | string) => {
    if (userId <= 0) return
    try {
      await notificationsService.markAsRead(userId, Number(notificationId))
      showToast('Notification marked as read.', 'info')
      await loadNotifications(selectedFilter)
    } catch (err) {
      showToast(extractErrorMessage(err, 'Could not update notification.'), 'error')
    }
  }

  if (loading) return <DashboardSkeleton />
  if (error || !payload) {
    return (
      <ErrorStateCard
        title="Unable to load notifications"
        message={error || 'Notifications unavailable.'}
        onRetry={() => void loadNotifications(selectedFilter, true)}
      />
    )
  }

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6">
        <div>
          <span className="inline-flex items-center gap-1.5 text-[11px] font-bold tracking-wider text-[#2563EB] uppercase">
            <Bell className="h-3.5 w-3.5" />
            <span>Your Learning Updates</span>
          </span>
          <h1 className="mt-1 text-2xl font-bold text-[#0F172A]">Notifications</h1>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {FILTERS.map((filter) => (
            <button
              key={filter}
              type="button"
              onClick={() => setSelectedFilter(filter)}
              className={`rounded-full border px-3.5 py-1.5 text-xs font-bold transition ${
                selectedFilter === filter
                  ? 'border-[#2563EB] bg-[#2563EB] text-white'
                  : 'border-slate-200 bg-white text-slate-600'
              }`}
            >
              {filter === 'Unread' ? `Unread · ${payload.unread_count}` : 'All'}
            </button>
          ))}

          {payload.unread_count > 0 && (
            <button
              type="button"
              disabled={marking}
              onClick={() => void handleMarkAllRead()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-blue-50 px-3 py-1.5 text-xs font-bold text-[#2563EB] hover:bg-blue-100 disabled:opacity-50"
            >
              <CheckCheck className="h-3.5 w-3.5" />
              <span>Mark all read</span>
            </button>
          )}
        </div>
      </header>

      {payload.sections.length > 0 ? (
        <div className="space-y-6">
          {payload.sections.map((section) => (
            <section key={section.header} className="space-y-2.5">
              <h2 className="text-[11px] font-bold tracking-wider text-slate-400 uppercase">
                {section.header}
              </h2>
              <div className="space-y-2.5">
                {section.items.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      if (item.is_unread) void handleMarkSingleRead(item.id)
                    }}
                    className={`flex w-full items-start justify-between gap-4 rounded-2xl border p-4 text-left transition ${
                      item.is_unread
                        ? 'border-blue-200 bg-blue-50/40 hover:bg-blue-50'
                        : 'border-slate-200 bg-white hover:bg-slate-50'
                    }`}
                  >
                    <div className="flex items-start gap-3">
                      <span
                        className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${
                          item.is_unread ? 'bg-[#2563EB]' : 'bg-slate-300'
                        }`}
                      />
                      <div>
                        <h3 className="text-sm font-bold text-[#0F172A]">{item.title}</h3>
                        <p className="mt-0.5 text-xs leading-relaxed text-slate-600">
                          {item.description}
                        </p>
                      </div>
                    </div>
                    <span className="shrink-0 text-[11px] text-slate-400">{item.time_ago}</span>
                  </button>
                ))}
              </div>
            </section>
          ))}
        </div>
      ) : (
        <EmptyStateCard
          title="You're all caught up!"
          description="No notifications match the selected filter."
        />
      )}
    </div>
  )
}
