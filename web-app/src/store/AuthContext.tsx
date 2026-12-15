import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { ApiError, authService, SESSION_EXPIRED_EVENT } from '@/services'
import type { AuthSession, UserProfile, UserRole } from '@/types'
import {
  clearStoredSession,
  getStoredProfile,
  getStoredSession,
  setStoredProfile,
  setStoredSession,
} from '@/utils'
import { AuthContext, type AuthContextValue } from './authContextInstance'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(() => getStoredSession())
  const [profile, setProfile] = useState<UserProfile | null>(() => getStoredProfile())
  const [isInitializing, setIsInitializing] = useState<boolean>(() => {
    const initial = getStoredSession()
    return Boolean(initial && !initial.isGuest && initial.userId > 0 && initial.token)
  })
  const [authNotice, setAuthNotice] = useState<string | null>(null)

  const clearAuthNotice = useCallback(() => {
    setAuthNotice(null)
  }, [])

  const setSessionData = useCallback((nextSession: AuthSession, nextProfile?: UserProfile | null) => {
    setStoredSession(nextSession)
    setSession(nextSession)
    setAuthNotice(null)
    if (nextProfile) {
      setStoredProfile(nextProfile)
      setProfile(nextProfile)
    }
  }, [])

  const updateProfileData = useCallback((nextProfile: UserProfile) => {
    setStoredProfile(nextProfile)
    setProfile(nextProfile)
  }, [])

  const enterGuestMode = useCallback(() => {
    const guestSession: AuthSession = {
      userId: -1,
      token: '',
      email: 'guest@learnai.com',
      name: 'Guest Learner',
      isGuest: true,
    }
    setStoredSession(guestSession)
    setSession(guestSession)
    setProfile(null)
    setAuthNotice(null)
  }, [])

  const signOut = useCallback(async () => {
    const current = getStoredSession()
    if (current && !current.isGuest && current.userId > 0) {
      try {
        await authService.logout(current.userId)
      } catch {
        // Always complete client sign-out even if backend is temporarily unreachable
      }
    }
    clearStoredSession()
    setSession(null)
    setProfile(null)
    setAuthNotice('You have been signed out safely.')
  }, [])

  // Validate saved learner session against PHP backend on boot
  useEffect(() => {
    const saved = getStoredSession()
    if (!saved || saved.isGuest) {
      return
    }
    if (saved.userId <= 0 || !saved.token) {
      clearStoredSession()
      return
    }

    let active = true
    authService
      .validateSession(saved.userId, saved.token)
      .then((res) => {
        if (!active) return
        if (res.valid) {
          const refreshedSession: AuthSession = {
            userId: res.user_id,
            token: saved.token,
            email: res.user?.email ?? saved.email,
            name: res.user?.name ?? saved.name,
            isGuest: false,
          }
          setStoredSession(refreshedSession)
          setSession(refreshedSession)
          if (res.profile) {
            const normalized: UserProfile = {
              ...res.profile,
              user_id: Number(res.profile.user_id),
              learning_reminders: Boolean(res.profile.learning_reminders),
              profile_photo: res.profile.profile_photo ?? '',
            }
            setStoredProfile(normalized)
            setProfile(normalized)
          }
        } else {
          clearStoredSession()
          setSession(null)
          setProfile(null)
          setAuthNotice(res.message || 'Session expired. Please sign in again.')
        }
      })
      .catch((err: unknown) => {
        if (!active) return
        if (err instanceof ApiError && err.isSessionExpired) {
          clearStoredSession()
          setSession(null)
          setProfile(null)
          setAuthNotice(err.message || 'Session expired. Please sign in again.')
        }
      })
      .finally(() => {
        if (active) {
          setIsInitializing(false)
        }
      })

    return () => {
      active = false
    }
  }, [])

  // Handle runtime session expiry events dispatched by Axios interceptor
  useEffect(() => {
    const handleSessionExpired = (event: Event) => {
      const customEvent = event as CustomEvent<string | undefined>
      clearStoredSession()
      setSession(null)
      setProfile(null)
      setAuthNotice(customEvent.detail || 'Session expired. Please sign in again.')
    }
    window.addEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired)
    return () => {
      window.removeEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired)
    }
  }, [])

  const role: UserRole | null = useMemo(() => {
    if (!session) return null
    if (session.isGuest) return 'guest'
    if (session.userId > 0 && session.token) return 'learner'
    return null
  }, [session])

  const value = useMemo<AuthContextValue>(
    () => ({
      session,
      profile,
      role,
      isInitializing,
      isAuthenticated: role === 'learner',
      isGuest: role === 'guest',
      authNotice,
      clearAuthNotice,
      setSessionData,
      updateProfileData,
      enterGuestMode,
      signOut,
    }),
    [
      session,
      profile,
      role,
      isInitializing,
      authNotice,
      clearAuthNotice,
      setSessionData,
      updateProfileData,
      enterGuestMode,
      signOut,
    ],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
