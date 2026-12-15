import {
  Firestore,
  collection,
  deleteField,
  doc,
  getDoc,
  getDocs,
  limit,
  onSnapshot,
  orderBy,
  query,
  runTransaction,
  serverTimestamp,
  startAfter,
  where,
  writeBatch,
  setDoc,
  updateDoc,
  deleteDoc,
} from 'firebase/firestore';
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
  SessionPageResult,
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
import { addDays, todayDateString } from '../lib/calendar';
import {
  computeTimerElapsedSeconds,
  rebuildDailyWeeklyMonthlySummaries,
  resolveEffectiveDailyTargetSeconds,
} from '../lib/deterministic';
import {
  create13StarterGoals,
  createDefaultReminders,
  createStarterActivityCategories,
  createStarterSubActivities,
  generateDemoActivitySessions,
  generateDemoRecords,
  generateDemoTasks,
} from '../lib/starterData';

export interface WorkspaceListeners {
  onProfile: (p: UserProfile | null) => void;
  onSettings: (s: UserSettings | null) => void;
  onGoals: (g: Goal[]) => void;
  onRecords: (r: DailyRecord[]) => void;
  onTasks: (t: TaskItem[]) => void;
  onYearlyPlans: (y: YearlyPlan[]) => void;
  onWeeklyPlans: (w: WeeklyPlan[]) => void;
  onReminders: (r: ReminderItem[]) => void;
  onCategories: (c: ActivityCategory[]) => void;
  onActiveTimer: (t: ActiveTimerSession | null) => void;
  onRecentSessions: (s: ActivitySession[]) => void;
  onTargets: (t: ActivityTarget[]) => void;
  onNavPrefs: (n: NavigationPreferences) => void;
  onDailySummaries: (d: DailySummaryDoc[]) => void;
  onWeeklySummaries: (w: WeeklySummaryDoc[]) => void;
  onMonthlySummaries: (m: MonthlySummaryDoc[]) => void;
  onSyncStatus: (s: SyncStatusState) => void;
}

export interface GoalFlowWebRepository {
  readonly isDemo: boolean;
  ensureUserInitialized(userId: string, displayName: string, email: string, defaultTimezone: string): Promise<void>;
  completeOnboarding(userId: string, useStarterTemplate: boolean, startDate: string): Promise<void>;
  subscribeWorkspace(
    userId: string,
    lowDataMode: boolean,
    timezoneId: string,
    listeners: WorkspaceListeners
  ): () => void;
  subscribeSubActivities(userId: string, categoryId: string, cb: (subs: SubActivity[]) => void): () => void;

  updateProfile(userId: string, displayName: string, photoLocalUri: string | null): Promise<void>;
  updateSettings(userId: string, settings: UserSettings): Promise<void>;
  saveGoal(userId: string, goal: Goal): Promise<void>;
  reorderGoals(userId: string, goals: Goal[]): Promise<void>;
  setGoalStatus(userId: string, goalId: string, status: Goal['status']): Promise<void>;
  deleteGoal(userId: string, goalId: string, retainHistory: boolean): Promise<void>;
  upsertDailyRecord(userId: string, record: DailyRecord): Promise<void>;
  saveTask(userId: string, task: TaskItem): Promise<void>;
  toggleTaskCompleted(userId: string, taskId: string, completed: boolean): Promise<void>;
  deleteTask(userId: string, taskId: string): Promise<void>;
  saveYearlyPlan(userId: string, plan: YearlyPlan): Promise<void>;
  saveWeeklyPlan(userId: string, plan: WeeklyPlan): Promise<void>;
  saveReminder(userId: string, rem: ReminderItem): Promise<void>;
  toggleReminder(userId: string, remId: string, enabled: boolean): Promise<void>;
  deleteReminder(userId: string, remId: string): Promise<void>;
  importData(
    userId: string,
    newGoals: Goal[],
    newRecords: DailyRecord[],
    existingRecordIds: Set<string>
  ): Promise<number>;

  saveActivityCategory(userId: string, cat: ActivityCategory): Promise<void>;
  reorderActivityCategories(userId: string, categories: ActivityCategory[]): Promise<void>;
  setActivityCategoryStatus(userId: string, catId: string, status: ActivityCategory['status']): Promise<void>;
  deleteActivityCategory(userId: string, catId: string, retainSessions: boolean): Promise<void>;

  saveSubActivity(userId: string, sub: SubActivity): Promise<void>;
  reorderSubActivities(userId: string, categoryId: string, list: SubActivity[]): Promise<void>;
  setSubActivityStatus(userId: string, categoryId: string, subId: string, status: SubActivity['status']): Promise<void>;
  deleteSubActivity(userId: string, categoryId: string, subId: string): Promise<void>;

  saveActivityTarget(userId: string, target: ActivityTarget): Promise<void>;

  startTimerSession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<void>;
  pauseTimerSession(userId: string): Promise<void>;
  resumeTimerSession(userId: string): Promise<void>;
  updateActiveTimerNotes(userId: string, notes: string): Promise<void>;
  finishTimerSession(userId: string, todayDate: string, notesOverride: string | null): Promise<ActivitySession>;
  cancelTimerSession(userId: string): Promise<void>;
  logManualActivitySession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    dateString: string,
    durationSeconds: number,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<ActivitySession>;
  updateActivitySession(userId: string, session: ActivitySession): Promise<void>;
  deleteActivitySession(userId: string, session: ActivitySession): Promise<void>;
  loadActivitySessionsPage(
    userId: string,
    categoryId: string | null,
    pageLimit: number,
    cursorSessionId: string | null
  ): Promise<SessionPageResult>;
  saveNavigationPreferences(userId: string, prefs: NavigationPreferences): Promise<void>;
  restoreDefaultNavigationPreferences(userId: string): Promise<void>;
  rebuildAllSummaries(userId: string, todayDate: string): Promise<number>;
  resetDemoData?(): Promise<void>;
}

const DEMO_STORAGE_KEY = 'goalflow_v4_demo_state';

interface DemoSnapshot {
  profile: UserProfile;
  settings: UserSettings;
  goals: Goal[];
  records: DailyRecord[];
  tasks: TaskItem[];
  yearlyPlans: YearlyPlan[];
  weeklyPlans: WeeklyPlan[];
  reminders: ReminderItem[];
  categories: ActivityCategory[];
  subActivities: SubActivity[];
  activeTimer: ActiveTimerSession | null;
  sessions: ActivitySession[];
  targets: ActivityTarget[];
  navPrefs: NavigationPreferences;
  dailySummaries: DailySummaryDoc[];
  weeklySummaries: WeeklySummaryDoc[];
  monthlySummaries: MonthlySummaryDoc[];
}

function createInitialDemoSnapshot(): DemoSnapshot {
  const tz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
  const today = todayDateString(tz);
  const startDate = addDays(today, -45);
  const goals = create13StarterGoals('demo', startDate);
  const records = generateDemoRecords(goals, today);
  const tasks = generateDemoTasks(today);
  const categories = createStarterActivityCategories('demo', startDate);
  const subActivities = createStarterSubActivities('demo');
  const sessions = generateDemoActivitySessions(today, categories, subActivities);
  const settings: UserSettings = {
    userId: 'demo',
    themeMode: 'SYSTEM',
    timezoneId: tz,
    restDays: [7],
    showWeeklySummary: true,
    showRecentActivity: true,
    onboardingCompleted: true,
    lowDataMode: false,
    migrationVersion: 4,
  };
  const rebuilt = rebuildDailyWeeklyMonthlySummaries('demo', today, goals, records, sessions, settings);
  return {
    profile: { uid: 'demo', displayName: 'Alex (Demo)', email: 'demo@goalflow.local' },
    settings,
    goals,
    records,
    tasks,
    yearlyPlans: [
      {
        id: today.slice(0, 4),
        userId: 'demo',
        year: Number.parseInt(today.slice(0, 4), 10) || 2026,
        focusTheme: 'Deep Consistency & Daily Guitar Mastery',
        targetGoalsCount: goals.length,
        notes: 'Stay consistent on all 13 core habits and ship personal software projects.',
      },
    ],
    weeklyPlans: [],
    reminders: createDefaultReminders('demo'),
    categories,
    subActivities,
    activeTimer: null,
    sessions,
    targets: [],
    navPrefs: { id: 'web', userId: 'demo', items: defaultNavItems(), favoriteCategoryIds: ['cat_study', 'cat_guitar'], version: 1 },
    dailySummaries: rebuilt.daily,
    weeklySummaries: rebuilt.weekly,
    monthlySummaries: rebuilt.monthly,
  };
}

export class DemoWebRepository implements GoalFlowWebRepository {
  readonly isDemo = true;
  private state: DemoSnapshot;
  private listeners: Set<WorkspaceListeners> = new Set();
  private subListeners: Map<string, Set<(subs: SubActivity[]) => void>> = new Map();

  constructor() {
    this.state = this.loadFromSession();
  }

