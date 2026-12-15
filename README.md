# GoalFlow V4 — Cross-Platform Goal, Habit & Activity Productivity Ecosystem

GoalFlow V4 is a lightweight, deterministic personal productivity ecosystem comprising a **native Android app** (Kotlin + Jetpack Compose Material 3) and a **companion Web app** (`/web`, React + TypeScript + Vite + Tailwind CSS) synchronized in near real time through a shared **Firebase** backend (Google Authentication + Cloud Firestore).

## Core Features

- **Google Authentication + Interactive Demo Mode**:
  - **Android**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`).
  - **Web**: Google Sign-In via Firebase Auth popup (`GoogleAuthProvider`).
  - **Demo Mode**: Full offline local sandbox on both platforms with all 13 starter goals and starter Activity Studio categories.
- **13 Starter Goals + Unlimited Custom Goals**:
  - Preserves all 13 starter goals (including **#13: Guitar Practice – 30 Minutes Daily**) plus unlimited custom goals/habits across `BOOLEAN`, `DURATION`, `QUANTITY`, `NUMERIC`, `PERCENTAGE`, and `CHECKLIST` tracking types.
- **Activity Studio & Cross-Device Single-Active Stopwatch**:
  - Unlimited nested Activity Categories (`Study`, `Guitar`, `Reading`, `Writing` seeded as editable starters) and Sub-Activities with effective-dated daily targets, active-session stopwatch state (`IDLE` / `RUNNING` / `PAUSED`) stored in `timers/active`, manual time logging, and session history.
- **Customizable Navigation (`navigationPreferences/mobile`)**:
  - Default 5-slot mobile bar (`Home`, `Planner`, `Studio`, `Analytics`, `More`) with live preview, tab renaming, icon picker, reordering, category shortcut pinning, hide/show toggles, and Restore Defaults synced via Firestore.
- **Deterministic Calculations (`/shared/deterministic-vectors.json`)**:
  - Shared integer-second stopwatch math, leap-year/calendar helpers (`100`/`400` rule), goal completion clamping, and rest-day-protected streaks verified identically across Kotlin and TypeScript.
- **Lightweight Architecture & Low Data Mode**:
  - Offline persistent caches on both platforms, `Low Data Mode` toggle in Settings (scopes active real-time listeners to 35 days and 20 recent sessions), zero AI/LLM dependencies, pure SVG charts (`SvgCharts.tsx`) on Web, and pure CSV/JSON/Print-PDF portability.

## Shared Firebase Backend (`users/{userId}/...`)

- **Project ID**: `gen-lang-client-0002689836`
- **Named Firestore Database**: `ai-studio-android-goalflow-a5db57c0-f0f1-41db-a978-203d041fb86a`
- **Collections**:
  - `users/{userId}` — Profile (`userId`, `displayName`, `email`, `photoLocalUri`)
  - `users/{userId}/settings/preferences` — Theme mode (`SYSTEM`/`LIGHT`/`DARK`), timezone, onboarding flags, rest days, `lowDataMode`
  - `users/{userId}/navigationPreferences/mobile` — Customizable tabs & pinned categories
  - `users/{userId}/goals/{goalId}` & `dailyRecords/{date}_{goalId}`
  - `users/{userId}/activityCategories/{categoryId}`, `subActivities/{subId}`, `activitySessions/{sessionId}`, `activityDailySummaries/{date}_{categoryId}`
  - `users/{userId}/timers/active` — Cross-device active stopwatch state
  - `users/{userId}/tasks/{taskId}`, `yearlyPlans/{year}`, `weeklyPlans/{weekKey}`, `notifications/{notificationId}`
- Security rules in `firestore.rules` enforce strict `request.auth.uid == userId` isolation, field allowlists, and deterministic schema bounds.

## Web Companion App Setup (`/web`)

1. Open **Firebase Console -> Project Settings -> Your apps** for project `gen-lang-client-0002689836` and register a **Web app** (if not already registered).
2. Copy `/web/.env.example` to `/web/.env` and fill in `VITE_FIREBASE_API_KEY` and `VITE_FIREBASE_APP_ID` (the shared project ID, auth domain, sender ID, storage bucket, and named database ID are pre-filled).
3. Under **Firebase Console -> Authentication -> Settings -> Authorized domains**, ensure `localhost` and your Hosting domain are authorized for Google Sign-In.
4. Install dependencies, run tests, and build or preview locally:
   ```bash
   npm --prefix web install
   npm --prefix web test
   npm --prefix web run dev
   npm --prefix web run build
   ```
5. Deploy Web Hosting (from `/web`, or deploy root `firestore.indexes.json` from `/`):
   ```bash
   cd web && firebase deploy --only hosting --project gen-lang-client-0002689836
   ```

## Verification Results

- **Android Build (`compile_applet`)**: Succeeded cleanly (`app/build.gradle.kts` / `com.aistudio.goalflow.qxkpvm`).
- **Android Deterministic & Unit Tests**:
  ```bash
  gradle :app:testDebugUnitTest --tests com.example.DeterministicVectorsTest --tests com.example.ExampleUnitTest
  ```
  Passed cleanly (`BUILD SUCCESSFUL`). *(Note: `ExampleRobolectricTest` requires downloading Android SDK 36 artifacts, which is unavailable in offline build containers.)*
- **Web Tests & Production Bundle (`npm --prefix web test && npm --prefix web run build`)**:
  - Vitest: `1 passed (1)`, `6 passed (6)` (`src/__tests__/deterministic.test.ts`).
  - `tsc -b` + `vite build`: Built cleanly in `10.79s` with lazy-loaded route chunks (`dist/index.html` 0.88 kB, CSS 30.86 kB / 6.00 kB gz, entry JS 124.44 kB / 31.10 kB gz, page chunks 3.54–22.75 kB).
- **Firestore Security Rules**: `firestore.rules` deployed and validated against `firestore.test.js` (`FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`).
