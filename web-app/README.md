# LearnAI — Smart E-Learning Web Application

A responsive React + TypeScript + Vite web application providing feature parity with the **LearnAI Android** Jetpack Compose app (`elearning2`), connected directly to the shared PHP backend (`E_LEARNING_BE`) and MySQL database (`elearning_db`).

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Technology Stack](#2-technology-stack)
3. [System Architecture](#3-system-architecture)
4. [Folder Structure](#4-folder-structure)
5. [Android & Web Feature Comparison](#5-android--web-feature-comparison)
6. [API Integration Documentation](#6-api-integration-documentation)
7. [Database Integration Overview](#7-database-integration-overview)
8. [AI, SLM & RAG Integration Details](#8-ai-slm--rag-integration-details)
9. [Installation & Execution Instructions](#9-installation--execution-instructions)
10. [Environment Variable Configuration](#10-environment-variable-configuration)
11. [Production Deployment Instructions](#11-production-deployment-instructions)
12. [Testing & Verification Report](#12-testing--verification-report)
13. [Known Limitations](#13-known-limitations)

---

## 1. Project Overview

**LearnAI** is an interactive e-learning platform enabling learners to discover courses, watch structured video lessons with synced transcripts and resources, take lesson notes, complete graded quizzes, plan weekly study sessions, earn badges/certificates, and interact with an AI study companion and personalized course recommendation engine.

Both the **Android Kotlin/Compose app** and this **React Web application** operate on the **same single source of truth**:
- **Backend**: PHP REST endpoints hosted at `c:\xampp\htdocs\E_LEARNING_BE`
- **Database**: MySQL `elearning_db`
- **Media Storage**: Uploaded profile avatars (`upload/profiles/`) and course videos/thumbnails (`upload/videos/`, `upload/courses/`) served directly by Apache.

---

## 2. Technology Stack

| Layer | Technology | Version / Notes |
| :--- | :--- | :--- |
| **UI Framework** | React | `^19.3.1` with functional components, hooks, `React.lazy`, `React.memo` |
| **Language** | TypeScript | `~7.0.2` (strict mode, `noUnusedLocals`, `verbatimModuleSyntax`) |
| **Build Tool** | Vite | `^8.4.0` with dev proxy (`/api` → `http://localhost/E_LEARNING_BE`) |
| **Styling** | Tailwind CSS | `^4.3.5` (`@tailwindcss/vite`) + Plus Jakarta Sans / Inter typography |
| **Routing** | React Router DOM | `^7.18.7` (route guards + lazy-loaded route chunks) |
| **HTTP Client** | Axios | `^1.22.0` (centralized client, auth header, FormData support, error normalization) |
| **Icons** | Lucide React | `^1.87.0` |
| **Linter** | Oxlint | `^1.94.0` |
| **Backend (Shared)** | PHP 8.2 + PDO | Apache (XAMPP) serving JSON REST APIs |
| **Database (Shared)** | MySQL (`elearning_db`) | Relational schema shared seamlessly with Android |

---

## 3. System Architecture

```mermaid
flowchart LR
  subgraph Clients["Cross-Platform Clients"]
    A["Android App (Jetpack Compose)"]
    W["React Web App (Vite + TS)"]
  end

  subgraph Proxy["Development Proxy / Prod Rewrite"]
    P["/api/* -> http://localhost/E_LEARNING_BE/*"]
  end

  subgraph Backend["Shared PHP Backend (E_LEARNING_BE)"]
    AUTH["auth/*"]
    COURSES["courses/*, enrollment/*, lessons/*"]
    ASSESS["quiz/*, notes/*, planner/*"]
    INSIGHTS["analytics/*, achievements/*, notifications/*"]
    AI["ai/chat.php & recommendations/*"]
    PROFILE["profile/* & upload/*"]
  end

  DB[("MySQL: elearning_db")]

  A -->|"HttpURLConnection"| Backend
  W -->|"Axios (/api)"| Proxy --> Backend
  Backend <-->|"PDO"| DB
```

### Key Architectural Principles
- **Zero Duplicate Backend**: No PHP files, SQLite stores, or server business logic exist inside `web-app`.
- **Unified Auth & Session Lifecycle**: `AuthContext` persists active session metadata in `localStorage`, validates saved tokens on boot via `validate_session.php`, handles Axios-dispatched `learnai:session-expired` events, and clears cached session storage on logout.
- **Role-Based Access Control (`ProtectedRoute` & `PublicOnlyRoute`)**:
  - `learner`: Full access to dashboards, courses, video player, notes, quizzes, analytics, planner, AI companion, recommendations, achievements, notifications, profile CRUD, photo upload, and settings.
  - `guest`: Read-only access to the Guest Catalog Dashboard, Explore search/filtering, Course Details overview, and Help & Support; mutations and learner workspace routes prompt sign-in.

---

## 4. Folder Structure

```text
web-app/
├── .env                         # Active local environment variables
├── .env.example                 # Template environment configuration
├── index.html                   # HTML shell + font imports
├── package.json                 # Dependencies and scripts (dev, build, lint, preview)
├── tsconfig.json / tsconfig.app.json
├── vite.config.ts               # Vite configuration + /api proxy to XAMPP PHP backend
└── src/
    ├── App.tsx                  # Root BrowserRouter, AuthProvider, ToastProvider
    ├── index.css                # Tailwind v4 tokens, smooth transitions, print rules
    ├── main.tsx                 # React entry point
    ├── components/
    │   ├── common/              # AppLogo, ConfirmDialog, DashboardStates, LoadingSpinner, SplashScreen, StatusBadge
    │   └── dashboard/           # CategoryChart, CourseCard, WeeklyActivityChart
    ├── hooks/                   # useAuth, useDebounce, useToast
    ├── layouts/                 # AuthLayout, MainLayout (responsive sidebar + mobile/tablet drawer)
    ├── pages/
    │   ├── NotFoundPage.tsx
    │   ├── auth/                # WelcomePage, SignInPage, SignUpPage, ForgotPasswordPage, ResetPasswordPage
    │   ├── courses/             # ExplorePage, CourseDetailsPage, CurriculumPage, MyLearningPage,
    │   │                        # VideoLessonPage, LessonNotesPage, QuizPage, QuizResultsPage
    │   ├── dashboard/           # DashboardPage, LearnerDashboardPage, GuestDashboardPage
    │   ├── onboarding/          # InterestsPage, GoalsPage, PlanReadyPage
    │   ├── profile/             # ProfilePage, EditProfilePage, ProfilePhotoPage, SettingsPage, HelpSupportPage
    │   └── workspace/           # AiAssistantPage, AiRecommendationsPage, AnalyticsPage, StudyPlannerPage,
    │                            # AchievementsPage, NotificationsPage, LearningPathPage, SkillsPage
    ├── routes/                  # AppRoutes (React.lazy + Suspense), ProtectedRoute, PublicOnlyRoute, routePaths
    ├── services/                # apiClient, apiError, endpoints, and 12 domain API service modules
    ├── store/                   # AuthContext, ToastContext
    ├── types/                   # TypeScript interfaces (auth, course, learning, common)
    └── utils/                   # formatters, storage, url (resolveBackendUrl), validation
```

---

## 5. Android & Web Feature Comparison

| Feature / Module | Android Screen(s) | Web Route & Page | Backend Endpoint(s) | Status / Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Welcome & Guest Entry** | `welcome`, `splash` | `/welcome` (`WelcomePage`) | Session validation via `validate_session.php` | Full parity |
| **Sign In & Sign Up** | `signin`, `signup` | `/signin`, `/signup` (`SignInPage`, `SignUpPage`) | `auth/login.php`, `auth/signup.php` | Full real-DB parity (Android's mocked Google button intentionally omitted) |
| **Forgot & Reset Password** | `forgotpassword`, `resetpassword` | `/forgot-password`, `/reset-password` | `auth/forgot_password.php`, `auth/reset_password.php` | Full parity (`forgot_password.php` returns `reset_token` directly) |
| **Post-Signup Onboarding** | `interests`, `goals`, `planready`, `onboarding` | `/onboarding/interests`, `/onboarding/goals`, `/onboarding/plan-ready` | `profile/update_profile.php` | Full parity |
| **Learner & Guest Dashboards** | `home`, `main` | `/` (`LearnerDashboardPage`, `GuestDashboardPage`) | `profile/get_profile.php`, `analytics/*`, `enrollment/*`, `courses/*`, `planner/*`, `notifications/*`, `achievements/*`, `recommendations/*` | Full parity + role separation |
| **Course Discovery & Search** | `explore`, `search` | `/explore` (`ExplorePage`) | `courses/get_courses.php`, `bookmark_course.php`, `enroll_course.php`, `recommendations.php` | Full parity + debounced URL-synced `?q=` search |
| **Course Overview & Curriculum** | `coursedetails`, `curriculum` | `/courses/:courseId`, `/courses/:courseId/curriculum` | `courses/get_course_details.php`, `lessons/get_course_lessons.php` | Full parity |
| **My Learning** | `mylearning` | `/learning` (`MyLearningPage`) | `enrollment/get_enrolled_courses.php` | Full parity (`All`, `Currently Learning`, `Completed`) |
| **Video Player & Lesson Flow** | `videolesson` | `/courses/:courseId/learn/:lessonId?` | `lessons/get_lesson.php`, `update_progress.php`, `complete_lesson.php` | HTML5 `<video>`, resume timestamp, `0.75x–2x` speed, fullscreen, Transcript/Notes/Resources tabs |
| **Lesson Notes CRUD** | `lessonnotes` | `/courses/:courseId/notes` (`LessonNotesPage`) | `notes/get_notes.php`, `add_note.php`, `delete_note.php` | Full parity + confirmation dialog on delete |
| **Course Quiz & Results** | `quiz`, `quizresults` | `/courses/:courseId/quiz`, `/courses/:courseId/quiz/results` | `quiz/get_quiz.php`, `quiz/submit_quiz.php` | Server-side grading & score breakdown |
| **AI Study Companion** | `aiassistant` | `/ai-assistant` (`AiAssistantPage`) | `ai/chat.php` | Full parity + formatted replies, error retry, sessionStorage tab thread |
| **AI Recommendations** | `airecommendations` | `/recommendations` (`AiRecommendationsPage`) | `recommendations/recommendations.php` | Full parity + interactive contextual `course_id` filter & next-lesson card |
| **Analytics & Weekly Chart** | `analytics` | `/analytics` (`AnalyticsPage`) | `analytics/get_analytics.php` | Full parity (`This week`, `This month`, `All time`) |
| **Study Planner** | `planner` | `/planner` (`StudyPlannerPage`) | `planner/get_planner.php`, `schedule_session.php` | Full parity |
| **Achievements & Certificates** | `achievements` | `/achievements` (`AchievementsPage`) | `achievements/get_achievements.php` | Badges, printable PDF certificate (`@media print`), Web Share / clipboard export |
| **Notifications** | `notifications` | `/notifications` (`NotificationsPage`) | `notifications/get_notifications.php`, `mark_read.php` | `All`/`Unread` filters + single/bulk mark read |
| **Learning Path & Skills** | `learningpath`, `skills` | `/learning-path`, `/skills` | Aggregated from `get_profile.php`, `get_enrolled_courses.php`, `get_analytics.php`, `recommendations.php` | Full parity |
| **Profile, Photo & Settings** | `profile`, `settings`, `help` | `/profile`, `/profile/edit`, `/profile/photo`, `/settings`, `/help` | `profile/get_profile.php`, `update_profile.php`, `profile_upload.php` | Multipart upload (`JPG`/`PNG`/`WEBP` ≤ 5MB), remove photo, local browser toggles |

---

## 6. API Integration Documentation

All HTTP traffic goes through [apiClient.ts](file:///c:/Users/SCAD%20LAB/AndroidStudioProjects/elearning2/web-app/src/services/apiClient.ts) using `VITE_API_BASE_URL` (`/api` in local dev, rewritten by Vite to `VITE_BACKEND_URL`). Endpoints are centralized in [endpoints.ts](file:///c:/Users/SCAD%20LAB/AndroidStudioProjects/elearning2/web-app/src/services/endpoints.ts):

| Service File | Endpoint Path | Method | Purpose |
| :--- | :--- | :--- | :--- |
| `authService.ts` | `/auth/signup.php`, `/auth/login.php`, `/auth/logout.php` | `POST` | Registration, token login, token invalidation |
| `authService.ts` | `/auth/validate_session.php` | `GET` | Session token check (`?user_id=...&token=...`) |
| `authService.ts` | `/auth/forgot_password.php`, `/auth/reset_password.php` | `POST` | Account lookup & password reset |
| `profileService.ts` | `/profile/get_profile.php` | `GET` | Fetch learner profile (`?user_id=...`) |
| `profileService.ts` | `/profile/update_profile.php` | `POST` | Update name, email, goals, interests, commitment, reminders |
| `profileService.ts` | `/profile/profile_upload.php` | `POST` | Multipart photo upload (`user_id`, `photo`) or removal (`action=remove`) |
| `courseService.ts` | `/courses/get_courses.php`, `/courses/get_course_details.php` | `GET` | Catalog list, search/category filter, and course metadata |
| `courseService.ts` | `/courses/bookmark_course.php` | `POST` | Toggle bookmark status |
| `enrollmentService.ts` | `/enrollment/get_enrolled_courses.php` | `GET` | Enrolled courses & overall completion progress |
| `enrollmentService.ts` | `/enrollment/enroll_course.php`, `update_lesson_progress.php` | `POST` | Enroll in course & update progress |
| `lessonService.ts` | `/lessons/get_course_lessons.php`, `/lessons/get_lesson.php` | `GET` | Modules/lessons tree & individual lesson details/video/notes |
| `lessonService.ts` | `/lessons/update_progress.php`, `/lessons/complete_lesson.php` | `POST` | Video playback position sync & lesson completion progression |
| `quizService.ts` | `/quiz/get_quiz.php`, `/quiz/submit_quiz.php` | `GET` / `POST` | Fetch quiz questions & submit answers for server-side grading |
| `notesService.ts` | `/notes/get_notes.php`, `/notes/add_note.php`, `/notes/delete_note.php` | `GET` / `POST` | Lesson notes CRUD |
| `plannerService.ts` | `/planner/get_planner.php`, `/planner/schedule_session.php` | `GET` / `POST` | Read weekly commitment & schedule study sessions |
| `notificationsService.ts` | `/notifications/get_notifications.php`, `/notifications/mark_read.php` | `GET` / `POST` | Grouped notification feed & read state updates |
| `achievementsService.ts` | `/achievements/get_achievements.php` | `GET` | Earned badges, certificate info & next milestone |
| `analyticsService.ts` | `/analytics/get_analytics.php` | `GET` | Weekly study stats, streak, quiz accuracy & activity bars |
| `aiService.ts` | `/recommendations/recommendations.php` | `GET` | Personalized ranked course & contextual next-lesson recommendations |
| `aiService.ts` | `/ai/chat.php` | `POST` | Submit AI study companion prompt & save turn in DB |

### Important Integration Notes
- **XAMPP Apache `Authorization` Header**: Apache strips `Authorization` headers on `GET` requests by default; therefore `validate_session.php` passes `user_id` and `token` as query parameters cleanly matching the backend contract.
- **Media Resolution**: Relative paths stored in MySQL (`upload/profiles/...`, `upload/courses/...`, `upload/videos/...`) are resolved via `resolveBackendUrl()` (`${VITE_BACKEND_URL}/${relativePath}`).

---

## 7. Database Integration Overview

Connected via PDO in `c:\xampp\htdocs\E_LEARNING_BE\config\config.php` (`mysql:host=localhost;dbname=elearning_db;charset=utf8mb4`):

- `users`: Account credentials, `auth_token`, and `token_expires_at`
- `user_profiles` & legacy `profiles`: Profile details, career goals, interests, weekly commitment, `personalization_settings`, `learning_reminders`, and `profile_photo`
- `courses`, `course_modules`, `course_lessons`: Course catalog, modular curriculum, video file paths, transcripts, notes, and resources
- `user_enrollments`, `user_lesson_progress`: Enrollments, bookmarks, completion status, and video resume timestamps (`last_position_seconds`)
- `quizzes`, `user_quiz_results`: Course quiz bank and graded submission history
- `user_notes`: User-created timestamped lesson notes
- `study_planner`: Weekly goal commitments and scheduled study sessions
- `notifications`: User/system notification feed (`TODAY` / `YESTERDAY` / `EARLIER`)
- `user_achievements`, `user_analytics`, `user_skills`: Earned badges, weekly chart metrics, streaks, and user skill rows
- `ai_conversations`: Stored AI chat turns (`sender` = `'user'` / `'ai'`)

---

## 8. AI, SLM & RAG Integration Details

An end-to-end audit of both the PHP backend and Android project confirmed the exact AI capabilities present (no external LLM keys, neural SLMs, or vector RAG systems were invented):

1. **AI Study Companion (`POST /ai/chat.php`)**:
   - Implemented as a server-side deterministic rule/keyword PHP engine backed by MySQL `ai_conversations`.
   - Routes queries across UX/Design, AI/Prompt Engineering, Quizzes, Study Streaks/Habits, and general study guidance.
   - `AiAssistantPage.tsx` provides quick-prompt chips, formatted multi-part responses, topic badges, copy-to-clipboard, loading indicators, error handling with **Retry Query**, and per-user `sessionStorage` tab continuity (complementing server-side `INSERT` persistence).
2. **Multi-Factor Personalized Recommendation & Next-Lesson Engine (`GET /recommendations/recommendations.php`)**:
   - Ranks courses from `65%` to `99%` using four weighted components:
     1. **Interest & Category Matching** (up to 40 pts)
     2. **Skill-Level Matching** (up to 25 pts)
     3. **Learning History & Progress Synergy** (up to 20 pts, plus a **15-pt contextual boost** for `course_id`)
     4. **Course Popularity & Quality** (up to 15 pts)
   - Computes `recommended_next_lesson` from sequential lesson links / incomplete lesson progress when `course_id` is supplied.
3. **SLM / Vector RAG Status**:
   - Neither `E_LEARNING_BE` nor `elearning2/app` contains a neural SLM runtime (e.g., TFLite, MediaPipe, ONNX, Ollama) or embedding/vector RAG pipeline; terms such as `RAG` and `embeddings` appear only as educational syllabus content inside the course catalog.

---

## 9. Installation & Execution Instructions

### Prerequisites
- **XAMPP** running **Apache** and **MySQL** (`http://localhost/E_LEARNING_BE` accessible, `elearning_db` imported/seeded via `setup_database.php`)
- **Node.js** (v18+ / v20+) and **npm**

### Running Locally in Development
```powershell
cd "c:\Users\SCAD LAB\AndroidStudioProjects\elearning2\web-app"
npm.cmd install
npm.cmd run dev -- --port 5173 --strictPort
```
Open `http://localhost:5173` in your browser.

### Useful Scripts
- `npm.cmd run dev` — Start Vite development server with `/api` proxy to XAMPP PHP
- `npm.cmd run build` — Run TypeScript type-checking (`tsc -b`) and build optimized production bundle (`dist/`)
- `npm.cmd run lint` — Run `oxlint` across all TypeScript/TSX source files
- `npm.cmd run preview` — Preview built `dist/` bundle locally

---

## 10. Environment Variable Configuration

Configured via `.env` (see `.env.example`):

```env
VITE_APP_NAME=LearnAI
VITE_BACKEND_URL=http://localhost/E_LEARNING_BE
VITE_API_BASE_URL=/api
```

| Variable | Description | Default |
| :--- | :--- | :--- |
| `VITE_APP_NAME` | Application branding name | `LearnAI` |
| `VITE_BACKEND_URL` | Origin URL of the PHP backend (used by Vite proxy target and `resolveBackendUrl` media URLs) | `http://localhost/E_LEARNING_BE` |
| `VITE_API_BASE_URL` | Base path used by Axios (`apiClient.ts`) | `/api` |

---

## 11. Production Deployment Instructions

1. **Build the Static Bundle**:
   ```powershell
   cd "c:\Users\SCAD LAB\AndroidStudioProjects\elearning2\web-app"
   npm.cmd run build
   ```
   This emits optimized static assets into `web-app/dist/`.

2. **Deploy Frontend & Configure API Routing**:
   - **Option A — Same-origin Apache / Nginx hosting (Recommended)**:
     - Host `dist/*` under your web root (e.g., `/learnai/` or `https://your-domain.com/`).
     - Set `.env` prior to build with `VITE_BACKEND_URL=https://your-domain.com/E_LEARNING_BE` and either:
       - Set `VITE_API_BASE_URL=https://your-domain.com/E_LEARNING_BE` directly (CORS headers are already sent by `E_LEARNING_BE/config/config.php`), **or**
       - Configure an Apache `ProxyPass /api http://localhost/E_LEARNING_BE` / Nginx `location /api/` rewrite to keep `/api` cleanly mapped.
     - Configure SPA fallback routing (`RewriteRule ^ index.html [L]` in Apache `.htaccess` or `try_files $uri /index.html;` in Nginx) so deep links like `/courses/c1` or `/profile/edit` resolve properly on hard reload.

---

## 12. Testing & Verification Report

| Verification Check | Scope & Method | Observed Result |
| :--- | :--- | :--- |
| **TypeScript & Production Build** | `npm.cmd run build` (`tsc -b && vite build`) | Passed cleanly (code-split lazy route chunks, main entry ~375 kB, zero errors). |
| **Static Linting** | `npm.cmd run lint` (`oxlint`) | Passed cleanly (**0 warnings, 0 errors**). |
| **SPA Route Availability** | HTTP `GET` across all 30 routes on `http://localhost:5173` | Passed (`200 OK` on all 30 routes). |
| **Authentication & Session Flow** | Live `login.php`, `validate_session.php`, `forgot_password.php`, `reset_password.php`, `logout.php` via Vite proxy | Passed (`loginOk: true`, `validateOk: true`, `logoutOk: true`). |
| **Cross-Platform Sync (Web ↔ Android Contracts)** | Synthetic test learner (`user_id=20`): created note, enrollment, bookmark, planner session, multipart PNG upload via Web (`/api/*`); read via Android endpoint contracts; updated profile, note, quiz via Android contracts; verified updated data & dynamic AI re-ranking on Web; cleaned up synthetic records. | Passed across all bi-directional checks; 0 duplicate backend/DB files in `web-app`. |
| **Android Unit Tests** | `.\gradlew.bat testDebugUnitTest --offline` in `elearning2` | `BUILD SUCCESSFUL`. |
| **AI Endpoints Verification** | Project-specific prompt testing across all 5 keyword branches in `ai/chat.php`, empty-message `400` validation, and `recommendations.php` general vs contextual (`course_id=ai1`) scoring | Passed (`200` on valid topic prompts, `400` on blank prompt, `ai1` boosted to `99%` with `recommended_next_lesson`). |

---

## 13. Known Limitations

1. **Headless Browser DOM Automation Unavailable**: Chrome DevTools remote debugging (`DevToolsActivePort`) was unavailable in the test environment, and `adb devices` showed zero connected Android emulators/physical devices; live verification relied on production compilation, static analysis, Gradle unit tests, Vite HMR checks, and live HTTP integration suites against the running Apache/MySQL server.
2. **Backend Scope Constraints (Existing PHP Contracts Unmodified)**:
   - `ai/chat.php` only supports `POST` (`ai_conversations` inserts); no backend `GET` history endpoint exists to reload older messages across browsers/devices.
   - `study_planner` supports creating and reading scheduled sessions (`get_planner.php`, `schedule_session.php`) but exposes no `DELETE` or reminder-toggle endpoint for saved sessions.
   - `user_skills` has no `GET` endpoint; `SkillsPage.tsx` derives mastery bars from live enrollments, `skills_list`, and quiz accuracy.
   - Browser-only toggles (`Lesson Media Preloading`, `Study Streak Highlights` on Settings) persist in `localStorage` because no corresponding MySQL columns exist.
   - `auth/forgot_password.php` returns `reset_token` directly rather than dispatching email/SMS OTPs, and Google OAuth sign-in is not implemented on the backend (the Android placeholder Google buttons were omitted to avoid mock authentication).