  private loadFromSession(): DemoSnapshot {
    try {
      if (typeof sessionStorage !== 'undefined') {
        const raw = sessionStorage.getItem(DEMO_STORAGE_KEY);
        if (raw) return JSON.parse(raw) as DemoSnapshot;
      }
    } catch {
      // ignore
    }
    return createInitialDemoSnapshot();
  }

  private emitAll() {
    try {
      if (typeof sessionStorage !== 'undefined') {
        sessionStorage.setItem(DEMO_STORAGE_KEY, JSON.stringify(this.state));
      }
    } catch {
      // ignore
    }
    for (const l of this.listeners) {
      this.pushToListener(l);
    }
    for (const [catId, cbs] of this.subListeners.entries()) {
      const subs = this.state.subActivities
        .filter((s) => s.categoryId === catId)
        .sort((a, b) => a.sortOrder - b.sortOrder);
      cbs.forEach((cb) => cb(subs));
    }
  }

  private pushToListener(l: WorkspaceListeners) {
    l.onProfile(this.state.profile);
    l.onSettings(this.state.settings);
    l.onGoals([...this.state.goals].sort((a, b) => a.sortOrder - b.sortOrder));
    l.onRecords(this.state.records);
    l.onTasks(this.state.tasks);
    l.onYearlyPlans(this.state.yearlyPlans);
    l.onWeeklyPlans(this.state.weeklyPlans);
    l.onReminders(this.state.reminders);
    l.onCategories([...this.state.categories].sort((a, b) => a.sortOrder - b.sortOrder));
    l.onActiveTimer(this.state.activeTimer);
    l.onRecentSessions([...this.state.sessions].sort((a, b) => b.startMillis - a.startMillis).slice(0, this.state.settings.lowDataMode ? 20 : 60));
    l.onTargets(this.state.targets);
    l.onNavPrefs(this.state.navPrefs);
    l.onDailySummaries(this.state.dailySummaries);
    l.onWeeklySummaries(this.state.weeklySummaries);
    l.onMonthlySummaries(this.state.monthlySummaries);
    l.onSyncStatus('SYNCED');
  }

  async ensureUserInitialized(): Promise<void> {}

  async completeOnboarding(_userId: string, useStarterTemplate: boolean, startDate: string): Promise<void> {
    if (!useStarterTemplate) {
      this.state.goals = [];
      this.state.records = [];
      this.state.categories = [];
      this.state.subActivities = [];
      this.state.sessions = [];
    } else if (this.state.goals.length === 0) {
      this.state.goals = create13StarterGoals('demo', startDate);
    }
    this.state.settings = { ...this.state.settings, onboardingCompleted: true };
    this.emitAll();
  }

  subscribeWorkspace(_userId: string, _lowDataMode: boolean, _timezoneId: string, listeners: WorkspaceListeners): () => void {
    this.listeners.add(listeners);
    this.pushToListener(listeners);
    return () => {
      this.listeners.delete(listeners);
    };
  }

  subscribeSubActivities(_userId: string, categoryId: string, cb: (subs: SubActivity[]) => void): () => void {
    const set = this.subListeners.get(categoryId) ?? new Set();
    set.add(cb);
    this.subListeners.set(categoryId, set);
    cb(this.state.subActivities.filter((s) => s.categoryId === categoryId).sort((a, b) => a.sortOrder - b.sortOrder));
    return () => {
      set.delete(cb);
    };
  }

  async updateProfile(_userId: string, displayName: string, photoLocalUri: string | null): Promise<void> {
    this.state.profile = { ...this.state.profile, displayName: displayName.trim() || 'Demo User', photoLocalUri };
    this.emitAll();
  }

  async updateSettings(_userId: string, settings: UserSettings): Promise<void> {
    this.state.settings = settings;
    this.emitAll();
  }

  async saveGoal(_userId: string, goal: Goal): Promise<void> {
    const idx = this.state.goals.findIndex((g) => g.id === goal.id);
    if (idx >= 0) this.state.goals[idx] = goal;
    else this.state.goals.push(goal);
    this.emitAll();
  }

  async reorderGoals(_userId: string, goals: Goal[]): Promise<void> {
    const orderMap = new Map(goals.map((g, i) => [g.id, i]));
    this.state.goals = this.state.goals.map((g) => (orderMap.has(g.id) ? { ...g, sortOrder: orderMap.get(g.id)! } : g));
    this.emitAll();
  }

  async setGoalStatus(_userId: string, goalId: string, status: Goal['status']): Promise<void> {
    this.state.goals = this.state.goals.map((g) => (g.id === goalId ? { ...g, status } : g));
    this.emitAll();
  }

  async deleteGoal(_userId: string, goalId: string, retainHistory: boolean): Promise<void> {
    this.state.goals = this.state.goals.filter((g) => g.id !== goalId);
    if (!retainHistory) this.state.records = this.state.records.filter((r) => r.goalId !== goalId);
    this.emitAll();
  }

  async upsertDailyRecord(_userId: string, record: DailyRecord): Promise<void> {
    const idx = this.state.records.findIndex((r) => r.id === record.id);
    if (idx >= 0) this.state.records[idx] = record;
    else this.state.records.push(record);
    this.recomputeSummaries(record.date);
    this.emitAll();
  }

  async saveTask(_userId: string, task: TaskItem): Promise<void> {
    const idx = this.state.tasks.findIndex((t) => t.id === task.id);
    if (idx >= 0) this.state.tasks[idx] = task;
    else this.state.tasks.push(task);
    this.emitAll();
  }

  async toggleTaskCompleted(_userId: string, taskId: string, completed: boolean): Promise<void> {
    this.state.tasks = this.state.tasks.map((t) => (t.id === taskId ? { ...t, completed } : t));
    this.emitAll();
  }

  async deleteTask(_userId: string, taskId: string): Promise<void> {
    this.state.tasks = this.state.tasks.filter((t) => t.id !== taskId);
    this.emitAll();
  }

  async saveYearlyPlan(_userId: string, plan: YearlyPlan): Promise<void> {
    const idx = this.state.yearlyPlans.findIndex((p) => p.id === plan.id);
    if (idx >= 0) this.state.yearlyPlans[idx] = plan;
    else this.state.yearlyPlans.push(plan);
    this.emitAll();
  }

  async saveWeeklyPlan(_userId: string, plan: WeeklyPlan): Promise<void> {
    const idx = this.state.weeklyPlans.findIndex((p) => p.id === plan.id);
    if (idx >= 0) this.state.weeklyPlans[idx] = plan;
    else this.state.weeklyPlans.push(plan);
    this.emitAll();
  }

  async saveReminder(_userId: string, rem: ReminderItem): Promise<void> {
    const idx = this.state.reminders.findIndex((r) => r.id === rem.id);
    if (idx >= 0) this.state.reminders[idx] = rem;
    else this.state.reminders.push(rem);
    this.emitAll();
  }

  async toggleReminder(_userId: string, remId: string, enabled: boolean): Promise<void> {
    this.state.reminders = this.state.reminders.map((r) => (r.id === remId ? { ...r, enabled } : r));
    this.emitAll();
  }

  async deleteReminder(_userId: string, remId: string): Promise<void> {
    this.state.reminders = this.state.reminders.filter((r) => r.id !== remId);
    this.emitAll();
  }

  async importData(_userId: string, newGoals: Goal[], newRecords: DailyRecord[], existingRecordIds: Set<string>): Promise<number> {
    let added = 0;
    for (const g of newGoals) {
      if (!this.state.goals.some((x) => x.id === g.id)) {
        this.state.goals.push(g);
        added++;
      }
    }
    for (const r of newRecords) {
      if (!existingRecordIds.has(r.id) && !this.state.records.some((x) => x.id === r.id)) {
        this.state.records.push(r);
        added++;
      }
    }
    this.recomputeSummaries(todayDateString(this.state.settings.timezoneId));
    this.emitAll();
    return added;
  }

  async saveActivityCategory(_userId: string, cat: ActivityCategory): Promise<void> {
    const idx = this.state.categories.findIndex((c) => c.id === cat.id);
    if (idx >= 0) this.state.categories[idx] = cat;
    else this.state.categories.push(cat);
    this.emitAll();
  }

  async reorderActivityCategories(_userId: string, categories: ActivityCategory[]): Promise<void> {
    const map = new Map(categories.map((c, i) => [c.id, i]));
    this.state.categories = this.state.categories.map((c) => (map.has(c.id) ? { ...c, sortOrder: map.get(c.id)! } : c));
    this.emitAll();
  }

  async setActivityCategoryStatus(_userId: string, catId: string, status: ActivityCategory['status']): Promise<void> {
    this.state.categories = this.state.categories.map((c) => (c.id === catId ? { ...c, status } : c));
    this.emitAll();
  }

  async deleteActivityCategory(_userId: string, catId: string, retainSessions: boolean): Promise<void> {
    this.state.categories = this.state.categories.filter((c) => c.id !== catId);
    this.state.subActivities = this.state.subActivities.filter((s) => s.categoryId !== catId);
    if (!retainSessions) this.state.sessions = this.state.sessions.filter((s) => s.categoryId !== catId);
    this.emitAll();
  }

