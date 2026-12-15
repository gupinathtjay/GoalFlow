import { describe, expect, it } from 'vitest';
import vectors from '../../../shared/deterministic-vectors.json';
import { daysInMonth, isLeapYear } from '../lib/calendar';
import {
  activityProgressPercent,
  computeStreaks,
  computeTimerElapsedSeconds,
  evaluateDay,
  goalCompletionPercent,
  remainingTargetSeconds,
} from '../lib/deterministic';
import { DemoWebRepository, WorkspaceListeners } from '../data/repository';
import {
  ActiveTimerSession,
  ActivityCategory,
  DailyRecord,
  DailySummaryDoc,
  Goal,
  UserSettings,
} from '../types/models';

describe('Shared Deterministic Vectors (Web Parity)', () => {
  it('matches goalCompletionCases', () => {
    for (const c of vectors.goalCompletionCases) {
      expect(goalCompletionPercent(c.completed, c.totalPlanned), c.name).toBeCloseTo(c.expectedPercent, 6);
    }
  });

  it('matches activityProgressCases', () => {
    for (const c of vectors.activityProgressCases) {
      expect(activityProgressPercent(c.actualSeconds, c.targetSeconds), c.name).toBeCloseTo(c.expectedPercent, 6);
      expect(remainingTargetSeconds(c.actualSeconds, c.targetSeconds), c.name).toBe(c.expectedRemainingSeconds);
    }
  });

  it('matches timerElapsedCases', () => {
    for (const c of vectors.timerElapsedCases) {
      const session: ActiveTimerSession = {
        id: 'current',
        userId: 'vec',
        categoryId: 'cat',
        categoryNameSnapshot: 'Cat',
        state: c.state as ActiveTimerSession['state'],
        accumulatedSeconds: c.accumulatedSeconds,
        startedAtMillis: 0,
        lastResumedAtMillis: c.lastResumedAtMillis,
        targetSeconds: 1800,
        notes: '',
        revision: 1,
        updatedByDevice: 'web',
      };
      expect(computeTimerElapsedSeconds(session, c.nowMillis), c.name).toBe(c.expectedSeconds);
    }
  });

  it('matches calendarAndLeapYearCases', () => {
    for (const c of vectors.calendarAndLeapYearCases) {
      expect(isLeapYear(c.year), `leap_${c.year}`).toBe(c.expectedLeap);
      expect(daysInMonth(c.year, c.month), `days_${c.year}_${c.month}`).toBe(c.expectedDays);
    }
  });

  it('matches streakAndPerfectDayScenario', () => {
    const s = vectors.streakAndPerfectDayScenario;
    const settings: Pick<UserSettings, 'restDays'> = { restDays: s.restDays };
    const goals: Goal[] = s.goals.map((g, idx) => ({
      id: g.id,
      userId: 'vec',
      title: g.id,
      description: '',
      category: 'Test',
      iconName: 'flag',
      colorHex: '#2563EB',
      kind: 'HABIT',
      trackingType: 'DURATION',
      dailyTarget: g.dailyTarget,
      unit: 'min',
      priority: 'MEDIUM',
      status: 'ACTIVE',
      scheduledDays: g.scheduledDays,
      sortOrder: idx,
      startDate: g.startDate,
      checklistItems: [],
    }));
    const records: DailyRecord[] = s.records.map((r) => ({
      id: `${r.date}_${r.goalId}`,
      userId: 'vec',
      date: r.date,
      goalId: r.goalId,
      goalTitleSnapshot: r.goalId,
      trackingType: 'DURATION',
      targetValue: r.targetValue,
      actualValue: r.actualValue,
      completed: r.completed,
      notes: '',
      practiceTags: [],
      checklistDoneIndices: [],
    }));
    const byKey = new Map(records.map((r) => [`${r.date}_${r.goalId}`, r]));

    const streaks = computeStreaks(s.todayDate, goals, records, settings);
    expect(streaks.currentStreak).toBe(s.expected.currentStreak);
    expect(streaks.longestStreak).toBe(s.expected.longestStreak);
    expect(streaks.perfectDaysTotal).toBe(s.expected.perfectDaysTotal);

    const todayEval = evaluateDay(s.todayDate, s.todayDate, goals, byKey, settings);
    expect(todayEval.completionPercent).toBeCloseTo(s.expected.todayCompletionPercent, 4);

    const futureEval = evaluateDay('2026-12-05', s.todayDate, goals, byKey, settings);
    expect(futureEval.dayState).toBe(s.expected.futureDateState);

    const restEval = evaluateDay('2026-11-29', s.todayDate, goals, byKey, settings);
    expect(restEval.dayState).toBe(s.expected.restDayState);
  });
});

describe('DemoWebRepository V4 Timer State Machine & Linked Goal Sync', () => {
  it('transitions start -> pause -> resume -> finish and updates linked goal & summaries', async () => {
    const repo = new DemoWebRepository();
    let categories: ActivityCategory[] = [];
    let activeTimer: ActiveTimerSession | null = null;
    let dailySummaries: DailySummaryDoc[] = [];
    const readTimer = (): ActiveTimerSession | null => activeTimer;

    const noop = () => {};
    const listeners: WorkspaceListeners = {
      onProfile: noop,
      onSettings: noop,
      onGoals: noop,
      onRecords: noop,
      onTasks: noop,
      onYearlyPlans: noop,
      onWeeklyPlans: noop,
      onReminders: noop,
      onCategories: (c) => {
        categories = c;
      },
      onActiveTimer: (t) => {
        activeTimer = t;
      },
      onRecentSessions: noop,
      onTargets: noop,
      onNavPrefs: noop,
      onDailySummaries: (d) => {
        dailySummaries = d;
      },
      onWeeklySummaries: noop,
      onMonthlySummaries: noop,
      onSyncStatus: noop,
    };

    const unsub = repo.subscribeWorkspace('demo', false, 'UTC', listeners);
    expect(categories.length).toBeGreaterThanOrEqual(4);
    const linked = categories.find((c) => Boolean(c.linkedGoalId)) ?? categories[0];

    await repo.startTimerSession('demo', linked, null, 1800, 'Scale drills');
    expect(readTimer()?.state).toBe('RUNNING');
    expect(readTimer()?.revision).toBe(1);

    await repo.pauseTimerSession();
    expect(readTimer()?.state).toBe('PAUSED');
    expect(readTimer()?.revision).toBe(2);

    await repo.resumeTimerSession();
    expect(readTimer()?.state).toBe('RUNNING');
    expect(readTimer()?.revision).toBe(3);

    const today = new Date().toISOString().slice(0, 10);
    const logged = await repo.finishTimerSession('demo', today, 'Wrapped up cleanly');
    expect(logged.actualSeconds).toBeGreaterThanOrEqual(1);
    expect(logged.notes).toBe('Wrapped up cleanly');
    expect(readTimer()).toBeNull();
    expect(dailySummaries.some((d) => d.date === today && d.completedSessionsCount >= 1)).toBe(true);

    unsub();
  });
});
