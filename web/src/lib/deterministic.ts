import {
  ActiveTimerSession,
  ActivityCategory,
  ActivitySession,
  ActivityTarget,
  DailyRecord,
  DailySummaryDoc,
  Goal,
  MonthlySummaryDoc,
  TaskItem,
  UserSettings,
  WeeklySummaryDoc,
} from '../types/models';
import {
  addDays,
  dateRange,
  datesInMonth,
  isoDayOfWeek,
  parseYearMonthDay,
  prettyDate,
  weekDatesMondayToSunday,
  weekKey,
} from './calendar';

export type CalendarDayState = 'PERFECT' | 'COMPLETED' | 'PARTIAL' | 'MISSED' | 'REST' | 'FUTURE' | 'NONE';

export interface DailySummary {
  date: string;
  applicableGoalsCount: number;
  completedGoalsCount: number;
  missedGoalsCount: number;
  completionPercent: number;
  isPerfectDay: boolean;
  isRestDay: boolean;
  dayState: CalendarDayState;
}

export interface StreakAnalyticsSummary {
  currentStreak: number;
  longestStreak: number;
  totalActiveDays: number;
  perfectDaysTotal: number;
  weeklyConsistencyPercent: number;
  monthlyConsistencyPercent: number;
}

export interface GuitarAnalytics {
  guitarGoal: Goal | null;
  todayMinutes: number;
  targetMinutes: number;
  weeklyMinutes: number;
  monthlyMinutes: number;
  lifetimeMinutes: number;
  currentStreak: number;
  longestStreak: number;
  recentSessions: DailyRecord[];
}

export interface GoalPerformanceStat {
  goalId: string;
  title: string;
  colorHex: string;
  completedDays: number;
  scheduledDaysCount: number;
  completionRate: number;
  totalLoggedValue: number;
  unit: string;
}

export interface MonthlyBreakdownStat {
  year: number;
  month: number;
  completionPercent: number;
  completedEntries: number;
  missedEntries: number;
  perfectDays: number;
}

export interface RecentActivityItem {
  id: string;
  title: string;
  subtitle: string;
  date: string;
  isCompleted: boolean;
}

export function isGuitarGoal(goal: Goal): boolean {
  return goal.starterKey === 'guitar_practice' || goal.title.toLowerCase().includes('guitar');
}

export function recordProgressPercent(rec: Pick<DailyRecord, 'actualValue' | 'targetValue' | 'completed'>): number {
  const target = Math.max(0, rec.targetValue);
  if (target <= 0) return rec.completed ? 100.0 : 0.0;
  return Math.min(100.0, Math.max(0.0, (rec.actualValue / target) * 100.0));
}

export function goalCompletionPercent(completed: number, totalPlanned: number): number {
  if (totalPlanned <= 0) return 0.0;
  return Math.min(100.0, Math.max(0.0, (completed / totalPlanned) * 100.0));
}

export function activityProgressPercent(actualSeconds: number, targetSeconds: number): number {
  if (targetSeconds <= 0) return actualSeconds > 0 ? 100.0 : 0.0;
  return Math.min(100.0, Math.max(0.0, (actualSeconds / targetSeconds) * 100.0));
}

export function remainingTargetSeconds(actualSeconds: number, targetSeconds: number): number {
  return Math.max(0, targetSeconds - actualSeconds);
}

export function computeTimerElapsedSeconds(session: ActiveTimerSession | null | undefined, nowMillis: number): number {
  if (!session) return 0;
  if (session.state === 'RUNNING') {
    const deltaSec = Math.floor(Math.max(0, nowMillis - session.lastResumedAtMillis) / 1000);
    return Math.max(0, session.accumulatedSeconds + deltaSec);
  }
  if (session.state === 'PAUSED') {
    return Math.max(0, session.accumulatedSeconds);
  }
  return 0;
}