  async saveSubActivity(_userId: string, sub: SubActivity): Promise<void> {
    const idx = this.state.subActivities.findIndex((s) => s.id === sub.id);
    if (idx >= 0) this.state.subActivities[idx] = sub;
    else this.state.subActivities.push(sub);
    this.emitAll();
  }

  async reorderSubActivities(_userId: string, _catId: string, list: SubActivity[]): Promise<void> {
    const map = new Map(list.map((s, i) => [s.id, i]));
    this.state.subActivities = this.state.subActivities.map((s) => (map.has(s.id) ? { ...s, sortOrder: map.get(s.id)! } : s));
    this.emitAll();
  }

  async setSubActivityStatus(_userId: string, _catId: string, subId: string, status: SubActivity['status']): Promise<void> {
    this.state.subActivities = this.state.subActivities.map((s) => (s.id === subId ? { ...s, status } : s));
    this.emitAll();
  }

  async deleteSubActivity(_userId: string, _catId: string, subId: string): Promise<void> {
    this.state.subActivities = this.state.subActivities.filter((s) => s.id !== subId);
    this.emitAll();
  }

  async saveActivityTarget(_userId: string, target: ActivityTarget): Promise<void> {
    const idx = this.state.targets.findIndex((t) => t.id === target.id);
    if (idx >= 0) this.state.targets[idx] = target;
    else this.state.targets.push(target);
    this.state.categories = this.state.categories.map((c) =>
      c.id === target.categoryId ? { ...c, dailyTargetSeconds: target.dailyTargetSeconds } : c
    );
    this.emitAll();
  }

  async startTimerSession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<void> {
    const existing = this.state.activeTimer;
    if (existing && (existing.state === 'RUNNING' || existing.state === 'PAUSED')) {
      throw new Error(`A focus timer is already active for ${existing.categoryNameSnapshot}. Finish or cancel it first.`);
    }
    const now = Date.now();
    this.state.activeTimer = {
      id: 'current',
      userId,
      categoryId: category.id,
      categoryNameSnapshot: category.name,
      subActivityId: subActivity?.id ?? null,
      subActivityNameSnapshot: subActivity?.name ?? null,
      state: 'RUNNING',
      accumulatedSeconds: 0,
      startedAtMillis: now,
      lastResumedAtMillis: now,
      targetSeconds: effectiveTargetSeconds,
      notes,
      revision: (existing?.revision ?? 0) + 1,
      updatedByDevice: 'web',
    };
    this.emitAll();
  }

  async pauseTimerSession(): Promise<void> {
    const cur = this.state.activeTimer;
    if (!cur || cur.state !== 'RUNNING') return;
    const elapsed = computeTimerElapsedSeconds(cur, Date.now());
    this.state.activeTimer = {
      ...cur,
      state: 'PAUSED',
      accumulatedSeconds: elapsed,
      revision: cur.revision + 1,
      updatedByDevice: 'web',
    };
    this.emitAll();
  }

  async resumeTimerSession(): Promise<void> {
    const cur = this.state.activeTimer;
    if (!cur || cur.state !== 'PAUSED') return;
    this.state.activeTimer = {
      ...cur,
      state: 'RUNNING',
      lastResumedAtMillis: Date.now(),
      revision: cur.revision + 1,
      updatedByDevice: 'web',
    };
    this.emitAll();
  }

  async updateActiveTimerNotes(_userId: string, notes: string): Promise<void> {
    if (!this.state.activeTimer) return;
    this.state.activeTimer = { ...this.state.activeTimer, notes: notes.slice(0, 1000) };
    this.emitAll();
  }

  async finishTimerSession(userId: string, todayDate: string, notesOverride: string | null): Promise<ActivitySession> {
    const cur = this.state.activeTimer;
    if (!cur || (cur.state !== 'RUNNING' && cur.state !== 'PAUSED')) {
      throw new Error('No active timer to finish.');
    }
    const now = Date.now();
    const totalSeconds = Math.max(1, computeTimerElapsedSeconds(cur, now));
    const sess: ActivitySession = {
      id: `sess_${now}`,
      userId,
      date: todayDate,
      categoryId: cur.categoryId,
      categoryNameSnapshot: cur.categoryNameSnapshot,
      subActivityId: cur.subActivityId ?? null,
      subActivityNameSnapshot: cur.subActivityNameSnapshot ?? null,
      startMillis: cur.startedAtMillis,
      endMillis: now,
      actualSeconds: totalSeconds,
      targetSeconds: cur.targetSeconds,
      notes: (notesOverride ?? cur.notes).slice(0, 1000),
      status: 'COMPLETED',
      manualEntry: false,
    };
    this.state.sessions.unshift(sess);
    this.state.activeTimer = null;
    this.syncLinkedGoalForSession(userId, sess);
    this.recomputeSummaries(todayDate);
    this.emitAll();
    return sess;
  }

  async cancelTimerSession(): Promise<void> {
    this.state.activeTimer = null;
    this.emitAll();
  }

  async logManualActivitySession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    dateString: string,
    durationSeconds: number,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<ActivitySession> {
    const now = Date.now();
    const sec = Math.max(60, durationSeconds);
    const sess: ActivitySession = {
      id: `manual_${now}`,
      userId,
      date: dateString,
      categoryId: category.id,
      categoryNameSnapshot: category.name,
      subActivityId: subActivity?.id ?? null,
      subActivityNameSnapshot: subActivity?.name ?? null,
      startMillis: now - sec * 1000,
      endMillis: now,
      actualSeconds: sec,
      targetSeconds: effectiveTargetSeconds,
      notes: notes.slice(0, 1000),
      status: 'COMPLETED',
      manualEntry: true,
    };
    this.state.sessions.unshift(sess);
    this.syncLinkedGoalForSession(userId, sess);
    this.recomputeSummaries(dateString);
    this.emitAll();
    return sess;
  }

  async updateActivitySession(_userId: string, session: ActivitySession): Promise<void> {
    this.state.sessions = this.state.sessions.map((s) => (s.id === session.id ? session : s));
    this.recomputeSummaries(session.date);
    this.emitAll();
  }

  async deleteActivitySession(_userId: string, session: ActivitySession): Promise<void> {
    this.state.sessions = this.state.sessions.filter((s) => s.id !== session.id);
    this.recomputeSummaries(session.date);
    this.emitAll();
  }

  async loadActivitySessionsPage(
    _userId: string,
    categoryId: string | null,
    pageLimit: number,
    cursorSessionId: string | null
  ): Promise<SessionPageResult> {
    const filtered = this.state.sessions
      .filter((s) => !categoryId || s.categoryId === categoryId)
      .sort((a, b) => b.startMillis - a.startMillis);
    const startIdx = cursorSessionId ? Math.max(0, filtered.findIndex((s) => s.id === cursorSessionId) + 1) : 0;
    const slice = filtered.slice(startIdx, startIdx + pageLimit);
    return {
      sessions: slice,
      nextCursorId: slice.length > 0 ? slice[slice.length - 1].id : null,
      hasMore: startIdx + slice.length < filtered.length,
    };
  }

  async saveNavigationPreferences(_userId: string, prefs: NavigationPreferences): Promise<void> {
    this.state.navPrefs = { ...prefs, version: prefs.version + 1 };
    this.emitAll();
  }

  async restoreDefaultNavigationPreferences(userId: string): Promise<void> {
    this.state.navPrefs = {
      id: 'web',
      userId,
      items: defaultNavItems(),
      favoriteCategoryIds: [],
      version: this.state.navPrefs.version + 1,
    };
    this.emitAll();
  }

  async rebuildAllSummaries(_userId: string, todayDate: string): Promise<number> {
    const rebuilt = rebuildDailyWeeklyMonthlySummaries(
      'demo',
      todayDate,
      this.state.goals,
      this.state.records,
      this.state.sessions,
      this.state.settings
    );
    this.state.dailySummaries = rebuilt.daily;
    this.state.weeklySummaries = rebuilt.weekly;
    this.state.monthlySummaries = rebuilt.monthly;
    this.emitAll();
    return rebuilt.daily.length;
  }

  async resetDemoData(): Promise<void> {
    this.state = createInitialDemoSnapshot();
    this.emitAll();
  }

