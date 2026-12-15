import { useState, type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import {
  Award,
  BarChart3,
  Bell,
  BookOpen,
  Bot,
  Calendar,
  Compass,
  HelpCircle,
  Home,
  LogIn,
  LogOut,
  Menu,
  Route,
  Settings,
  Sparkles,
  TrendingUp,
  User,
  X,
} from 'lucide-react'
import { AppLogo, ConfirmDialog, StatusBadge } from '@/components'
import { useAuth, useToast } from '@/hooks'
import { ROUTE_PATHS } from '@/routes/routePaths'
import type { UserRole } from '@/types'
import { getUserInitials, resolveBackendUrl } from '@/utils'

interface NavItem {
  label: string
  to: string
  icon: typeof Home
  roles: UserRole[]
}

const PRIMARY_NAV_ITEMS: NavItem[] = [
  { label: 'Home', to: ROUTE_PATHS.HOME, icon: Home, roles: ['learner', 'guest'] },
  { label: 'Explore', to: ROUTE_PATHS.EXPLORE, icon: Compass, roles: ['learner', 'guest'] },
  { label: 'My Learning', to: ROUTE_PATHS.LEARNING, icon: BookOpen, roles: ['learner'] },
  { label: 'Profile', to: ROUTE_PATHS.PROFILE, icon: User, roles: ['learner'] },
]

const WORKSPACE_NAV_ITEMS: NavItem[] = [
  { label: 'AI Assistant', to: ROUTE_PATHS.AI_ASSISTANT, icon: Bot, roles: ['learner'] },
  { label: 'Recommendations', to: ROUTE_PATHS.RECOMMENDATIONS, icon: Sparkles, roles: ['learner'] },
  { label: 'Learning Path', to: ROUTE_PATHS.LEARNING_PATH, icon: Route, roles: ['learner'] },
  { label: 'Skills', to: ROUTE_PATHS.SKILLS, icon: TrendingUp, roles: ['learner'] },
  { label: 'Analytics', to: ROUTE_PATHS.ANALYTICS, icon: BarChart3, roles: ['learner'] },
  { label: 'Study Planner', to: ROUTE_PATHS.PLANNER, icon: Calendar, roles: ['learner'] },
  { label: 'Achievements', to: ROUTE_PATHS.ACHIEVEMENTS, icon: Award, roles: ['learner'] },
  { label: 'Notifications', to: ROUTE_PATHS.NOTIFICATIONS, icon: Bell, roles: ['learner'] },
  { label: 'Settings', to: ROUTE_PATHS.SETTINGS, icon: Settings, roles: ['learner'] },
  { label: 'Help & Support', to: ROUTE_PATHS.HELP, icon: HelpCircle, roles: ['learner', 'guest'] },
]

function isNavActive(pathname: string, to: string): boolean {
  if (to === ROUTE_PATHS.HOME) return pathname === to
  return pathname === to || pathname.startsWith(`${to}/`)
}

export function MainLayout({ children }: { children: ReactNode }) {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const { role, session, profile, isGuest, signOut } = useAuth()
  const { showToast } = useToast()

  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [confirmSignOut, setConfirmSignOut] = useState(false)
  const [signingOut, setSigningOut] = useState(false)

  const primaryItems = PRIMARY_NAV_ITEMS.filter((item) => (role ? item.roles.includes(role) : false))
  const workspaceItems = WORKSPACE_NAV_ITEMS.filter((item) =>
    role ? item.roles.includes(role) : false,
  )
  const displayName = profile?.full_name || session?.name || (isGuest ? 'Guest Learner' : 'Learner')
  const displayEmail = profile?.email || session?.email || ''
  const avatarUrl = resolveBackendUrl(profile?.profile_photo)

  const handleConfirmSignOut = async () => {
    setSigningOut(true)
    try {
      await signOut()
      setConfirmSignOut(false)
      showToast('Signed out of LearnAI.', 'info')
      navigate(ROUTE_PATHS.SIGN_IN, { replace: true })
    } finally {
      setSigningOut(false)
    }
  }

  return (
    <div className="flex min-h-screen flex-col bg-[#F8F9FE] md:flex-row">
      {/* Desktop Sticky Sidebar */}
      <aside className="print-hide hidden w-64 shrink-0 border-r border-slate-200 bg-white md:sticky md:top-0 md:flex md:h-screen md:flex-col md:justify-between">
        <div className="flex-1 space-y-5 overflow-y-auto p-5">
          <div className="px-2">
            <AppLogo />
          </div>

          <nav className="space-y-1">
            {primaryItems.map(({ label, to, icon: Icon }) => {
              const active = isNavActive(pathname, to)
              return (
                <Link
                  key={to}
                  to={to}
                  className={`flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold transition-colors ${
                    active
                      ? 'bg-blue-50 text-[#2563EB]'
                      : 'text-slate-600 hover:bg-slate-50 hover:text-[#0F172A]'
                  }`}
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{label}</span>
                </Link>
              )
            })}
          </nav>

          {workspaceItems.length > 0 && (
            <div>
              <div className="mb-2 px-3 text-[10px] font-bold tracking-wider text-slate-400 uppercase">
                Study Workspace
              </div>
              <nav className="space-y-0.5">
                {workspaceItems.map(({ label, to, icon: Icon }) => {
                  const active = isNavActive(pathname, to)
                  return (
                    <Link
                      key={to}
                      to={to}
                      className={`flex items-center gap-3 rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
                        active
                          ? 'bg-violet-50 text-[#7C3AED]'
                          : 'text-slate-600 hover:bg-slate-50 hover:text-[#0F172A]'
                      }`}
                    >
                      <Icon className="h-4 w-4 shrink-0" />
                      <span>{label}</span>
                    </Link>
                  )
                })}
              </nav>
            </div>
          )}
        </div>

        <div className="space-y-3 border-t border-slate-100 bg-white p-5">
          <Link
            to={isGuest ? ROUTE_PATHS.SIGN_IN : ROUTE_PATHS.PROFILE}
            className="flex items-center gap-3 rounded-xl border border-slate-200 bg-slate-50 p-3 transition hover:border-blue-200 hover:bg-blue-50/40"
          >
            {avatarUrl ? (
              <img
                src={avatarUrl}
                alt={displayName}
                className="h-9 w-9 shrink-0 rounded-full object-cover"
              />
            ) : (
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-[#2563EB] to-[#7C3AED] text-xs font-bold text-white">
                {getUserInitials(displayName)}
              </div>
            )}
            <div className="min-w-0 flex-1">
              <div className="truncate text-xs font-bold text-[#0F172A]">{displayName}</div>
              <div className="truncate text-[11px] text-slate-500">
                {isGuest ? 'Guest Mode' : displayEmail}
              </div>
            </div>
          </Link>

          {isGuest ? (
            <Link
              to={ROUTE_PATHS.SIGN_IN}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#2563EB] px-3.5 py-2.5 text-xs font-bold text-white hover:bg-blue-700"
            >
              <LogIn className="h-3.5 w-3.5" />
              <span>Sign In to Save Progress</span>
            </Link>
          ) : (
            <button
              type="button"
              disabled={signingOut}
              onClick={() => setConfirmSignOut(true)}
              className="flex w-full items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-bold text-red-600 hover:bg-red-100 disabled:opacity-60"
            >
              <LogOut className="h-3.5 w-3.5" />
              <span>Sign Out</span>
            </button>
          )}
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex min-w-0 flex-1 flex-col pb-20 md:pb-0">
        <header className="print-hide sticky top-0 z-30 flex items-center justify-between border-b border-slate-200 bg-white/95 px-4 py-3 backdrop-blur-sm md:hidden">
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => setMobileMenuOpen(true)}
              aria-label="Open workspace navigation"
              className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-700 hover:bg-slate-50"
            >
              <Menu className="h-4 w-4" />
            </button>
            <AppLogo />
          </div>

          <div className="flex items-center gap-2">
            <StatusBadge variant={isGuest ? 'neutral' : 'primary'}>
              {isGuest ? 'Guest' : displayName}
            </StatusBadge>
            {isGuest ? (
              <Link
                to={ROUTE_PATHS.SIGN_IN}
                className="rounded-lg bg-[#2563EB] px-2.5 py-1.5 text-xs font-bold text-white"
              >
                Sign In
              </Link>
            ) : (
              <button
                type="button"
                onClick={() => setConfirmSignOut(true)}
                className="rounded-lg border border-red-200 bg-red-50 px-2.5 py-1.5 text-xs font-bold text-red-600"
              >
                Sign Out
              </button>
            )}
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 p-4 sm:p-6 lg:p-8">{children}</main>
      </div>

      {/* Mobile / Tablet Slide-over Workspace Drawer */}
      {mobileMenuOpen && (
        <div
          className="print-hide fixed inset-0 z-40 flex bg-slate-900/40 backdrop-blur-[1px] md:hidden"
          onClick={() => setMobileMenuOpen(false)}
        >
          <div
            className="flex h-full w-72 max-w-[85vw] flex-col justify-between bg-white p-5 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="space-y-5 overflow-y-auto">
              <div className="flex items-center justify-between">
                <AppLogo />
                <button
                  type="button"
                  onClick={() => setMobileMenuOpen(false)}
                  aria-label="Close menu"
                  className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <div className="space-y-1">
                {primaryItems.map(({ label, to, icon: Icon }) => {
                  const active = isNavActive(pathname, to)
                  return (
                    <Link
                      key={to}
                      to={to}
                      onClick={() => setMobileMenuOpen(false)}
                      className={`flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold ${
                        active ? 'bg-blue-50 text-[#2563EB]' : 'text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      <Icon className="h-4 w-4" />
                      <span>{label}</span>
                    </Link>
                  )
                })}
              </div>

              <div>
                <div className="mb-2 px-3 text-[10px] font-bold tracking-wider text-slate-400 uppercase">
                  Study Workspace
                </div>
                <div className="space-y-0.5">
                  {workspaceItems.map(({ label, to, icon: Icon }) => {
                    const active = isNavActive(pathname, to)
                    return (
                      <Link
                        key={to}
                        to={to}
                        onClick={() => setMobileMenuOpen(false)}
                        className={`flex items-center gap-3 rounded-xl px-3.5 py-2 text-xs font-semibold ${
                          active
                            ? 'bg-violet-50 text-[#7C3AED]'
                            : 'text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        <Icon className="h-4 w-4" />
                        <span>{label}</span>
                      </Link>
                    )
                  })}
                </div>
              </div>
            </div>

            <div className="border-t border-slate-100 pt-4">
              {!isGuest && (
                <button
                  type="button"
                  onClick={() => {
                    setMobileMenuOpen(false)
                    setConfirmSignOut(true)
                  }}
                  className="flex w-full items-center justify-center gap-2 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-bold text-red-600"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span>Sign Out</span>
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Mobile Bottom Bar */}
      <nav className="print-hide fixed inset-x-0 bottom-0 z-20 flex items-center justify-around border-t border-slate-200 bg-white/95 py-2 backdrop-blur-sm md:hidden">
        {primaryItems.map(({ label, to, icon: Icon }) => {
          const active = isNavActive(pathname, to)
          return (
            <Link
              key={to}
              to={to}
              className={`flex flex-col items-center gap-1 px-3 py-1 text-xs font-semibold ${
                active ? 'text-[#2563EB]' : 'text-slate-500'
              }`}
            >
              <Icon className="h-4 w-4" />
              <span>{label}</span>
            </Link>
          )
        })}
      </nav>

      <ConfirmDialog
        open={confirmSignOut}
        title="Sign out of LearnAI?"
        description="Your active session token will be closed on this browser. You can sign back in anytime."
        confirmLabel="Sign Out"
        pending={signingOut}
        onConfirm={() => void handleConfirmSignOut()}
        onCancel={() => setConfirmSignOut(false)}
      />
    </div>
  )
}
