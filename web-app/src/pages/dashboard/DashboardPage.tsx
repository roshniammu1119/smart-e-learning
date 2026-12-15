import { useAuth } from '@/hooks'
import { GuestDashboardPage } from './GuestDashboardPage'
import { LearnerDashboardPage } from './LearnerDashboardPage'

export function DashboardPage() {
  const { role } = useAuth()

  if (role === 'guest') {
    return <GuestDashboardPage />
  }

  return <LearnerDashboardPage />
}