  private syncLinkedGoalForSession(userId: string, sess: ActivitySession) {
    const cat = this.state.categories.find((c) => c.id === sess.categoryId);
    const linkedGoalId = cat?.linkedGoalId;
    if (!linkedGoalId) return;
    const goal = this.state.goals.find((g) => g.id === linkedGoalId);
    if (!goal) return;
    const recId = `${sess.date}_${goal.id}`;
    const existing = this.state.records.find((r) => r.id === recId);
    const addedMinutes = Math.max(1, Math.round(sess.actualSeconds / 60));
    const newActual = (existing?.actualValue ?? 0) + addedMinutes;
    const target = Math.max(1, goal.dailyTarget);
    const updatedRec: DailyRecord = {
      id: recId,
      userId,
      date: sess.date,
      goalId: goal.id,
      goalTitleSnapshot: goal.title,
      trackingType: goal.trackingType,
      targetValue: target,
      actualValue: newActual,
      completed: newActual >= target,
      notes: existing?.notes ? `${existing.notes} • ${sess.notes}`.trim() : sess.notes,
      practiceTags: existing?.practiceTags ?? [],
      checklistDoneIndices: existing?.checklistDoneIndices ?? [],
    };
    const idx = this.state.records.findIndex((r) => r.id === recId);
    if (idx >= 0) this.state.records[idx] = updatedRec;
    else this.state.records.push(updatedRec);
  }

  private recomputeSummaries(todayHint: string) {
    const today = todayDateString(this.state.settings.timezoneId) > todayHint
      ? todayDateString(this.state.settings.timezoneId)
      : todayHint;
    const rebuilt = rebuildDailyWeeklyMonthlySummaries(
      'demo',
      today,
      this.state.goals,
      this.state.records,
      this.state.sessions,
      this.state.settings
    );
    this.state.dailySummaries = rebuilt.daily;
    this.state.weeklySummaries = rebuilt.weekly;
    this.state.monthlySummaries = rebuilt.monthly;
  }
}

export class FirestoreWebRepository implements GoalFlowWebRepository {
  readonly isDemo = false;
  constructor(private readonly db: Firestore) {}

