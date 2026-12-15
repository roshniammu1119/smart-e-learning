import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { SplashScreen } from '@/components'
import { useAuth } from '@/hooks'
import type { UserRole } from '@/types'
import { ROUTE_PATHS } from './routePaths'

interface ProtectedRouteProps {
  children: ReactNode
  allowedRoles?: UserRole[]
}

export function ProtectedRoute({
  children,
  allowedRoles = ['learner', 'guest'],
}: ProtectedRouteProps) {
  const { role, isInitializing } = useAuth()
  const location = useLocation()

  if (isInitializing) {
    return <SplashScreen />
  }

  if (!role) {
    return <Navigate to={ROUTE_PATHS.WELCOME} state={{ from: location }} replace />
  }

  if (!allowedRoles.includes(role)) {
    return (
      <Navigate
        to={ROUTE_PATHS.SIGN_IN}
        state={{ from: location, guestRestricted: true }}
        replace
      />
    )
  }

  return <>{children}</>
}
