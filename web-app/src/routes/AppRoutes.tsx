import { lazy, Suspense, type ReactNode } from 'react'
import { Route, Routes } from 'react-router-dom'
import { CourseGridSkeleton, DashboardSkeleton, SplashScreen } from '@/components'
import { MainLayout } from '@/layouts'
import { ProtectedRoute } from './ProtectedRoute'
import { PublicOnlyRoute } from './PublicOnlyRoute'
import { ROUTE_PATHS } from './routePaths'

const WelcomePage = lazy(() =>
  import('@/pages/auth/WelcomePage').then((m) => ({ default: m.WelcomePage })),
)
const SignInPage = lazy(() =>
  import('@/pages/auth/SignInPage').then((m) => ({ default: m.SignInPage })),
)
const SignUpPage = lazy(() =>
  import('@/pages/auth/SignUpPage').then((m) => ({ default: m.SignUpPage })),
)
const ForgotPasswordPage = lazy(() =>
  import('@/pages/auth/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })),
)
const ResetPasswordPage = lazy(() =>
  import('@/pages/auth/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })),
)

const InterestsPage = lazy(() =>
  import('@/pages/onboarding/InterestsPage').then((m) => ({ default: m.InterestsPage })),
)
const GoalsPage = lazy(() =>
  import('@/pages/onboarding/GoalsPage').then((m) => ({ default: m.GoalsPage })),
)
const PlanReadyPage = lazy(() =>
  import('@/pages/onboarding/PlanReadyPage').then((m) => ({ default: m.PlanReadyPage })),
)

const DashboardPage = lazy(() =>
  import('@/pages/dashboard/DashboardPage').then((m) => ({ default: m.DashboardPage })),
)
const ExplorePage = lazy(() =>
  import('@/pages/courses/ExplorePage').then((m) => ({ default: m.ExplorePage })),
)
const CourseDetailsPage = lazy(() =>
  import('@/pages/courses/CourseDetailsPage').then((m) => ({ default: m.CourseDetailsPage })),
)
const CurriculumPage = lazy(() =>
  import('@/pages/courses/CurriculumPage').then((m) => ({ default: m.CurriculumPage })),
)
const MyLearningPage = lazy(() =>
  import('@/pages/courses/MyLearningPage').then((m) => ({ default: m.MyLearningPage })),
)
const InteractiveLearningPage = lazy(() =>
  import('@/pages/courses/InteractiveLearningPage').then((m) => ({
    default: m.InteractiveLearningPage,
  })),
)
const LessonNotesPage = lazy(() =>
  import('@/pages/courses/LessonNotesPage').then((m) => ({ default: m.LessonNotesPage })),
)
const QuizPage = lazy(() =>
  import('@/pages/courses/QuizPage').then((m) => ({ default: m.QuizPage })),
)
const QuizResultsPage = lazy(() =>
  import('@/pages/courses/QuizResultsPage').then((m) => ({ default: m.QuizResultsPage })),
)

const AnalyticsPage = lazy(() =>
  import('@/pages/workspace/AnalyticsPage').then((m) => ({ default: m.AnalyticsPage })),
)
const StudyPlannerPage = lazy(() =>
  import('@/pages/workspace/StudyPlannerPage').then((m) => ({ default: m.StudyPlannerPage })),
)
const AiRecommendationsPage = lazy(() =>
  import('@/pages/workspace/AiRecommendationsPage').then((m) => ({
    default: m.AiRecommendationsPage,
  })),
)
const AiAssistantPage = lazy(() =>
  import('@/pages/workspace/AiAssistantPage').then((m) => ({ default: m.AiAssistantPage })),
)
const AchievementsPage = lazy(() =>
  import('@/pages/workspace/AchievementsPage').then((m) => ({ default: m.AchievementsPage })),
)
const NotificationsPage = lazy(() =>
  import('@/pages/workspace/NotificationsPage').then((m) => ({ default: m.NotificationsPage })),
)
const LearningPathPage = lazy(() =>
  import('@/pages/workspace/LearningPathPage').then((m) => ({ default: m.LearningPathPage })),
)
const SkillsPage = lazy(() =>
  import('@/pages/workspace/SkillsPage').then((m) => ({ default: m.SkillsPage })),
)

const ProfilePage = lazy(() =>
  import('@/pages/profile/ProfilePage').then((m) => ({ default: m.ProfilePage })),
)
const EditProfilePage = lazy(() =>
  import('@/pages/profile/EditProfilePage').then((m) => ({ default: m.EditProfilePage })),
)
const ProfilePhotoPage = lazy(() =>
  import('@/pages/profile/ProfilePhotoPage').then((m) => ({ default: m.ProfilePhotoPage })),
)
const SettingsPage = lazy(() =>
  import('@/pages/profile/SettingsPage').then((m) => ({ default: m.SettingsPage })),
)
const HelpSupportPage = lazy(() =>
  import('@/pages/profile/HelpSupportPage').then((m) => ({ default: m.HelpSupportPage })),
)
const NotFoundPage = lazy(() =>
  import('@/pages/NotFoundPage').then((m) => ({ default: m.NotFoundPage })),
)

function AppPageShell({
  roles,
  fallback = 'dashboard',
  children,
}: {
  roles: Array<'learner' | 'guest'>
  fallback?: 'dashboard' | 'grid'
  children: ReactNode
}) {
  return (
    <ProtectedRoute allowedRoles={roles}>
      <MainLayout>
        <Suspense fallback={fallback === 'grid' ? <CourseGridSkeleton /> : <DashboardSkeleton />}>
          {children}
        </Suspense>
      </MainLayout>
    </ProtectedRoute>
  )
}

export function AppRoutes() {
  return (
    <Suspense fallback={<SplashScreen />}>
      <Routes>
        {/* Public / Auth Routes */}
        <Route
          path={ROUTE_PATHS.WELCOME}
          element={
            <PublicOnlyRoute>
              <WelcomePage />
            </PublicOnlyRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.SIGN_IN}
          element={
            <PublicOnlyRoute>
              <SignInPage />
            </PublicOnlyRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.SIGN_UP}
          element={
            <PublicOnlyRoute>
              <SignUpPage />
            </PublicOnlyRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.FORGOT_PASSWORD}
          element={
            <PublicOnlyRoute>
              <ForgotPasswordPage />
            </PublicOnlyRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.RESET_PASSWORD}
          element={
            <PublicOnlyRoute>
              <ResetPasswordPage />
            </PublicOnlyRoute>
          }
        />

        {/* Post-Signup Onboarding Routes (Learner-only) */}
        <Route
          path={ROUTE_PATHS.ONBOARDING_INTERESTS}
          element={
            <ProtectedRoute allowedRoles={['learner']}>
              <InterestsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.ONBOARDING_GOALS}
          element={
            <ProtectedRoute allowedRoles={['learner']}>
              <GoalsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path={ROUTE_PATHS.ONBOARDING_PLAN_READY}
          element={
            <ProtectedRoute allowedRoles={['learner']}>
              <PlanReadyPage />
            </ProtectedRoute>
          }
        />

        {/* Role-Based Dashboard (Learner Dashboard vs Guest Dashboard) */}
        <Route
          path={ROUTE_PATHS.HOME}
          element={
            <AppPageShell roles={['learner', 'guest']}>
              <DashboardPage />
            </AppPageShell>
          }
        />

        {/* Guest + Learner Routes */}
        <Route
          path={ROUTE_PATHS.EXPLORE}
          element={
            <AppPageShell roles={['learner', 'guest']} fallback="grid">
              <ExplorePage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.COURSE_DETAILS}
          element={
            <AppPageShell roles={['learner', 'guest']}>
              <CourseDetailsPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.HELP}
          element={
            <AppPageShell roles={['learner', 'guest']}>
              <HelpSupportPage />
            </AppPageShell>
          }
        />

        {/* Learner-Only Protected Routes: Learning, Courses, Player, Notes & Quiz */}
        <Route
          path={ROUTE_PATHS.LEARNING}
          element={
            <AppPageShell roles={['learner']} fallback="grid">
              <MyLearningPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.CURRICULUM}
          element={
            <AppPageShell roles={['learner']}>
              <CurriculumPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.COURSE_LEARN}
          element={
            <AppPageShell roles={['learner']}>
              <InteractiveLearningPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.LESSON_NOTES}
          element={
            <AppPageShell roles={['learner']}>
              <LessonNotesPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.QUIZ}
          element={
            <AppPageShell roles={['learner']}>
              <QuizPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.QUIZ_RESULTS}
          element={
            <AppPageShell roles={['learner']}>
              <QuizResultsPage />
            </AppPageShell>
          }
        />

        {/* Learner-Only Workspace Routes */}
        <Route
          path={ROUTE_PATHS.ANALYTICS}
          element={
            <AppPageShell roles={['learner']}>
              <AnalyticsPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.PLANNER}
          element={
            <AppPageShell roles={['learner']}>
              <StudyPlannerPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.RECOMMENDATIONS}
          element={
            <AppPageShell roles={['learner']}>
              <AiRecommendationsPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.AI_ASSISTANT}
          element={
            <AppPageShell roles={['learner']}>
              <AiAssistantPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.ACHIEVEMENTS}
          element={
            <AppPageShell roles={['learner']}>
              <AchievementsPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.NOTIFICATIONS}
          element={
            <AppPageShell roles={['learner']}>
              <NotificationsPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.LEARNING_PATH}
          element={
            <AppPageShell roles={['learner']}>
              <LearningPathPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.SKILLS}
          element={
            <AppPageShell roles={['learner']}>
              <SkillsPage />
            </AppPageShell>
          }
        />

        {/* Learner-Only Profile & Settings Routes */}
        <Route
          path={ROUTE_PATHS.PROFILE}
          element={
            <AppPageShell roles={['learner']}>
              <ProfilePage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.PROFILE_EDIT}
          element={
            <AppPageShell roles={['learner']}>
              <EditProfilePage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.PROFILE_PHOTO}
          element={
            <AppPageShell roles={['learner']}>
              <ProfilePhotoPage />
            </AppPageShell>
          }
        />
        <Route
          path={ROUTE_PATHS.SETTINGS}
          element={
            <AppPageShell roles={['learner']}>
              <SettingsPage />
            </AppPageShell>
          }
        />

        {/* Fallback */}
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </Suspense>
  )
}