  private userDoc(uid: string) {
    return doc(this.db, 'users', uid);
  }
  private subcol(uid: string, name: string) {
    return collection(this.db, 'users', uid, name);
  }
  private cleanFields(obj: Record<string, unknown>, omitUserId = false): Record<string, unknown> {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(obj)) {
      if (k === 'id' || (omitUserId && k === 'userId') || v === null || v === undefined) continue;
      out[k] = v;
    }
    return out;
  }

  async ensureUserInitialized(
    userId: string,
    displayName: string,
    email: string,
    defaultTimezone: string
  ): Promise<void> {
    const profileRef = this.userDoc(userId);
    const settingsRef = doc(this.subcol(userId, 'settings'), 'preferences');
    const [profileSnap, settingsSnap, catSnap, navSnap] = await Promise.all([
      getDoc(profileRef),
      getDoc(settingsRef),
      getDocs(query(this.subcol(userId, 'activityCategories'), limit(1))),
      getDoc(doc(this.subcol(userId, 'navigationPreferences'), 'mobile')),
    ]);

    const batch = writeBatch(this.db);
    let hasWrites = false;

    if (!profileSnap.exists()) {
      batch.set(profileRef, {
        userId,
        displayName: (displayName || 'GoalFlow Member').slice(0, 80),
        email: email.slice(0, 120),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      hasWrites = true;
    }

    if (!settingsSnap.exists()) {
      batch.set(settingsRef, {
        userId,
        themeMode: 'SYSTEM',
        timezoneId: defaultTimezone || 'UTC',
        restDays: [7],
        showWeeklySummary: true,
        showRecentActivity: true,
        onboardingCompleted: false,
        defaultDashboardTab: 'TODAY',
        lowDataMode: false,
        migrationVersion: 4,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      hasWrites = true;
    } else if (Number(settingsSnap.data()?.migrationVersion ?? 3) < 4) {
      batch.update(settingsRef, {
        migrationVersion: 4,
        updatedAt: serverTimestamp(),
      });
      hasWrites = true;
    }

    if (catSnap.empty) {
      const today = todayDateString(defaultTimezone);
      const cats = createStarterActivityCategories(userId, today);
      const subs = createStarterSubActivities(userId);
      for (const c of cats) {
        batch.set(doc(this.subcol(userId, 'activityCategories'), c.id), {
          ...this.cleanFields(c as unknown as Record<string, unknown>),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      for (const s of subs) {
        batch.set(doc(collection(this.db, 'users', userId, 'activityCategories', s.categoryId, 'subActivities'), s.id), {
          ...this.cleanFields(s as unknown as Record<string, unknown>),
          notes: s.notes ?? '',
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      hasWrites = true;
    }

    if (!navSnap.exists()) {
      batch.set(doc(this.subcol(userId, 'navigationPreferences'), 'mobile'), {
        userId,
        items: defaultNavItems(),
        favoriteCategoryIds: [],
        version: 1,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      hasWrites = true;
    }

    if (hasWrites) await batch.commit();
  }

  async completeOnboarding(userId: string, useStarterTemplate: boolean, startDate: string): Promise<void> {
    const batch = writeBatch(this.db);
    if (useStarterTemplate) {
      const existingGoals = await getDocs(query(this.subcol(userId, 'goals'), limit(1)));
      if (existingGoals.empty) {
        for (const g of create13StarterGoals(userId, startDate)) {
          batch.set(doc(this.subcol(userId, 'goals'), g.id), {
            ...this.cleanFields(g as unknown as Record<string, unknown>),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        }
      }
      const existingCats = await getDocs(query(this.subcol(userId, 'activityCategories'), limit(1)));
      if (existingCats.empty) {
        for (const c of createStarterActivityCategories(userId, startDate)) {
          batch.set(doc(this.subcol(userId, 'activityCategories'), c.id), {
            ...this.cleanFields(c as unknown as Record<string, unknown>),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        }
        for (const s of createStarterSubActivities(userId)) {
          batch.set(
            doc(collection(this.db, 'users', userId, 'activityCategories', s.categoryId, 'subActivities'), s.id),
            {
              ...this.cleanFields(s as unknown as Record<string, unknown>),
              notes: s.notes ?? '',
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp(),
            }
          );
        }
      }
    }
    const settingsRef = doc(this.subcol(userId, 'settings'), 'preferences');
    const settingsSnap = await getDoc(settingsRef);
    if (settingsSnap.exists()) {
      batch.update(settingsRef, { onboardingCompleted: true, migrationVersion: 4, updatedAt: serverTimestamp() });
    } else {
      batch.set(settingsRef, {
        userId,
        themeMode: 'SYSTEM',
        timezoneId: Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC',
        restDays: [7],
        showWeeklySummary: true,
        showRecentActivity: true,
        onboardingCompleted: true,
        defaultDashboardTab: 'TODAY',
        lowDataMode: false,
        migrationVersion: 4,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  }

  subscribeWorkspace(
    userId: string,
    lowDataMode: boolean,
    timezoneId: string,
    listeners: WorkspaceListeners
  ): () => void {
    const unsubs: Array<() => void> = [];
    const today = todayDateString(timezoneId);
    const reportStatus = (fromCache: boolean, pendingWrites: boolean) => {
      if (pendingWrites) listeners.onSyncStatus('SYNCING');
      else if (fromCache && typeof navigator !== 'undefined' && !navigator.onLine) listeners.onSyncStatus('OFFLINE');
      else listeners.onSyncStatus('SYNCED');
    };

    unsubs.push(
      onSnapshot(
        this.userDoc(userId),
        { includeMetadataChanges: true },
        (snap) => {
          reportStatus(snap.metadata.fromCache, snap.metadata.hasPendingWrites);
          if (!snap.exists()) {
            listeners.onProfile(null);
          } else {
            const d = snap.data();
            listeners.onProfile({
              uid: userId,
              displayName: String(d.displayName ?? 'GoalFlow Member'),
              email: String(d.email ?? ''),
              photoLocalUri: d.photoLocalUri ? String(d.photoLocalUri) : null,
            });
          }
        },
        () => listeners.onSyncStatus('SYNC_FAILED')
      )
    );

    unsubs.push(
      onSnapshot(doc(this.subcol(userId, 'settings'), 'preferences'), (snap) => {
        if (!snap.exists()) {
          listeners.onSettings(null);
        } else {
          const d = snap.data();
          listeners.onSettings({
            userId,
            themeMode: (d.themeMode as UserSettings['themeMode']) || 'SYSTEM',
            timezoneId: String(d.timezoneId ?? timezoneId),
            restDays: Array.isArray(d.restDays) ? (d.restDays as number[]) : [7],
            showWeeklySummary: d.showWeeklySummary !== false,
            showRecentActivity: d.showRecentActivity !== false,
            onboardingCompleted: Boolean(d.onboardingCompleted),
            defaultDashboardTab: String(d.defaultDashboardTab ?? 'TODAY'),
            lowDataMode: Boolean(d.lowDataMode),
            migrationVersion: Number(d.migrationVersion ?? 3),
          });
        }
      })
    );

    unsubs.push(
      onSnapshot(query(this.subcol(userId, 'goals'), orderBy('sortOrder', 'asc')), (snap) => {
        listeners.onGoals(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<Goal, 'id' | 'userId'>) }))
        );
      })
    );

    const recFromDate = lowDataMode ? addDays(today, -35) : null;
    const recQuery = recFromDate
      ? query(this.subcol(userId, 'dailyRecords'), where('date', '>=', recFromDate))
      : this.subcol(userId, 'dailyRecords');
    unsubs.push(
      onSnapshot(recQuery, (snap) => {
        listeners.onRecords(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<DailyRecord, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(query(this.subcol(userId, 'tasks'), orderBy('dueDate', 'asc')), (snap) => {
        listeners.onTasks(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<TaskItem, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(this.subcol(userId, 'yearlyPlans'), (snap) => {
        listeners.onYearlyPlans(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<YearlyPlan, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(this.subcol(userId, 'weeklyPlans'), (snap) => {
        listeners.onWeeklyPlans(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<WeeklyPlan, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(this.subcol(userId, 'notifications'), (snap) => {
        listeners.onReminders(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ReminderItem, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(query(this.subcol(userId, 'activityCategories'), orderBy('sortOrder', 'asc')), (snap) => {
        listeners.onCategories(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ActivityCategory, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(
        doc(this.subcol(userId, 'activeSession'), 'current'),
        { includeMetadataChanges: true },
        (snap) => {
          reportStatus(snap.metadata.fromCache, snap.metadata.hasPendingWrites);
          if (!snap.exists()) listeners.onActiveTimer(null);
          else listeners.onActiveTimer({ id: snap.id, userId, ...(snap.data() as Omit<ActiveTimerSession, 'id' | 'userId'>) });
        }
      )
    );

    const sessionLimit = lowDataMode ? 20 : 60;
    unsubs.push(
      onSnapshot(
        query(this.subcol(userId, 'activitySessions'), orderBy('startMillis', 'desc'), limit(sessionLimit)),
        (snap) => {
          listeners.onRecentSessions(
            snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ActivitySession, 'id' | 'userId'>) }))
          );
        }
      )
    );

    unsubs.push(
      onSnapshot(this.subcol(userId, 'activityTargets'), (snap) => {
        listeners.onTargets(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ActivityTarget, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(doc(this.subcol(userId, 'navigationPreferences'), 'mobile'), (snap) => {
        if (!snap.exists()) {
          listeners.onNavPrefs({ id: 'mobile', userId, items: defaultNavItems(), favoriteCategoryIds: [], version: 1 });
        } else {
          const d = snap.data();
          listeners.onNavPrefs({
            id: snap.id,
            userId,
            items: Array.isArray(d.items) && d.items.length > 0 ? (d.items as NavigationPreferences['items']) : defaultNavItems(),
            favoriteCategoryIds: Array.isArray(d.favoriteCategoryIds) ? (d.favoriteCategoryIds as string[]) : [],
            version: Number(d.version ?? 1),
          });
        }
      })
    );

    const dailySumFrom = addDays(today, lowDataMode ? -35 : -90);
    unsubs.push(
      onSnapshot(
        query(this.subcol(userId, 'dailySummaries'), where('date', '>=', dailySumFrom), orderBy('date', 'asc')),
        (snap) => {
          listeners.onDailySummaries(
            snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<DailySummaryDoc, 'id' | 'userId'>) }))
          );
        }
      )
    );

    unsubs.push(
      onSnapshot(query(this.subcol(userId, 'weeklySummaries'), orderBy('weekKey', 'desc'), limit(26)), (snap) => {
        listeners.onWeeklySummaries(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<WeeklySummaryDoc, 'id' | 'userId'>) }))
        );
      })
    );

    unsubs.push(
      onSnapshot(query(this.subcol(userId, 'monthlySummaries'), orderBy('monthKey', 'desc'), limit(12)), (snap) => {
        listeners.onMonthlySummaries(
          snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<MonthlySummaryDoc, 'id' | 'userId'>) }))
        );
      })
    );

    return () => {
      unsubs.forEach((u) => u());
    };
  }

  subscribeSubActivities(userId: string, categoryId: string, cb: (subs: SubActivity[]) => void): () => void {
    return onSnapshot(
      query(collection(this.db, 'users', userId, 'activityCategories', categoryId, 'subActivities'), orderBy('sortOrder', 'asc')),
      (snap) => {
        cb(snap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<SubActivity, 'id' | 'userId'>) })));
      }
    );
  }

  private async upsertPreserveCreatedAt(ref: ReturnType<typeof doc>, createData: Record<string, unknown>, updateData: Record<string, unknown>) {
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, { ...updateData, updatedAt: serverTimestamp() });
    } else {
      await setDoc(ref, { ...createData, createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
    }
  }

  async updateProfile(userId: string, displayName: string, photoLocalUri: string | null): Promise<void> {
    const payload: Record<string, unknown> = {
      displayName: (displayName.trim() || 'GoalFlow Member').slice(0, 80),
      updatedAt: serverTimestamp(),
    };
    if (photoLocalUri !== undefined) payload.photoLocalUri = photoLocalUri;
    await updateDoc(this.userDoc(userId), payload);
  }

  async updateSettings(userId: string, settings: UserSettings): Promise<void> {
    const ref = doc(this.subcol(userId, 'settings'), 'preferences');
    const data = {
      themeMode: settings.themeMode,
      timezoneId: settings.timezoneId,
      restDays: settings.restDays,
      showWeeklySummary: settings.showWeeklySummary,
      showRecentActivity: settings.showRecentActivity,
      onboardingCompleted: settings.onboardingCompleted,
      defaultDashboardTab: settings.defaultDashboardTab || 'TODAY',
      lowDataMode: settings.lowDataMode,
      migrationVersion: 4,
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async saveGoal(userId: string, goal: Goal): Promise<void> {
    const ref = doc(this.subcol(userId, 'goals'), goal.id);
    const data: Record<string, unknown> = {
      title: goal.title.slice(0, 120),
      description: goal.description.slice(0, 500),
      category: goal.category.slice(0, 60),
      iconName: goal.iconName,
      colorHex: goal.colorHex,
      kind: goal.kind,
      trackingType: goal.trackingType,
      dailyTarget: goal.dailyTarget,
      unit: goal.unit.slice(0, 40),
      priority: goal.priority,
      status: goal.status,
      scheduledDays: goal.scheduledDays,
      sortOrder: goal.sortOrder,
      startDate: goal.startDate,
      checklistItems: goal.checklistItems,
    };
    if (goal.weeklyTarget != null) data.weeklyTarget = goal.weeklyTarget;
    if (goal.monthlyTarget != null) data.monthlyTarget = goal.monthlyTarget;
    if (goal.starterKey) data.starterKey = goal.starterKey;
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async reorderGoals(userId: string, goals: Goal[]): Promise<void> {
    const batch = writeBatch(this.db);
    goals.forEach((g, idx) => {
      batch.update(doc(this.subcol(userId, 'goals'), g.id), { sortOrder: idx, updatedAt: serverTimestamp() });
    });
    await batch.commit();
  }

  async setGoalStatus(userId: string, goalId: string, status: Goal['status']): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'goals'), goalId), { status, updatedAt: serverTimestamp() });
  }

  async deleteGoal(userId: string, goalId: string, retainHistory: boolean): Promise<void> {
    if (!retainHistory) {
      const snaps = await getDocs(query(this.subcol(userId, 'dailyRecords'), where('goalId', '==', goalId)));
      const batch = writeBatch(this.db);
      snaps.docs.forEach((d) => batch.delete(d.ref));
      batch.delete(doc(this.subcol(userId, 'goals'), goalId));
      await batch.commit();
    } else {
      await deleteDoc(doc(this.subcol(userId, 'goals'), goalId));
    }
  }

  async upsertDailyRecord(userId: string, record: DailyRecord): Promise<void> {
    const ref = doc(this.subcol(userId, 'dailyRecords'), record.id);
    const data = {
      date: record.date,
      goalId: record.goalId,
      goalTitleSnapshot: record.goalTitleSnapshot,
      trackingType: record.trackingType,
      targetValue: record.targetValue,
      actualValue: record.actualValue,
      completed: record.completed,
      notes: record.notes.slice(0, 1000),
      practiceTags: record.practiceTags,
      checklistDoneIndices: record.checklistDoneIndices,
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async saveTask(userId: string, task: TaskItem): Promise<void> {
    const ref = doc(this.subcol(userId, 'tasks'), task.id);
    const data: Record<string, unknown> = {
      title: task.title.slice(0, 160),
      description: task.description.slice(0, 500),
      dueDate: task.dueDate,
      priority: task.priority,
      completed: task.completed,
    };
    if (task.goalId) data.goalId = task.goalId;
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async toggleTaskCompleted(userId: string, taskId: string, completed: boolean): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'tasks'), taskId), { completed, updatedAt: serverTimestamp() });
  }

  async deleteTask(userId: string, taskId: string): Promise<void> {
    await deleteDoc(doc(this.subcol(userId, 'tasks'), taskId));
  }

  async saveYearlyPlan(userId: string, plan: YearlyPlan): Promise<void> {
    const ref = doc(this.subcol(userId, 'yearlyPlans'), plan.id);
    const data = {
      year: plan.year,
      focusTheme: plan.focusTheme.slice(0, 160),
      targetGoalsCount: Math.max(0, Math.min(1000, plan.targetGoalsCount)),
      notes: plan.notes.slice(0, 2000),
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async saveWeeklyPlan(userId: string, plan: WeeklyPlan): Promise<void> {
    const ref = doc(this.subcol(userId, 'weeklyPlans'), plan.id);
    const data = {
      weekKey: plan.weekKey.slice(0, 16),
      reflection: plan.reflection.slice(0, 2000),
      focusGoalIds: plan.focusGoalIds.slice(0, 30),
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async saveReminder(userId: string, rem: ReminderItem): Promise<void> {
    const ref = doc(this.subcol(userId, 'notifications'), rem.id);
    const data: Record<string, unknown> = {
      title: rem.title,
      message: rem.message,
      hour: rem.hour,
      minute: rem.minute,
      daysOfWeek: rem.daysOfWeek,
      enabled: rem.enabled,
    };
    if (rem.goalId) data.goalId = rem.goalId;
    if (rem.categoryId) data.categoryId = rem.categoryId;
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async toggleReminder(userId: string, remId: string, enabled: boolean): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'notifications'), remId), { enabled, updatedAt: serverTimestamp() });
  }

  async deleteReminder(userId: string, remId: string): Promise<void> {
    await deleteDoc(doc(this.subcol(userId, 'notifications'), remId));
  }

  async importData(
    userId: string,
    newGoals: Goal[],
    newRecords: DailyRecord[],
    existingRecordIds: Set<string>
  ): Promise<number> {
    let added = 0;
    const batch = writeBatch(this.db);
    for (const g of newGoals) {
      batch.set(doc(this.subcol(userId, 'goals'), g.id), {
        ...this.cleanFields(g as unknown as Record<string, unknown>),
        userId,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      added++;
    }
    for (const r of newRecords) {
      if (!existingRecordIds.has(r.id)) {
        batch.set(doc(this.subcol(userId, 'dailyRecords'), r.id), {
          ...this.cleanFields(r as unknown as Record<string, unknown>),
          userId,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        added++;
      }
    }
    if (added > 0) await batch.commit();
    return added;
  }

  async saveActivityCategory(userId: string, cat: ActivityCategory): Promise<void> {
    const ref = doc(this.subcol(userId, 'activityCategories'), cat.id);
    const data: Record<string, unknown> = {
      name: cat.name.slice(0, 80),
      description: cat.description.slice(0, 500),
      iconName: cat.iconName,
      colorHex: cat.colorHex,
      dailyTargetSeconds: Math.max(0, Math.min(86400, cat.dailyTargetSeconds)),
      startDate: cat.startDate,
      sortOrder: cat.sortOrder,
      status: cat.status,
    };
    if (cat.weeklyTargetSeconds != null) data.weeklyTargetSeconds = cat.weeklyTargetSeconds;
    if (cat.monthlyTargetSeconds != null) data.monthlyTargetSeconds = cat.monthlyTargetSeconds;
    if (cat.linkedGoalId) data.linkedGoalId = cat.linkedGoalId;
    if (cat.starterKey) data.starterKey = cat.starterKey;
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async reorderActivityCategories(userId: string, categories: ActivityCategory[]): Promise<void> {
    const batch = writeBatch(this.db);
    categories.forEach((c, idx) => {
      batch.update(doc(this.subcol(userId, 'activityCategories'), c.id), {
        sortOrder: idx,
        updatedAt: serverTimestamp(),
      });
    });
    await batch.commit();
  }

  async setActivityCategoryStatus(userId: string, catId: string, status: ActivityCategory['status']): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'activityCategories'), catId), { status, updatedAt: serverTimestamp() });
  }

  async deleteActivityCategory(userId: string, catId: string, retainSessions: boolean): Promise<void> {
    const subCol = collection(this.db, 'users', userId, 'activityCategories', catId, 'subActivities');
    const subSnaps = await getDocs(subCol);
    const batch = writeBatch(this.db);
    subSnaps.docs.forEach((d) => batch.delete(d.ref));
    if (!retainSessions) {
      const sessSnaps = await getDocs(query(this.subcol(userId, 'activitySessions'), where('categoryId', '==', catId)));
      sessSnaps.docs.forEach((d) => batch.delete(d.ref));
    }
    batch.delete(doc(this.subcol(userId, 'activityCategories'), catId));
    await batch.commit();
  }

  async saveSubActivity(userId: string, sub: SubActivity): Promise<void> {
    const ref = doc(collection(this.db, 'users', userId, 'activityCategories', sub.categoryId, 'subActivities'), sub.id);
    const data = {
      categoryId: sub.categoryId,
      name: sub.name.slice(0, 80),
      description: sub.description.slice(0, 400),
      iconName: sub.iconName,
      colorHex: sub.colorHex,
      targetSeconds: Math.max(0, Math.min(86400, sub.targetSeconds)),
      notes: (sub.notes ?? '').slice(0, 1000),
      sortOrder: sub.sortOrder,
      status: sub.status,
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async reorderSubActivities(userId: string, categoryId: string, list: SubActivity[]): Promise<void> {
    const batch = writeBatch(this.db);
    list.forEach((s, idx) => {
      batch.update(
        doc(collection(this.db, 'users', userId, 'activityCategories', categoryId, 'subActivities'), s.id),
        { sortOrder: idx, updatedAt: serverTimestamp() }
      );
    });
    await batch.commit();
  }

  async setSubActivityStatus(userId: string, categoryId: string, subId: string, status: SubActivity['status']): Promise<void> {
    await updateDoc(
      doc(collection(this.db, 'users', userId, 'activityCategories', categoryId, 'subActivities'), subId),
      { status, updatedAt: serverTimestamp() }
    );
  }

  async deleteSubActivity(userId: string, categoryId: string, subId: string): Promise<void> {
    await deleteDoc(doc(collection(this.db, 'users', userId, 'activityCategories', categoryId, 'subActivities'), subId));
  }

  async saveActivityTarget(userId: string, target: ActivityTarget): Promise<void> {
    const targetRef = doc(this.subcol(userId, 'activityTargets'), target.id);
    const data: Record<string, unknown> = {
      categoryId: target.categoryId,
      effectiveFromDate: target.effectiveFromDate,
      dailyTargetSeconds: target.dailyTargetSeconds,
    };
    if (target.weeklyTargetSeconds != null) data.weeklyTargetSeconds = target.weeklyTargetSeconds;
    if (target.monthlyTargetSeconds != null) data.monthlyTargetSeconds = target.monthlyTargetSeconds;
    await this.upsertPreserveCreatedAt(targetRef, { userId, ...data }, data);
    await updateDoc(doc(this.subcol(userId, 'activityCategories'), target.categoryId), {
      dailyTargetSeconds: target.dailyTargetSeconds,
      updatedAt: serverTimestamp(),
    });
  }

  async startTimerSession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<void> {
    const activeRef = doc(this.subcol(userId, 'activeSession'), 'current');
    const now = Date.now();
    await runTransaction(this.db, async (tx) => {
      const snap = await tx.get(activeRef);
      const prevState = snap.data()?.state as string | undefined;
      if (snap.exists() && (prevState === 'RUNNING' || prevState === 'PAUSED')) {
        throw new Error(`A focus timer is already active for ${snap.data()?.categoryNameSnapshot ?? 'another activity'}. Finish or cancel it first.`);
      }
      const prevRev = Number(snap.data()?.revision ?? 0);
      const base: Record<string, unknown> = {
        categoryId: category.id,
        categoryNameSnapshot: category.name.slice(0, 80),
        state: 'RUNNING',
        accumulatedSeconds: 0,
        startedAtMillis: now,
        lastResumedAtMillis: now,
        targetSeconds: effectiveTargetSeconds,
        notes: notes.slice(0, 1000),
        revision: prevRev + 1,
        updatedByDevice: 'web',
        updatedAt: serverTimestamp(),
      };
      if (subActivity) {
        base.subActivityId = subActivity.id;
        base.subActivityNameSnapshot = subActivity.name.slice(0, 80);
      }
      if (snap.exists()) {
        if (!subActivity) {
          base.subActivityId = deleteField();
          base.subActivityNameSnapshot = deleteField();
        }
        tx.update(activeRef, base);
      } else {
        tx.set(activeRef, { userId, ...base, createdAt: serverTimestamp() });
      }
    });
  }

  async pauseTimerSession(userId: string): Promise<void> {
    const activeRef = doc(this.subcol(userId, 'activeSession'), 'current');
    const now = Date.now();
    await runTransaction(this.db, async (tx) => {
      const snap = await tx.get(activeRef);
      if (!snap.exists()) return;
      const d = snap.data();
      if (d.state !== 'RUNNING') return;
      const acc = Number(d.accumulatedSeconds ?? 0);
      const resumed = Number(d.lastResumedAtMillis ?? now);
      const elapsed = acc + Math.floor(Math.max(0, now - resumed) / 1000);
      tx.update(activeRef, {
        state: 'PAUSED',
        accumulatedSeconds: elapsed,
        revision: Number(d.revision ?? 0) + 1,
        updatedByDevice: 'web',
        updatedAt: serverTimestamp(),
      });
    });
  }

  async resumeTimerSession(userId: string): Promise<void> {
    const activeRef = doc(this.subcol(userId, 'activeSession'), 'current');
    const now = Date.now();
    await runTransaction(this.db, async (tx) => {
      const snap = await tx.get(activeRef);
      if (!snap.exists()) return;
      const d = snap.data();
      if (d.state !== 'PAUSED') return;
      tx.update(activeRef, {
        state: 'RUNNING',
        lastResumedAtMillis: now,
        revision: Number(d.revision ?? 0) + 1,
        updatedByDevice: 'web',
        updatedAt: serverTimestamp(),
      });
    });
  }

  async updateActiveTimerNotes(userId: string, notes: string): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'activeSession'), 'current'), {
      notes: notes.slice(0, 1000),
      updatedByDevice: 'web',
      updatedAt: serverTimestamp(),
    });
  }

  async finishTimerSession(userId: string, todayDate: string, notesOverride: string | null): Promise<ActivitySession> {
    const activeRef = doc(this.subcol(userId, 'activeSession'), 'current');
    const now = Date.now();
    const sessId = `sess_${now}`;
    const sessRef = doc(this.subcol(userId, 'activitySessions'), sessId);
    const dailySumRef = doc(this.subcol(userId, 'dailySummaries'), todayDate);

    return runTransaction(this.db, async (tx) => {
      const activeSnap = await tx.get(activeRef);
      if (!activeSnap.exists()) throw new Error('No active timer session.');
      const d = activeSnap.data();
      if (d.state !== 'RUNNING' && d.state !== 'PAUSED') throw new Error('Active timer is already idle.');

      const categoryId = String(d.categoryId ?? '');
      const catRef = doc(this.subcol(userId, 'activityCategories'), categoryId);

      // ALL READS BEFORE WRITES
      const catSnap = await tx.get(catRef);
      const dailySnap = await tx.get(dailySumRef);
      const linkedGoalId = catSnap.data()?.linkedGoalId as string | undefined;
      const goalRef = linkedGoalId ? doc(this.subcol(userId, 'goals'), linkedGoalId) : null;
      const recRef = linkedGoalId ? doc(this.subcol(userId, 'dailyRecords'), `${todayDate}_${linkedGoalId}`) : null;
      const goalSnap = goalRef ? await tx.get(goalRef) : null;
      const recSnap = recRef ? await tx.get(recRef) : null;

      const acc = Number(d.accumulatedSeconds ?? 0);
      const resumed = Number(d.lastResumedAtMillis ?? now);
      const totalSeconds = Math.max(
        1,
        d.state === 'RUNNING' ? acc + Math.floor(Math.max(0, now - resumed) / 1000) : acc
      );
      const finalNotes = (notesOverride ?? String(d.notes ?? '')).slice(0, 1000);
      const sess: ActivitySession = {
        id: sessId,
        userId,
        date: todayDate,
        categoryId,
        categoryNameSnapshot: String(d.categoryNameSnapshot ?? 'Activity'),
        subActivityId: d.subActivityId ? String(d.subActivityId) : null,
        subActivityNameSnapshot: d.subActivityNameSnapshot ? String(d.subActivityNameSnapshot) : null,
        startMillis: Number(d.startedAtMillis ?? now),
        endMillis: now,
        actualSeconds: totalSeconds,
        targetSeconds: Number(d.targetSeconds ?? 1800),
        notes: finalNotes,
        status: 'COMPLETED',
        manualEntry: false,
      };

      const sessCreate: Record<string, unknown> = {
        userId,
        date: sess.date,
        categoryId: sess.categoryId,
        categoryNameSnapshot: sess.categoryNameSnapshot,
        startMillis: sess.startMillis,
        endMillis: sess.endMillis,
        actualSeconds: sess.actualSeconds,
        targetSeconds: sess.targetSeconds,
        notes: sess.notes,
        status: 'COMPLETED',
        manualEntry: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (sess.subActivityId) sessCreate.subActivityId = sess.subActivityId;
      if (sess.subActivityNameSnapshot) sessCreate.subActivityNameSnapshot = sess.subActivityNameSnapshot;
      tx.set(sessRef, sessCreate);

      // Update daily summary atomically
      const prevCatMap = (dailySnap.data()?.categorySeconds as Record<string, number> | undefined) ?? {};
      const nextCatMap = { ...prevCatMap, [categoryId]: (prevCatMap[categoryId] ?? 0) + totalSeconds };
      const sumUpdate = {
        date: todayDate,
        totalFocusedSeconds: Number(dailySnap.data()?.totalFocusedSeconds ?? 0) + totalSeconds,
        completedSessionsCount: Number(dailySnap.data()?.completedSessionsCount ?? 0) + 1,
        goalsCompleted: Number(dailySnap.data()?.goalsCompleted ?? 0),
        goalsPlanned: Number(dailySnap.data()?.goalsPlanned ?? 0),
        completionPercent: Number(dailySnap.data()?.completionPercent ?? 0),
        perfectDay: Boolean(dailySnap.data()?.perfectDay ?? false),
        categorySeconds: nextCatMap,
        updatedAt: serverTimestamp(),
      };
      if (dailySnap.exists()) tx.update(dailySumRef, sumUpdate);
      else tx.set(dailySumRef, { userId, ...sumUpdate, createdAt: serverTimestamp() });

      // Linked goal sync
      if (goalSnap?.exists() && recRef) {
        const gData = goalSnap.data()!;
        const targetVal = Math.max(1, Number(gData.dailyTarget ?? 30));
        const prevActual = Number(recSnap?.data()?.actualValue ?? 0);
        const newActual = prevActual + Math.max(1, Math.round(totalSeconds / 60));
        const recPayload = {
          date: todayDate,
          goalId: linkedGoalId!,
          goalTitleSnapshot: String(gData.title ?? sess.categoryNameSnapshot),
          trackingType: String(gData.trackingType ?? 'DURATION'),
          targetValue: targetVal,
          actualValue: newActual,
          completed: newActual >= targetVal,
          notes: sess.notes,
          practiceTags: (recSnap?.data()?.practiceTags as string[] | undefined) ?? [],
          checklistDoneIndices: (recSnap?.data()?.checklistDoneIndices as number[] | undefined) ?? [],
          updatedAt: serverTimestamp(),
        };
        if (recSnap?.exists()) tx.update(recRef, recPayload);
        else tx.set(recRef, { userId, ...recPayload, createdAt: serverTimestamp() });
      }

      tx.update(activeRef, {
        state: 'IDLE',
        accumulatedSeconds: 0,
        notes: '',
        subActivityId: deleteField(),
        subActivityNameSnapshot: deleteField(),
        revision: Number(d.revision ?? 0) + 1,
        updatedByDevice: 'web',
        updatedAt: serverTimestamp(),
      });

      return sess;
    });
  }

  async cancelTimerSession(userId: string): Promise<void> {
    const activeRef = doc(this.subcol(userId, 'activeSession'), 'current');
    await runTransaction(this.db, async (tx) => {
      const snap = await tx.get(activeRef);
      if (!snap.exists()) return;
      tx.update(activeRef, {
        state: 'IDLE',
        accumulatedSeconds: 0,
        notes: '',
        subActivityId: deleteField(),
        subActivityNameSnapshot: deleteField(),
        revision: Number(snap.data().revision ?? 0) + 1,
        updatedByDevice: 'web',
        updatedAt: serverTimestamp(),
      });
    });
  }

  async logManualActivitySession(
    userId: string,
    category: ActivityCategory,
    subActivity: SubActivity | null,
    dateString: string,
    durationSeconds: number,
    effectiveTargetSeconds: number,
    notes: string
  ): Promise<ActivitySession> {
    const now = Date.now();
    const sec = Math.max(60, Math.min(604800, durationSeconds));
    const sessId = `manual_${now}`;
    const sessRef = doc(this.subcol(userId, 'activitySessions'), sessId);
    const dailySumRef = doc(this.subcol(userId, 'dailySummaries'), dateString);
    const linkedGoalId = category.linkedGoalId;

    return runTransaction(this.db, async (tx) => {
      const dailySnap = await tx.get(dailySumRef);
      const goalRef = linkedGoalId ? doc(this.subcol(userId, 'goals'), linkedGoalId) : null;
      const recRef = linkedGoalId ? doc(this.subcol(userId, 'dailyRecords'), `${dateString}_${linkedGoalId}`) : null;
      const goalSnap = goalRef ? await tx.get(goalRef) : null;
      const recSnap = recRef ? await tx.get(recRef) : null;

      const sess: ActivitySession = {
        id: sessId,
        userId,
        date: dateString,
        categoryId: category.id,
        categoryNameSnapshot: category.name,
        subActivityId: subActivity?.id ?? null,
        subActivityNameSnapshot: subActivity?.name ?? null,
        startMillis: now - sec * 1000,
        endMillis: now,
        actualSeconds: sec,
        targetSeconds: effectiveTargetSeconds,
        notes: notes.slice(0, 1000),
        status: 'COMPLETED',
        manualEntry: true,
      };
      const sessCreate: Record<string, unknown> = {
        userId,
        date: sess.date,
        categoryId: sess.categoryId,
        categoryNameSnapshot: sess.categoryNameSnapshot,
        startMillis: sess.startMillis,
        endMillis: sess.endMillis,
        actualSeconds: sess.actualSeconds,
        targetSeconds: sess.targetSeconds,
        notes: sess.notes,
        status: 'COMPLETED',
        manualEntry: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (sess.subActivityId) sessCreate.subActivityId = sess.subActivityId;
      if (sess.subActivityNameSnapshot) sessCreate.subActivityNameSnapshot = sess.subActivityNameSnapshot;
      tx.set(sessRef, sessCreate);

      const prevCatMap = (dailySnap.data()?.categorySeconds as Record<string, number> | undefined) ?? {};
      const nextCatMap = { ...prevCatMap, [category.id]: (prevCatMap[category.id] ?? 0) + sec };
      const sumUpdate = {
        date: dateString,
        totalFocusedSeconds: Number(dailySnap.data()?.totalFocusedSeconds ?? 0) + sec,
        completedSessionsCount: Number(dailySnap.data()?.completedSessionsCount ?? 0) + 1,
        goalsCompleted: Number(dailySnap.data()?.goalsCompleted ?? 0),
        goalsPlanned: Number(dailySnap.data()?.goalsPlanned ?? 0),
        completionPercent: Number(dailySnap.data()?.completionPercent ?? 0),
        perfectDay: Boolean(dailySnap.data()?.perfectDay ?? false),
        categorySeconds: nextCatMap,
        updatedAt: serverTimestamp(),
      };
      if (dailySnap.exists()) tx.update(dailySumRef, sumUpdate);
      else tx.set(dailySumRef, { userId, ...sumUpdate, createdAt: serverTimestamp() });

      if (goalSnap?.exists() && recRef) {
        const gData = goalSnap.data()!;
        const targetVal = Math.max(1, Number(gData.dailyTarget ?? 30));
        const prevActual = Number(recSnap?.data()?.actualValue ?? 0);
        const newActual = prevActual + Math.max(1, Math.round(sec / 60));
        const recPayload = {
          date: dateString,
          goalId: linkedGoalId!,
          goalTitleSnapshot: String(gData.title ?? category.name),
          trackingType: String(gData.trackingType ?? 'DURATION'),
          targetValue: targetVal,
          actualValue: newActual,
          completed: newActual >= targetVal,
          notes: sess.notes,
          practiceTags: (recSnap?.data()?.practiceTags as string[] | undefined) ?? [],
          checklistDoneIndices: (recSnap?.data()?.checklistDoneIndices as number[] | undefined) ?? [],
          updatedAt: serverTimestamp(),
        };
        if (recSnap?.exists()) tx.update(recRef, recPayload);
        else tx.set(recRef, { userId, ...recPayload, createdAt: serverTimestamp() });
      }
      return sess;
    });
  }

  async updateActivitySession(userId: string, session: ActivitySession): Promise<void> {
    await updateDoc(doc(this.subcol(userId, 'activitySessions'), session.id), {
      actualSeconds: Math.max(60, session.actualSeconds),
      notes: session.notes.slice(0, 1000),
      updatedAt: serverTimestamp(),
    });
  }

  async deleteActivitySession(userId: string, session: ActivitySession): Promise<void> {
    await deleteDoc(doc(this.subcol(userId, 'activitySessions'), session.id));
  }

  async loadActivitySessionsPage(
    userId: string,
    categoryId: string | null,
    pageLimit: number,
    cursorSessionId: string | null
  ): Promise<SessionPageResult> {
    const constraints = [
      ...(categoryId ? [where('categoryId', '==', categoryId)] : []),
      orderBy('startMillis', 'desc'),
    ];
    let q = query(this.subcol(userId, 'activitySessions'), ...constraints, limit(pageLimit + 1));
    if (cursorSessionId) {
      const cursorSnap = await getDoc(doc(this.subcol(userId, 'activitySessions'), cursorSessionId));
      if (cursorSnap.exists()) {
        q = query(this.subcol(userId, 'activitySessions'), ...constraints, startAfter(cursorSnap), limit(pageLimit + 1));
      }
    }
    const snaps = await getDocs(q);
    const docs = snaps.docs;
    const hasMore = docs.length > pageLimit;
    const pageDocs = docs.slice(0, pageLimit);
    return {
      sessions: pageDocs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ActivitySession, 'id' | 'userId'>) })),
      nextCursorId: pageDocs.length > 0 ? pageDocs[pageDocs.length - 1].id : null,
      hasMore,
    };
  }

  async saveNavigationPreferences(userId: string, prefs: NavigationPreferences): Promise<void> {
    const ref = doc(this.subcol(userId, 'navigationPreferences'), 'mobile');
    const data = {
      items: prefs.items.slice(0, 12).map((it, idx) => ({ ...it, order: idx })),
      favoriteCategoryIds: Array.from(new Set(prefs.favoriteCategoryIds)).slice(0, 20),
      version: Math.max(1, prefs.version + 1),
    };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async restoreDefaultNavigationPreferences(userId: string): Promise<void> {
    const ref = doc(this.subcol(userId, 'navigationPreferences'), 'mobile');
    const data = { items: defaultNavItems(), favoriteCategoryIds: [], version: 1 };
    await this.upsertPreserveCreatedAt(ref, { userId, ...data }, data);
  }

  async rebuildAllSummaries(userId: string, todayDate: string): Promise<number> {
    const [goalsSnap, recordsSnap, sessSnap, settingsSnap] = await Promise.all([
      getDocs(this.subcol(userId, 'goals')),
      getDocs(this.subcol(userId, 'dailyRecords')),
      getDocs(this.subcol(userId, 'activitySessions')),
      getDoc(doc(this.subcol(userId, 'settings'), 'preferences')),
    ]);
    const goals = goalsSnap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<Goal, 'id' | 'userId'>) }));
    const records = recordsSnap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<DailyRecord, 'id' | 'userId'>) }));
    const sessions = sessSnap.docs.map((d) => ({ id: d.id, userId, ...(d.data() as Omit<ActivitySession, 'id' | 'userId'>) }));
    const restDays = Array.isArray(settingsSnap.data()?.restDays) ? (settingsSnap.data()!.restDays as number[]) : [7];

    const rebuilt = rebuildDailyWeeklyMonthlySummaries(userId, todayDate, goals, records, sessions, { restDays });
    const [existingD, existingW, existingM] = await Promise.all([
      getDocs(this.subcol(userId, 'dailySummaries')),
      getDocs(this.subcol(userId, 'weeklySummaries')),
      getDocs(this.subcol(userId, 'monthlySummaries')),
    ]);
    const existD = new Set(existingD.docs.map((d) => d.id));
    const existW = new Set(existingW.docs.map((d) => d.id));
    const existM = new Set(existingM.docs.map((d) => d.id));

    const batch = writeBatch(this.db);
    for (const d of rebuilt.daily) {
      const ref = doc(this.subcol(userId, 'dailySummaries'), d.id);
      if (existD.has(d.id)) {
        batch.update(ref, { ...this.cleanFields(d as unknown as Record<string, unknown>, true), updatedAt: serverTimestamp() });
      } else {
        batch.set(ref, { ...this.cleanFields(d as unknown as Record<string, unknown>), createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      }
    }
    for (const w of rebuilt.weekly) {
      const ref = doc(this.subcol(userId, 'weeklySummaries'), w.id);
      if (existW.has(w.id)) {
        batch.update(ref, { ...this.cleanFields(w as unknown as Record<string, unknown>, true), updatedAt: serverTimestamp() });
      } else {
        batch.set(ref, { ...this.cleanFields(w as unknown as Record<string, unknown>), createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      }
    }
    for (const m of rebuilt.monthly) {
      const ref = doc(this.subcol(userId, 'monthlySummaries'), m.id);
      if (existM.has(m.id)) {
        batch.update(ref, { ...this.cleanFields(m as unknown as Record<string, unknown>, true), updatedAt: serverTimestamp() });
      } else {
        batch.set(ref, { ...this.cleanFields(m as unknown as Record<string, unknown>), createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      }
    }
    await batch.commit();
    return rebuilt.daily.length;
  }
}

export function resolveCategoryTargetSeconds(
  category: ActivityCategory,
  targets: ActivityTarget[],
  date: string
): number {
  return resolveEffectiveDailyTargetSeconds(category, targets, date);
}
