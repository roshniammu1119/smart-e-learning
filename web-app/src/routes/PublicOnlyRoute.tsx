import type { ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { SplashScreen } from '@/components'
import { useAuth } from '@/hooks'
import { ROUTE_PATHS } from './routePaths'

export function PublicOnlyRoute({ children }: { children: ReactNode }) {
  const { role, isInitializing } = useAuth()

  if (isInitializing) {
    return <SplashScreen />
  }

  if (role === 'learner') {
    return <Navigate to={ROUTE_PATHS.HOME} replace />
  }

  return <>{children}</>
}
