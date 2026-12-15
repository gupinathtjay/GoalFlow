import React, { useMemo, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { ChevronLeft, ChevronRight, LogIn, RefreshCw, Sparkles } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { NavItemPref, defaultNavItems } from '../types/models';
import { GoalFlowIcon } from './IconResolver';
import { ActiveFocusTimerBanner, SyncStatusBadge, ToastBanner } from './SyncAndTimerBar';

function routeToPath(item: NavItemPref): string {
  if (item.destinationType === 'CATEGORY') {
    return `/studio/${encodeURIComponent(item.routeOrCategoryId)}`;
  }
  switch (item.routeOrCategoryId) {
    case 'dashboard':
    case 'home':
      return '/';
    case 'planners':
    case 'planner':
      return '/planners';
    case 'studio':
      return '/studio';
    case 'analytics':
      return '/analytics';
    case 'more':
      return '/more';
    case 'goals':
      return '/goals';
    case 'tasks':
      return '/tasks';
    case 'calendar':
      return '/calendar';
    case 'history':
      return '/history';
    case 'settings':
      return '/settings';
    default:
      return '/';
  }
}

export const Layout: React.FC = () => {
  const {
    isDemo,
    profile,
    navigationPreferences,
    resetDemoData,
    signInGoogle,
    firebaseConfigured,
    showToast,
  } = useGoalFlow();
  const [collapsed, setCollapsed] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  const mobileNavItems = useMemo(() => {
    const visible = (navigationPreferences?.items ?? defaultNavItems())
      .filter((i) => i.visible)
      .sort((a, b) => a.order - b.order)
      .slice(0, 5);
    return visible.length > 0 ? visible : defaultNavItems();
  }, [navigationPreferences]);

  const hideBannerOnStudio = location.pathname.startsWith('/studio');

  const desktopExtraLinks = [
    { to: '/goals', label: 'Goals & Habits', icon: 'flag' },
    { to: '/tasks', label: 'Tasks', icon: 'tasks' },
    { to: '/calendar', label: 'Calendar', icon: 'calendar' },
    { to: '/history', label: 'Session History', icon: 'history' },
    { to: '/import-export', label: 'Import / Export', icon: 'import_export' },
    { to: '/nav-customizer', label: 'Customize Nav', icon: 'tune' },
    { to: '/settings', label: 'Settings', icon: 'tune' },
  ];

  return (
    <div className="min-h-screen flex bg-slate-50 dark:bg-slate-950 text-slate-900 dark:text-slate-100">
      {/* Desktop collapsible sidebar */}
      <aside
        className={`hidden md:flex flex-col shrink-0 border-r border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 transition-all duration-200 no-print ${
          collapsed ? 'w-20' : 'w-64'
        }`}
      >
        <div className="p-4 flex items-center justify-between border-b border-slate-100 dark:border-slate-800">
          <div className="flex items-center gap-2.5 overflow-hidden">
            <div className="h-9 w-9 rounded-xl bg-blue-600 text-white flex items-center justify-center shrink-0 font-bold">
              <Sparkles className="w-5 h-5" />
            </div>
            {!collapsed && (
              <div className="min-w-0">
                <p className="font-bold text-base leading-tight truncate">GoalFlow</p>
                <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate">V4 Sync Ecosystem</p>
              </div>
            )}
          </div>
          <button
            type="button"
            onClick={() => setCollapsed((c) => !c)}
            className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 text-slate-500"
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            {collapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronLeft className="w-4 h-4" />}
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto p-3 space-y-1">
          <p className={`px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-400 ${collapsed ? 'hidden' : ''}`}>
            Primary
          </p>
          {mobileNavItems.map((item) => {
            const path = routeToPath(item);
            return (
              <NavLink
                key={item.id}
                to={path}
                end={path === '/'}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition ${
                    isActive
                      ? 'bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`
                }
              >
                <GoalFlowIcon name={item.iconName} className="w-5 h-5 shrink-0" />
                {!collapsed && <span className="truncate">{item.label}</span>}
              </NavLink>
            );
          })}

          <div className="pt-3 mt-3 border-t border-slate-100 dark:border-slate-800 space-y-1">
            <p className={`px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-slate-400 ${collapsed ? 'hidden' : ''}`}>
              Workspace
            </p>
            {desktopExtraLinks.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3 py-2 rounded-xl text-sm font-medium transition ${
                    isActive
                      ? 'bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`
                }
              >
                <GoalFlowIcon name={link.icon} className="w-4 h-4 shrink-0" />
                {!collapsed && <span className="truncate">{link.label}</span>}
              </NavLink>
            ))}
          </div>
        </nav>

        <div className="p-3 border-t border-slate-100 dark:border-slate-800 space-y-2">
          <div className={`flex items-center ${collapsed ? 'justify-center' : 'justify-between'}`}>
            {!collapsed && (
              <div className="min-w-0">
                <p className="text-xs font-semibold truncate">{profile?.displayName || 'GoalFlow User'}</p>
                <p className="text-[11px] text-slate-500 truncate">{profile?.email || ''}</p>
              </div>
            )}
            <SyncStatusBadge />
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top bar on mobile */}
        <header className="md:hidden sticky top-0 z-30 bg-white/90 dark:bg-slate-900/90 backdrop-blur border-b border-slate-200 dark:border-slate-800 px-4 py-3 flex items-center justify-between no-print">
          <button type="button" onClick={() => navigate('/')} className="flex items-center gap-2">
            <div className="h-8 w-8 rounded-lg bg-blue-600 text-white flex items-center justify-center">
              <Sparkles className="w-4 h-4" />
            </div>
            <span className="font-bold text-base">GoalFlow</span>
          </button>
          <SyncStatusBadge />
        </header>

        <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-6 py-5 pb-24 md:pb-8">
          {isDemo && (
            <div className="mb-4 rounded-2xl border border-indigo-200 dark:border-indigo-800 bg-indigo-50/80 dark:bg-indigo-950/40 px-4 py-3 flex flex-wrap items-center justify-between gap-3 no-print">
              <div className="text-sm">
                <span className="font-semibold text-indigo-800 dark:text-indigo-200">Interactive Demo Mode</span>
                <span className="text-indigo-700/80 dark:text-indigo-300/80 ml-2">
                  Explore 13 starter goals &amp; Activity Studio locally.
                </span>
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => resetDemoData()}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-white dark:bg-slate-800 px-3 py-1.5 text-xs font-semibold text-slate-700 dark:text-slate-200 border border-slate-200 dark:border-slate-700 hover:bg-slate-50"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  Reset Demo
                </button>
                <button
                  type="button"
                  onClick={() =>
                    firebaseConfigured
                      ? signInGoogle()
                      : showToast('Configure Firebase Web env vars in web/.env to sign in with Google')
                  }
                  className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 hover:bg-blue-700 px-3 py-1.5 text-xs font-semibold text-white"
                >
                  <LogIn className="w-3.5 h-3.5" />
                  Sign In with Google
                </button>
              </div>
            </div>
          )}

          {!hideBannerOnStudio && <ActiveFocusTimerBanner />}
          <Outlet />
        </main>
      </div>

      {/* Mobile customizable 5-slot Bottom Navigation Bar */}
      <nav
        aria-label="Primary mobile navigation"
        className="md:hidden fixed bottom-0 inset-x-0 z-40 bg-white/95 dark:bg-slate-900/95 backdrop-blur border-t border-slate-200 dark:border-slate-800 grid no-print"
        style={{ gridTemplateColumns: `repeat(${mobileNavItems.length}, minmax(0, 1fr))` }}
      >
        {mobileNavItems.map((item) => {
          const path = routeToPath(item);
          return (
            <NavLink
              key={item.id}
              to={path}
              end={path === '/'}
              className={({ isActive }) =>
                `flex flex-col items-center justify-center py-2 px-1 min-h-[56px] text-[11px] font-medium transition ${
                  isActive ? 'text-blue-600 dark:text-blue-400' : 'text-slate-500 dark:text-slate-400'
                }`
              }
            >
              <GoalFlowIcon name={item.iconName} className="w-5 h-5 mb-0.5" />
              <span className="truncate max-w-full px-1">{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <ToastBanner />
    </div>
  );
};
