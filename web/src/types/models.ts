export type ThemeMode = 'SYSTEM' | 'LIGHT' | 'DARK';
export type GoalKind = 'GOAL' | 'HABIT';
export type TrackingType = 'BOOLEAN' | 'NUMERIC' | 'DURATION' | 'QUANTITY' | 'CHECKLIST';
export type GoalPriority = 'HIGH' | 'MEDIUM' | 'LOW';
export type GoalStatus = 'ACTIVE' | 'ARCHIVED';
export type CategoryStatus = 'ACTIVE' | 'ARCHIVED';
export type TimerSessionState = 'IDLE' | 'RUNNING' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';
export type SyncStatusState = 'SYNCED' | 'SYNCING' | 'OFFLINE' | 'SYNC_FAILED';

export interface UserProfile {
  uid: string;
  displayName: string;
  email: string;
  photoLocalUri?: string | null;
}

export interface UserSettings {
  userId: string;
  themeMode: ThemeMode;
  timezoneId: string;
  restDays: number[]; // ISO 1=Mon .. 7=Sun
  showWeeklySummary: boolean;
  showRecentActivity: boolean;
  onboardingCompleted: boolean;
  defaultDashboardTab?: string;
  lowDataMode: boolean;
  migrationVersion: number;
}

export interface Goal {
  id: string;
  userId: string;
  title: string;
  description: string;
  category: string;
  iconName: string;
  colorHex: string;
  kind: GoalKind;
  trackingType: TrackingType;
  dailyTarget: number;
  weeklyTarget?: number | null;
  monthlyTarget?: number | null;
  unit: string;
  priority: GoalPriority;
  status: GoalStatus;
  scheduledDays: number[];
  sortOrder: number;
  startDate: string;
  checklistItems: string[];
  starterKey?: string | null;
}

export interface DailyRecord {
  id: string;
  userId: string;
  date: string;
  goalId: string;
  goalTitleSnapshot: string;
  trackingType: TrackingType;
  targetValue: number;
  actualValue: number;
  completed: boolean;
  notes: string;
  practiceTags: string[];
  checklistDoneIndices: number[];
}

export interface TaskItem {
  id: string;
  userId: string;
  title: string;
  description: string;
  dueDate: string;
  priority: GoalPriority;
  goalId?: string | null;
  completed: boolean;
}

export interface YearlyPlan {
  id: string;
  userId: string;
  year: number;
  focusTheme: string;
  targetGoalsCount: number;
  notes: string;
}

export interface WeeklyPlan {
  id: string;
  userId: string;
  weekKey: string;
  reflection: string;
  focusGoalIds: string[];
}

export interface ReminderItem {
  id: string;
  userId: string;
  title: string;
  message: string;
  goalId?: string | null;
  categoryId?: string | null;
  hour: number;
  minute: number;
  daysOfWeek: number[];
  enabled: boolean;
}

export interface ActivityCategory {
  id: string;
  userId: string;
  name: string;
  description: string;
  iconName: string;
  colorHex: string;
  dailyTargetSeconds: number;
  weeklyTargetSeconds?: number | null;
  monthlyTargetSeconds?: number | null;
  startDate: string;
  sortOrder: number;
  status: CategoryStatus;
  linkedGoalId?: string | null;
  starterKey?: string | null;
}

export interface SubActivity {
  id: string;
  userId: string;
  categoryId: string;
  name: string;
  description: string;
  iconName: string;
  colorHex: string;
  targetSeconds: number;
  notes?: string;
  sortOrder: number;
  status: CategoryStatus;
}

export interface ActiveTimerSession {
  id: string;
  userId: string;
  categoryId: string;
  categoryNameSnapshot: string;
  subActivityId?: string | null;
  subActivityNameSnapshot?: string | null;
  state: TimerSessionState;
  accumulatedSeconds: number;
  startedAtMillis: number;
  lastResumedAtMillis: number;
  targetSeconds: number;
  notes: string;
  revision: number;
  updatedByDevice: string;
}

export interface ActivitySession {
  id: string;
  userId: string;
  date: string;
  categoryId: string;
  categoryNameSnapshot: string;
  subActivityId?: string | null;
  subActivityNameSnapshot?: string | null;
  startMillis: number;
  endMillis: number;
  actualSeconds: number;
  targetSeconds: number;
  notes: string;
  status: TimerSessionState;
  manualEntry: boolean;
}

export interface ActivityTarget {
  id: string;
  userId: string;
  categoryId: string;
  effectiveFromDate: string;
  dailyTargetSeconds: number;
  weeklyTargetSeconds?: number | null;
  monthlyTargetSeconds?: number | null;
}

export interface NavItemPref {
  id: string;
  label: string;
  iconName: string;
  destinationType: 'ROUTE' | 'CATEGORY';
  routeOrCategoryId: string;
  visible: boolean;
  order: number;
}

export interface NavigationPreferences {
  id: string;
  userId: string;
  items: NavItemPref[];
  favoriteCategoryIds: string[];
  version: number;
}

export interface DailySummaryDoc {
  id: string;
  userId: string;
  date: string;
  totalFocusedSeconds: number;
  completedSessionsCount: number;
  goalsCompleted: number;
  goalsPlanned: number;
  completionPercent: number;
  perfectDay: boolean;
  categorySeconds: Record<string, number>;
}

export interface WeeklySummaryDoc {
  id: string;
  userId: string;
  weekKey: string;
  totalFocusedSeconds: number;
  completedSessionsCount: number;
  consistencyPercent: number;
  activeDaysCount: number;
}

export interface MonthlySummaryDoc {
  id: string;
  userId: string;
  monthKey: string;
  totalFocusedSeconds: number;
  completedSessionsCount: number;
  consistencyPercent: number;
  perfectDaysCount: number;
}

export interface SessionPageResult {
  sessions: ActivitySession[];
  nextCursorId: string | null;
  hasMore: boolean;
}

export function defaultNavItems(): NavItemPref[] {
  return [
    { id: 'home', label: 'Home', iconName: 'dashboard', destinationType: 'ROUTE', routeOrCategoryId: 'dashboard', visible: true, order: 0 },
    { id: 'planner', label: 'Planner', iconName: 'calendar', destinationType: 'ROUTE', routeOrCategoryId: 'planners', visible: true, order: 1 },
    { id: 'studio', label: 'Studio', iconName: 'timer', destinationType: 'ROUTE', routeOrCategoryId: 'studio', visible: true, order: 2 },
    { id: 'analytics', label: 'Analytics', iconName: 'analytics', destinationType: 'ROUTE', routeOrCategoryId: 'analytics', visible: true, order: 3 },
    { id: 'more', label: 'More', iconName: 'menu', destinationType: 'ROUTE', routeOrCategoryId: 'more', visible: true, order: 4 },
  ];
}
