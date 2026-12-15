import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppProvider, useGoalFlow } from './context/AppContext';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { OnboardingPage } from './pages/OnboardingPage';

const DashboardPage = lazy(() => import('./pages/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const PlannersPage = lazy(() => import('./pages/PlannersPage').then((m) => ({ default: m.PlannersPage })));
const ActivityStudioPage = lazy(() => import('./pages/ActivityStudioPage').then((m) => ({ default: m.ActivityStudioPage })));
const CategoryDetailPage = lazy(() => import('./pages/CategoryDetailPage').then((m) => ({ default: m.CategoryDetailPage })));
const SessionHistoryPage = lazy(() => import('./pages/SessionHistoryPage').then((m) => ({ default: m.SessionHistoryPage })));
const NavCustomizerPage = lazy(() => import('./pages/NavCustomizerPage').then((m) => ({ default: m.NavCustomizerPage })));
const GoalsHabitsPage = lazy(() => import('./pages/GoalsHabitsPage').then((m) => ({ default: m.GoalsHabitsPage })));
const TasksPage = lazy(() => import('./pages/TasksPage').then((m) => ({ default: m.TasksPage })));
const CalendarPage = lazy(() => import('./pages/CalendarPage').then((m) => ({ default: m.CalendarPage })));
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage').then((m) => ({ default: m.AnalyticsPage })));
const ImportExportPage = lazy(() => import('./pages/ImportExportPage').then((m) => ({ default: m.ImportExportPage })));
const SettingsPage = lazy(() => import('./pages/SettingsPage').then((m) => ({ default: m.SettingsPage })));
const MoreHubPage = lazy(() => import('./pages/MoreHubPage').then((m) => ({ default: m.MoreHubPage })));

const PageLoader: React.FC = () => (
  <div className="py-12 text-center text-sm text-slate-500 dark:text-slate-400">Loading workspace…</div>
);

const AppRoutes: React.FC = () => {
  const { loading, ready, isAuthenticated, isDemo, settings } = useGoalFlow();

  if (loading) return <PageLoader />;
  if (!ready || (!isAuthenticated && !isDemo)) return <LoginPage />;
  if (isAuthenticated && !settings.onboardingCompleted) return <OnboardingPage />;

  return (
    <Suspense fallback={<PageLoader />}>
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/planners" element={<PlannersPage />} />
          <Route path="/studio" element={<ActivityStudioPage />} />
          <Route path="/studio/:categoryId" element={<CategoryDetailPage />} />
          <Route path="/history" element={<SessionHistoryPage />} />
          <Route path="/nav-customizer" element={<NavCustomizerPage />} />
          <Route path="/goals" element={<GoalsHabitsPage />} />
          <Route path="/tasks" element={<TasksPage />} />
          <Route path="/calendar" element={<CalendarPage />} />
          <Route path="/analytics" element={<AnalyticsPage />} />
          <Route path="/import-export" element={<ImportExportPage />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/more" element={<MoreHubPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </Suspense>
  );
};

export const App: React.FC = () => (
  <AppProvider>
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  </AppProvider>
);

export default App;
