import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, User } from 'firebase/auth';
import {
  ActiveTimerSession,
  ActivityCategory,
  ActivitySession,
  ActivityTarget,
  DailyRecord,
  DailySummaryDoc,
  Goal,
  MonthlySummaryDoc,
  NavigationPreferences,
  ReminderItem,
  SubActivity,
  SyncStatusState,
  TaskItem,
  UserProfile,
  UserSettings,
  WeeklyPlan,
  WeeklySummaryDoc,
  YearlyPlan,
  defaultNavItems,
} from '../types/models';
import { getWebFirebase, isFirebaseWebConfigured, signInWithGoogleWeb, signOutWeb } from '../lib/firebase';
import { DemoWebRepository, FirestoreWebRepository, GoalFlowWebRepository } from '../data/repository';
import { todayDateString } from '../lib/calendar';
import {
  DailySummary,
  GuitarAnalytics,
  RecentActivityItem,
  StreakAnalyticsSummary,
  buildRecentActivity,
  computeGuitarAnalytics,
  computeStreaks,
  computeTimerElapsedSeconds,
  evaluateDay,
  resolveEffectiveDailyTargetSeconds,
} from '../lib/deterministic';

export interface WorkspaceState {
  ready: boolean;
  loading: boolean;
  error: string | null;
  isDemo: boolean;
  isAuthenticated: boolean;
  firebaseConfigured: boolean;
  userId: string;
  profile: UserProfile | null;
  settings: UserSettings;
  goals: Goal[];
  records: DailyRecord[];
  recordsByKey: Map<string, DailyRecord>;
  tasks: TaskItem[];
  yearlyPlans: YearlyPlan[];
  weeklyPlans: WeeklyPlan[];
  reminders: ReminderItem[];
  todayDate: string;
  todaySummary: DailySummary;
  streakSummary: StreakAnalyticsSummary;
  guitarAnalytics: GuitarAnalytics;
  recentActivity: RecentActivityItem[];
  activityCategories: ActivityCategory[];
  activeTimer: ActiveTimerSession | null;
  activeTimerElapsedSeconds: number;
  recentSessions: ActivitySession[];
  activityTargets: ActivityTarget[];
  navigationPreferences: NavigationPreferences;
  dailySummaries: DailySummaryDoc[];
  weeklySummaries: WeeklySummaryDoc[];
  monthlySummaries: MonthlySummaryDoc[];
  syncStatus: SyncStatusState;
  toast: string | null;
}

interface AppContextValue extends WorkspaceState {
  repo: GoalFlowWebRepository;
  enterDemoMode: () => void;
  signInGoogle: () => Promise<void>;
  signOut: () => Promise<void>;
  clearToast: () => void;
  showToast: (msg: string) => void;
  completeOnboarding: (useStarterTemplate: boolean) => Promise<void>;
  logDailyProgress: (
    date: string,
    goal: Goal,
    actualValue: number,
    notes?: string,
    practiceTags?: string[],
    checklistDoneIndices?: number[]
  ) => Promise<void>;
  startCategoryTimer: (category: ActivityCategory, subActivity?: SubActivity | null, notes?: string) => Promise<void>;
  pauseCategoryTimer: () => Promise<void>;
  resumeCategoryTimer: () => Promise<void>;
  finishCategoryTimer: (notesOverride?: string | null) => Promise<void>;
  cancelCategoryTimer: () => Promise<void>;
  updateActiveTimerNotes: (notes: string) => Promise<void>;
  logManualSession: (
    category: ActivityCategory,
    subActivity: SubActivity | null,
    date: string,
    durationSeconds: number,
    notes: string
  ) => Promise<void>;
  updateCategoryDailyTarget: (category: ActivityCategory, dailyTargetSeconds: number) => Promise<void>;
  resetDemoData: () => Promise<void>;
}

