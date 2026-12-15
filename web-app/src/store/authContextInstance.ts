import { createContext } from 'react'
import type { AuthSession, UserProfile, UserRole } from '@/types'

export interface AuthContextValue {
  session: AuthSession | null
  profile: UserProfile | null
  role: UserRole | null
  isInitializing: boolean
  isAuthenticated: boolean
  isGuest: boolean
  authNotice: string | null
  clearAuthNotice: () => void
  setSessionData: (session: AuthSession, profile?: UserProfile | null) => void
  updateProfileData: (profile: UserProfile) => void
  enterGuestMode: () => void
  signOut: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