export function formatDurationClock(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  if (h > 0) {
    return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  }
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function formatCompactDuration(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  if (h > 0 && m > 0) return `${h}h ${m}m`;
  if (h > 0) return `${h}h`;
  if (m > 0) return `${m}m`;
  if (safe > 0) return `${s}s`;
  return '0m';
}

export function resolveEffectiveDailyTargetSeconds(
  category: ActivityCategory,
  targets: ActivityTarget[],
  date: string
): number {
  let latest: ActivityTarget | null = null;
  for (const t of targets) {
    if (t.categoryId === category.id && t.effectiveFromDate <= date) {
      if (!latest || t.effectiveFromDate > latest.effectiveFromDate) {
        latest = t;
      }
    }
  }
  return Math.max(0, latest ? latest.dailyTargetSeconds : category.dailyTargetSeconds);
}

export function completedSessionsForDate(sessions: ActivitySession[], date: string): ActivitySession[] {
  return sessions.filter((s) => s.date === date && s.status !== 'CANCELLED');
}

export function applicableGoalsForDate(goals: Goal[], date: string, restDays: number[]): Goal[] {
  const dow = isoDayOfWeek(date);
  if (restDays.includes(dow)) return [];
  return goals.filter(
    (g) =>
      g.status === 'ACTIVE' &&
      g.startDate <= date &&
      (g.scheduledDays.length === 0 || g.scheduledDays.includes(dow))
  );
}

export function evaluateDay(
  date: string,
  today: string,
  goals: Goal[],
  recordsByKey: Map<string, DailyRecord>,
  settings: Pick<UserSettings, 'restDays'>
): DailySummary {
  const dow = isoDayOfWeek(date);
  const isFuture = date > today;
  const isRest = settings.restDays.includes(dow);
  const applicable = isRest ? [] : applicableGoalsForDate(goals, date, settings.restDays);

  if (isFuture) {
    return {
      date,
      applicableGoalsCount: applicable.length,
      completedGoalsCount: 0,
      missedGoalsCount: 0,
      completionPercent: 0.0,
      isPerfectDay: false,
      isRestDay: isRest,
      dayState: 'FUTURE',
    };
  }

  if (isRest) {
    return {
      date,
      applicableGoalsCount: 0,
      completedGoalsCount: 0,
      missedGoalsCount: 0,
      completionPercent: 100.0,
      isPerfectDay: false,
      isRestDay: true,
      dayState: 'REST',
    };
  }

  if (applicable.length === 0) {
    const historicalOnDay = Array.from(recordsByKey.values()).filter((r) => r.date === date);
    if (historicalOnDay.length === 0) {
      return {
        date,
        applicableGoalsCount: 0,
        completedGoalsCount: 0,
        missedGoalsCount: 0,
        completionPercent: 0.0,
        isPerfectDay: false,
        isRestDay: false,
        dayState: 'NONE',
      };
    }
    const completedCount = historicalOnDay.filter((r) => r.completed).length;
    const avg = historicalOnDay.reduce((acc, r) => acc + recordProgressPercent(r), 0) / historicalOnDay.length;
    const perfect = completedCount === historicalOnDay.length;
    const dayState: CalendarDayState = perfect
      ? 'PERFECT'
      : completedCount > 0 || avg > 0
      ? 'PARTIAL'
      : 'MISSED';
    return {
      date,
      applicableGoalsCount: historicalOnDay.length,
      completedGoalsCount: completedCount,
      missedGoalsCount: Math.max(0, historicalOnDay.length - completedCount),
      completionPercent: avg,
      isPerfectDay: perfect,
      isRestDay: false,
      dayState,
    };
  }

  let completedCount = 0;
  let sumProgress = 0.0;
  for (const goal of applicable) {
    const rec = recordsByKey.get(`${date}_${goal.id}`);
    if (rec) {
      if (rec.completed) completedCount++;
      sumProgress += recordProgressPercent(rec);
    }
  }
  const pct = Math.min(100.0, Math.max(0.0, sumProgress / applicable.length));
  const perfect = completedCount === applicable.length && applicable.length > 0;
  const missedCount = date < today ? Math.max(0, applicable.length - completedCount) : 0;
  const dayState: CalendarDayState = perfect
    ? 'PERFECT'
    : completedCount > 0 && pct >= 80.0
    ? 'COMPLETED'
    : sumProgress > 0.0
    ? 'PARTIAL'
    : date === today
    ? 'NONE'
    : 'MISSED';

  return {
    date,
    applicableGoalsCount: applicable.length,
    completedGoalsCount: completedCount,
    missedGoalsCount: missedCount,
    completionPercent: pct,
    isPerfectDay: perfect,
    isRestDay: false,
    dayState,
  };
}

export function computeStreaks(
  today: string,
  goals: Goal[],
  records: DailyRecord[],
  settings: Pick<UserSettings, 'restDays'>
): StreakAnalyticsSummary {
  const byKey = new Map<string, DailyRecord>();
  for (const r of records) byKey.set(`${r.date}_${r.goalId}`, r);

  const allStarts = [
    addDays(today, -90),
    ...goals.map((g) => g.startDate),
    ...records.map((r) => r.date),
  ].filter((d) => d && d.length === 10);
  const start = allStarts.reduce((min, d) => (d < min ? d : min), today);
  const dates = dateRange(start, today);

  let longest = 0;
  let running = 0;
  let activeDays = 0;
  let perfectDays = 0;

  for (const d of dates) {
    const summary = evaluateDay(d, today, goals, byKey, settings);
    if (summary.isRestDay) continue;
    if (summary.isPerfectDay) perfectDays++;
    const isActive = summary.completedGoalsCount > 0 || summary.completionPercent >= 50.0;
    if (isActive) {
      activeDays++;
      running++;
      if (running > longest) longest = running;
    } else if (d < today) {
      running = 0;
    }
  }

  let current = 0;
  let cursor = today;
  let started = false;
  for (let i = 0; i < 400; i++) {
    if (cursor < start) break;
    const summary = evaluateDay(cursor, today, goals, byKey, settings);
    if (summary.isRestDay) {
      cursor = addDays(cursor, -1);
      continue;
    }
    const isActive = summary.completedGoalsCount > 0 || summary.completionPercent >= 50.0;
    if (isActive) {
      current++;
      started = true;
    } else if (cursor === today && !started) {
      // Today still in progress
    } else {
      break;
    }
    cursor = addDays(cursor, -1);
  }

  const weekDates = weekDatesMondayToSunday(today).filter((d) => d <= today);
  const weekSummaries = weekDates
    .map((d) => evaluateDay(d, today, goals, byKey, settings))
    .filter((s) => !s.isRestDay && s.applicableGoalsCount > 0);
  const weeklyConsistencyPercent =
    weekSummaries.length === 0 ? 0.0 : weekSummaries.reduce((a, b) => a + b.completionPercent, 0) / weekSummaries.length;

  const parsed = parseYearMonthDay(today);
  let monthlyConsistencyPercent = 0.0;
  if (parsed) {
    const mDates = datesInMonth(parsed[0], parsed[1]).filter((d) => d <= today);
    const mSummaries = mDates
      .map((d) => evaluateDay(d, today, goals, byKey, settings))
      .filter((s) => !s.isRestDay && s.applicableGoalsCount > 0);
    monthlyConsistencyPercent =
      mSummaries.length === 0 ? 0.0 : mSummaries.reduce((a, b) => a + b.completionPercent, 0) / mSummaries.length;
  }

  return {
    currentStreak: current,
    longestStreak: longest,
    totalActiveDays: activeDays,
    perfectDaysTotal: perfectDays,
    weeklyConsistencyPercent,
    monthlyConsistencyPercent,
  };
}

export function computeGuitarAnalytics(today: string, goals: Goal[], records: DailyRecord[]): GuitarAnalytics {
  const guitarGoal =
    goals.find((g) => isGuitarGoal(g) && g.status !== 'ARCHIVED') ?? goals.find((g) => isGuitarGoal(g)) ?? null;
  const guitarRecords = guitarGoal
    ? records.filter((r) => r.goalId === guitarGoal.id)
    : records.filter((r) => r.goalTitleSnapshot.toLowerCase().includes('guitar'));

  const byDate = new Map(guitarRecords.map((r) => [r.date, r]));
  const target = guitarGoal && guitarGoal.dailyTarget > 0 ? guitarGoal.dailyTarget : 30.0;
  const todayMinutes = byDate.get(today)?.actualValue ?? 0.0;

  const weekSet = new Set(weekDatesMondayToSunday(today));
  const weeklyMinutes = guitarRecords.filter((r) => weekSet.has(r.date)).reduce((a, r) => a + r.actualValue, 0);

  const parsed = parseYearMonthDay(today);
  const monthPrefix = parsed ? `${String(parsed[0]).padStart(4, '0')}-${String(parsed[1]).padStart(2, '0')}-` : '';
  const monthlyMinutes = guitarRecords
    .filter((r) => monthPrefix && r.date.startsWith(monthPrefix))
    .reduce((a, r) => a + r.actualValue, 0);
  const lifetimeMinutes = guitarRecords.reduce((a, r) => a + r.actualValue, 0);

  const sortedAsc = Array.from(
    new Set(guitarRecords.filter((r) => r.date <= today && (r.completed || r.actualValue >= target)).map((r) => r.date))
  ).sort();

  let longest = 0;
  let run = 0;
  let prev: string | null = null;
  for (const d of sortedAsc) {
    if (prev && addDays(prev, 1) === d) {
      run++;
    } else {
      run = 1;
    }
    if (run > longest) longest = run;
    prev = d;
  }

  let current = 0;
  let cursor = today;
  const completedSet = new Set(sortedAsc);
  if (!completedSet.has(cursor)) {
    cursor = addDays(today, -1);
  }
  while (completedSet.has(cursor)) {
    current++;
    cursor = addDays(cursor, -1);
  }

  return {
    guitarGoal,
    todayMinutes,
    targetMinutes: target,
    weeklyMinutes,
    monthlyMinutes,
    lifetimeMinutes,
    currentStreak: current,
    longestStreak: longest,
    recentSessions: [...guitarRecords].sort((a, b) => b.date.localeCompare(a.date)).slice(0, 30),
  };
}

export function computeMonthlyBreakdownsForYear(
  year: number,
  today: string,
  goals: Goal[],
  records: DailyRecord[],
  settings: UserSettings
): MonthlyBreakdownStat[] {
  const byKey = new Map(records.map((r) => [`${r.date}_${r.goalId}`, r]));
  return Array.from({ length: 12 }, (_, idx) => {
    const month = idx + 1;
    const dates = datesInMonth(year, month).filter((d) => d <= today);
    if (dates.length === 0) {
      return { year, month, completionPercent: 0, completedEntries: 0, missedEntries: 0, perfectDays: 0 };
    }
    const summaries = dates.map((d) => evaluateDay(d, today, goals, byKey, settings));
    const active = summaries.filter((s) => !s.isRestDay && s.applicableGoalsCount > 0);
    const pct = active.length === 0 ? 0 : active.reduce((a, b) => a + b.completionPercent, 0) / active.length;
    return {
      year,
      month,
      completionPercent: pct,
      completedEntries: summaries.reduce((a, b) => a + b.completedGoalsCount, 0),
      missedEntries: summaries.reduce((a, b) => a + b.missedGoalsCount, 0),
      perfectDays: summaries.filter((s) => s.isPerfectDay).length,
    };
  });
}

export function computeGoalPerformance(
  goals: Goal[],
  records: DailyRecord[],
  dates: string[],
  today: string
): GoalPerformanceStat[] {
  const validDates = dates.filter((d) => d <= today);
  const byKey = new Map(records.map((r) => [`${r.date}_${r.goalId}`, r]));
  return goals.map((goal) => {
    const scheduled = validDates.filter(
      (d) =>
        d >= goal.startDate &&
        (goal.scheduledDays.length === 0 || goal.scheduledDays.includes(isoDayOfWeek(d)))
    );
    let completedDays = 0;
    let totalPct = 0;
    let totalVal = 0;
    for (const d of scheduled) {
      const rec = byKey.get(`${d}_${goal.id}`);
      if (rec) {
        if (rec.completed) completedDays++;
        totalPct += recordProgressPercent(rec);
        totalVal += rec.actualValue;
      }
    }
    return {
      goalId: goal.id,
      title: goal.title,
      colorHex: goal.colorHex,
      completedDays,
      scheduledDaysCount: scheduled.length,
      completionRate: scheduled.length === 0 ? 0 : totalPct / scheduled.length,
      totalLoggedValue: totalVal,
      unit: goal.unit,
    };
  });
}

export function buildRecentActivity(records: DailyRecord[], tasks: TaskItem[]): RecentActivityItem[] {
  const recItems: RecentActivityItem[] = records
    .filter((r) => r.actualValue > 0 || r.completed)
    .sort((a, b) => b.date.localeCompare(a.date))
    .slice(0, 10)
    .map((r) => {
      const valueDesc =
        r.targetValue > 1.0
          ? `${Math.round(r.actualValue)} / ${Math.round(r.targetValue)}`
          : r.completed
          ? 'Completed'
          : 'Logged';
      return {
        id: `rec_${r.id}`,
        title: r.goalTitleSnapshot,
        subtitle: `${valueDesc} • ${prettyDate(r.date)}`,
        date: r.date,
        isCompleted: r.completed,
      };
    });

  const taskItems: RecentActivityItem[] = tasks
    .filter((t) => t.completed)
    .sort((a, b) => b.dueDate.localeCompare(a.dueDate))
    .slice(0, 5)
    .map((t) => ({
      id: `task_${t.id}`,
      title: t.title,
      subtitle: `Task completed • ${prettyDate(t.dueDate)}`,
      date: t.dueDate,
      isCompleted: true,
    }));

  return [...recItems, ...taskItems].sort((a, b) => b.date.localeCompare(a.date)).slice(0, 12);
}

export function rebuildDailyWeeklyMonthlySummaries(
  userId: string,
  todayDate: string,
  goals: Goal[],
  records: DailyRecord[],
  sessions: ActivitySession[],
  settings: Pick<UserSettings, 'restDays'>
): { daily: DailySummaryDoc[]; weekly: WeeklySummaryDoc[]; monthly: MonthlySummaryDoc[] } {
  const validSessions = sessions.filter((s) => s.status !== 'CANCELLED' && s.date.length === 10);
  const byKey = new Map(records.map((r) => [`${r.date}_${r.goalId}`, r]));
  const allDates = Array.from(
    new Set([...records.map((r) => r.date), ...validSessions.map((s) => s.date), todayDate])
  )
    .filter((d) => d.length === 10 && d <= todayDate)
    .sort();

  const sessionsByDate = new Map<string, ActivitySession[]>();
  for (const s of validSessions) {
    const arr = sessionsByDate.get(s.date) ?? [];
    arr.push(s);
    sessionsByDate.set(s.date, arr);
  }

  const daily: DailySummaryDoc[] = allDates.map((date) => {
    const daySum = evaluateDay(date, todayDate, goals, byKey, settings);
    const daySess = sessionsByDate.get(date) ?? [];
    const catSec: Record<string, number> = {};
    let totalFocusedSeconds = 0;
    for (const s of daySess) {
      const sec = Math.max(0, s.actualSeconds);
      totalFocusedSeconds += sec;
      catSec[s.categoryId] = (catSec[s.categoryId] ?? 0) + sec;
    }
    return {
      id: date,
      userId,
      date,
      totalFocusedSeconds,
      completedSessionsCount: daySess.length,
      goalsCompleted: daySum.completedGoalsCount,
      goalsPlanned: daySum.applicableGoalsCount,
      completionPercent: daySum.completionPercent,
      perfectDay: daySum.isPerfectDay,
      categorySeconds: catSec,
    };
  });

  const byWeek = new Map<string, DailySummaryDoc[]>();
  for (const d of daily) {
    const wk = weekKey(d.date);
    const arr = byWeek.get(wk) ?? [];
    arr.push(d);
    byWeek.set(wk, arr);
  }
  const weekly: WeeklySummaryDoc[] = Array.from(byWeek.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([wk, days]) => {
      const nonRest = days.filter((d) => !settings.restDays.includes(isoDayOfWeek(d.date)) && d.goalsPlanned > 0);
      const consistency =
        nonRest.length === 0 ? 0.0 : nonRest.reduce((a, b) => a + b.completionPercent, 0) / nonRest.length;
      const activeDays = Math.min(7, days.filter((d) => d.goalsCompleted > 0 || d.completedSessionsCount > 0).length);
      return {
        id: wk,
        userId,
        weekKey: wk,
        totalFocusedSeconds: days.reduce((a, b) => a + b.totalFocusedSeconds, 0),
        completedSessionsCount: days.reduce((a, b) => a + b.completedSessionsCount, 0),
        consistencyPercent: Math.min(100.0, Math.max(0.0, consistency)),
        activeDaysCount: activeDays,
      };
    });

  const byMonth = new Map<string, DailySummaryDoc[]>();
  for (const d of daily) {
    const mk = d.date.slice(0, 7);
    const arr = byMonth.get(mk) ?? [];
    arr.push(d);
    byMonth.set(mk, arr);
  }
  const monthly: MonthlySummaryDoc[] = Array.from(byMonth.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([mk, days]) => {
      const nonRest = days.filter((d) => !settings.restDays.includes(isoDayOfWeek(d.date)) && d.goalsPlanned > 0);
      const consistency =
        nonRest.length === 0 ? 0.0 : nonRest.reduce((a, b) => a + b.completionPercent, 0) / nonRest.length;
      return {
        id: mk,
        userId,
        monthKey: mk,
        totalFocusedSeconds: days.reduce((a, b) => a + b.totalFocusedSeconds, 0),
        completedSessionsCount: days.reduce((a, b) => a + b.completedSessionsCount, 0),
        consistencyPercent: Math.min(100.0, Math.max(0.0, consistency)),
        perfectDaysCount: Math.min(31, days.filter((d) => d.perfectDay).length),
      };
    });

  return { daily, weekly, monthly };
}