const DEFAULT_SETTINGS: UserSettings = {
  userId: 'demo',
  themeMode: 'SYSTEM',
  timezoneId: Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC',
  restDays: [7],
  showWeeklySummary: true,
  showRecentActivity: true,
  onboardingCompleted: true,
  lowDataMode: false,
  migrationVersion: 4,
};

const AppContext = createContext<AppContextValue | null>(null);

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [authUser, setAuthUser] = useState<User | null>(null);
  const [authInitialized, setAuthInitialized] = useState<boolean>(!isFirebaseWebConfigured);
  const [isDemoMode, setIsDemoMode] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [settings, setSettings] = useState<UserSettings | null>(null);
  const [goals, setGoals] = useState<Goal[]>([]);
  const [records, setRecords] = useState<DailyRecord[]>([]);
  const [tasks, setTasks] = useState<TaskItem[]>([]);
  const [yearlyPlans, setYearlyPlans] = useState<YearlyPlan[]>([]);
  const [weeklyPlans, setWeeklyPlans] = useState<WeeklyPlan[]>([]);
  const [reminders, setReminders] = useState<ReminderItem[]>([]);
  const [categories, setCategories] = useState<ActivityCategory[]>([]);
  const [activeTimer, setActiveTimer] = useState<ActiveTimerSession | null>(null);
  const [activeTimerElapsedSeconds, setActiveTimerElapsedSeconds] = useState<number>(0);
  const [recentSessions, setRecentSessions] = useState<ActivitySession[]>([]);
  const [targets, setTargets] = useState<ActivityTarget[]>([]);
  const [navPrefs, setNavPrefs] = useState<NavigationPreferences>({
    id: 'mobile',
    userId: 'demo',
    items: defaultNavItems(),
    favoriteCategoryIds: [],
    version: 1,
  });
  const [dailySummaries, setDailySummaries] = useState<DailySummaryDoc[]>([]);
  const [weeklySummaries, setWeeklySummaries] = useState<WeeklySummaryDoc[]>([]);
  const [monthlySummaries, setMonthlySummaries] = useState<MonthlySummaryDoc[]>([]);
  const [syncStatus, setSyncStatus] = useState<SyncStatusState>('SYNCED');

  const demoRepoRef = useRef<DemoWebRepository | null>(null);
  if (!demoRepoRef.current) demoRepoRef.current = new DemoWebRepository();

  const fb = useMemo(() => getWebFirebase(), []);
  const firestoreRepo = useMemo(() => (fb ? new FirestoreWebRepository(fb.db) : null), [fb]);

  useEffect(() => {
    if (!fb) {
      setAuthInitialized(true);
      return;
    }
    return onAuthStateChanged(fb.auth, (user) => {
      setAuthUser(user);
      if (user) setIsDemoMode(false);
      setAuthInitialized(true);
    });
  }, [fb]);

  const activeRepo: GoalFlowWebRepository =
    authUser && firestoreRepo ? firestoreRepo : demoRepoRef.current!;
  const activeUid = authUser ? authUser.uid : 'demo';
  const lowDataFlag = settings?.lowDataMode ?? false;
  const tzFlag = settings?.timezoneId || Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';

  useEffect(() => {
    if (!authInitialized) return;
    if (!authUser && !isDemoMode) return;

    let unsub: (() => void) | null = null;
    let cancelled = false;

    const run = async () => {
      try {
        if (!activeRepo.isDemo && authUser) {
          await activeRepo.ensureUserInitialized(
            authUser.uid,
            authUser.displayName || 'GoalFlow Member',
            authUser.email || '',
            Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'
          );
        }
        if (cancelled) return;
        unsub = activeRepo.subscribeWorkspace(activeUid, lowDataFlag, tzFlag, {
          onProfile: setProfile,
          onSettings: setSettings,
          onGoals: setGoals,
          onRecords: setRecords,
          onTasks: setTasks,
          onYearlyPlans: setYearlyPlans,
          onWeeklyPlans: setWeeklyPlans,
          onReminders: setReminders,
          onCategories: setCategories,
          onActiveTimer: setActiveTimer,
          onRecentSessions: setRecentSessions,
          onTargets: setTargets,
          onNavPrefs: setNavPrefs,
          onDailySummaries: setDailySummaries,
          onWeeklySummaries: setWeeklySummaries,
          onMonthlySummaries: setMonthlySummaries,
          onSyncStatus: setSyncStatus,
        });
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : 'Failed to initialize workspace');
      }
    };

    run();
    return () => {
      cancelled = true;
      unsub?.();
    };
  }, [authInitialized, authUser, isDemoMode, activeRepo, activeUid, lowDataFlag, tzFlag]);

  // UI-only 500ms ticker for active focus timer (zero Firestore writes on tick)
  useEffect(() => {
    setActiveTimerElapsedSeconds(computeTimerElapsedSeconds(activeTimer, Date.now()));
    if (!activeTimer || activeTimer.state !== 'RUNNING') return;
    const id = window.setInterval(() => {
      setActiveTimerElapsedSeconds(computeTimerElapsedSeconds(activeTimer, Date.now()));
    }, 500);
    return () => window.clearInterval(id);
  }, [activeTimer]);

  // Apply theme mode to <html>
  const effectiveSettings: UserSettings = useMemo(
    () =>
      settings ?? {
        ...DEFAULT_SETTINGS,
        userId: activeUid,
        onboardingCompleted: activeRepo.isDemo,
      },
    [settings, activeUid, activeRepo.isDemo]
  );

  useEffect(() => {
    const root = document.documentElement;
    const prefersDark = window.matchMedia?.('(prefers-color-scheme: dark)').matches;
    const dark =
      effectiveSettings.themeMode === 'DARK' ||
      (effectiveSettings.themeMode === 'SYSTEM' && prefersDark);
    root.classList.toggle('dark', dark);
  }, [effectiveSettings.themeMode]);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    window.setTimeout(() => setToast((cur) => (cur === msg ? null : cur)), 3200);
  }, []);

  const todayDate = todayDateString(effectiveSettings.timezoneId);
  const recordsByKey = useMemo(() => new Map(records.map((r) => [`${r.date}_${r.goalId}`, r])), [records]);
  const todaySummary = useMemo(
    () => evaluateDay(todayDate, todayDate, goals, recordsByKey, effectiveSettings),
    [todayDate, goals, recordsByKey, effectiveSettings]
  );
  const streakSummary = useMemo(
    () => computeStreaks(todayDate, goals, records, effectiveSettings),
    [todayDate, goals, records, effectiveSettings]
  );
  const guitarAnalytics = useMemo(
    () => computeGuitarAnalytics(todayDate, goals, records),
    [todayDate, goals, records]
  );
  const recentActivity = useMemo(() => buildRecentActivity(records, tasks), [records, tasks]);

  const value: AppContextValue = {
    ready: Boolean(authInitialized && (authUser || isDemoMode)),
    loading: !authInitialized,
    error,
    isDemo: activeRepo.isDemo,
    isAuthenticated: Boolean(authUser),
    firebaseConfigured: isFirebaseWebConfigured,
    userId: activeUid,
    profile,
    settings: effectiveSettings,
    goals,
    records,
    recordsByKey,
    tasks,
    yearlyPlans,
    weeklyPlans,
    reminders,
    todayDate,
    todaySummary,
    streakSummary,
    guitarAnalytics,
    recentActivity,
    activityCategories: categories,
    activeTimer,
    activeTimerElapsedSeconds,
    recentSessions,
    activityTargets: targets,
    navigationPreferences: navPrefs,
    dailySummaries,
    weeklySummaries,
    monthlySummaries,
    syncStatus,
    toast,
    repo: activeRepo,
    enterDemoMode: () => {
      setError(null);
      setIsDemoMode(true);
    },
    signInGoogle: async () => {
      try {
        await signInWithGoogleWeb();
        setIsDemoMode(false);
      } catch (e) {
        showToast(e instanceof Error ? e.message : 'Google Sign-In failed');
      }
    },
    signOut: async () => {
      if (activeRepo.isDemo) setIsDemoMode(false);
      else await signOutWeb();
    },
    clearToast: () => setToast(null),
    showToast,
    completeOnboarding: async (useStarterTemplate) => {
      await activeRepo.completeOnboarding(activeUid, useStarterTemplate, todayDate);
    },
    logDailyProgress: async (date, goal, actualValue, notes = '', practiceTags = [], checklistDoneIndices = []) => {
      const target = Math.max(1, goal.dailyTarget);
      await activeRepo.upsertDailyRecord(activeUid, {
        id: `${date}_${goal.id}`,
        userId: activeUid,
        date,
        goalId: goal.id,
        goalTitleSnapshot: goal.title,
        trackingType: goal.trackingType,
        targetValue: target,
        actualValue: Math.max(0, actualValue),
        completed: actualValue >= target,
        notes,
        practiceTags,
        checklistDoneIndices,
      });
    },
    startCategoryTimer: async (category, subActivity = null, notes = '') => {
      try {
        const targetSec =
          subActivity && subActivity.targetSeconds > 0
            ? subActivity.targetSeconds
            : resolveEffectiveDailyTargetSeconds(category, targets, todayDate);
        await activeRepo.startTimerSession(activeUid, category, subActivity, targetSec, notes);
        showToast(`Focus timer started for ${subActivity?.name ?? category.name}`);
      } catch (e) {
        showToast(e instanceof Error ? e.message : 'Could not start timer');
      }
    },
    pauseCategoryTimer: async () => {
      await activeRepo.pauseTimerSession(activeUid);
    },
    resumeCategoryTimer: async () => {
      await activeRepo.resumeTimerSession(activeUid);
    },
    finishCategoryTimer: async (notesOverride = null) => {
      try {
        const sess = await activeRepo.finishTimerSession(activeUid, todayDate, notesOverride);
        showToast(`Logged focus session to ${sess.categoryNameSnapshot}`);
      } catch (e) {
        showToast(e instanceof Error ? e.message : 'Could not finish session');
      }
    },
    cancelCategoryTimer: async () => {
      await activeRepo.cancelTimerSession(activeUid);
      showToast('Timer discarded');
    },
    updateActiveTimerNotes: async (notes) => {
      await activeRepo.updateActiveTimerNotes(activeUid, notes);
    },
    logManualSession: async (category, subActivity, date, durationSeconds, notes) => {
      const targetSec =
        subActivity && subActivity.targetSeconds > 0
          ? subActivity.targetSeconds
          : resolveEffectiveDailyTargetSeconds(category, targets, date);
      await activeRepo.logManualActivitySession(activeUid, category, subActivity, date, durationSeconds, targetSec, notes);
      showToast(`Logged manual session to ${subActivity?.name ?? category.name}`);
    },
    updateCategoryDailyTarget: async (category, dailyTargetSeconds) => {
      await activeRepo.saveActivityTarget(activeUid, {
        id: `${category.id}_${todayDate}`,
        userId: activeUid,
        categoryId: category.id,
        effectiveFromDate: todayDate,
        dailyTargetSeconds: Math.max(0, Math.min(86400, dailyTargetSeconds)),
        weeklyTargetSeconds: category.weeklyTargetSeconds ?? null,
        monthlyTargetSeconds: category.monthlyTargetSeconds ?? null,
      });
      showToast(`Target updated effective ${todayDate}`);
    },
    resetDemoData: async () => {
      if (activeRepo.resetDemoData) {
        await activeRepo.resetDemoData();
        showToast('Demo data reset to default starter workspace');
      }
    },
  };

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
};

export function useGoalFlow(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useGoalFlow must be used within AppProvider');
  return ctx;
}
