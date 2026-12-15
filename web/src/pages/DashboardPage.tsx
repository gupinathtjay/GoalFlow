import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check, Flame, Minus, Plus, Timer, Award, CalendarCheck, TrendingUp } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import {
  applicableGoalsForDate,
  formatCompactDuration,
  recordProgressPercent,
} from '../lib/deterministic';
import { Goal } from '../types/models';
import { CompletionRingSvg } from '../components/SvgCharts';
import { GoalFlowIcon } from '../components/IconResolver';

export const DashboardPage: React.FC = () => {
  const {
    userId,
    repo,
    goals,
    recordsByKey,
    tasks,
    settings,
    todayDate,
    todaySummary,
    streakSummary,
    recentActivity,
    activityCategories,
    recentSessions,
    dailySummaries,
    navigationPreferences,
    logDailyProgress,
    showToast,
  } = useGoalFlow();
  const navigate = useNavigate();

  const [quickGoalTitle, setQuickGoalTitle] = useState('');
  const [quickTaskTitle, setQuickTaskTitle] = useState('');

  const todayGoals = useMemo(
    () => applicableGoalsForDate(goals, todayDate, settings.restDays),
    [goals, todayDate, settings.restDays]
  );

  const todayTasks = useMemo(
    () => tasks.filter((t) => t.dueDate <= todayDate).slice(0, 6),
    [tasks, todayDate]
  );

  const todayFocusSummary = useMemo(() => {
    const doc = dailySummaries.find((d) => d.date === todayDate);
    if (doc) {
      return {
        totalSec: doc.totalFocusedSeconds,
        count: doc.completedSessionsCount,
      };
    }
    const todays = recentSessions.filter((s) => s.date === todayDate && s.status !== 'CANCELLED');
    return {
      totalSec: todays.reduce((a, b) => a + b.actualSeconds, 0),
      count: todays.length,
    };
  }, [dailySummaries, recentSessions, todayDate]);

  const activeCategories = useMemo(
    () => activityCategories.filter((c) => c.status !== 'ARCHIVED'),
    [activityCategories]
  );

  const favoriteCategories = useMemo(() => {
    const favIds = new Set(navigationPreferences.favoriteCategoryIds ?? []);
    const matched = activeCategories.filter((c) => favIds.has(c.id));
    return (matched.length > 0 ? matched : activeCategories).slice(0, 5);
  }, [activeCategories, navigationPreferences.favoriteCategoryIds]);

  const handleQuickGoal = async (e: React.FormEvent) => {
    e.preventDefault();
    const title = quickGoalTitle.trim();
    if (!title) return;
    await repo.saveGoal(userId, {
      id: `goal_${Date.now()}`,
      userId,
      title,
      description: '',
      category: 'Personal',
      iconName: 'flag',
      colorHex: '#2563EB',
      kind: 'HABIT',
      trackingType: 'BOOLEAN',
      dailyTarget: 1,
      unit: 'done',
      priority: 'MEDIUM',
      status: 'ACTIVE',
      scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: goals.length,
      startDate: todayDate,
      checklistItems: [],
    });
    setQuickGoalTitle('');
    showToast('Habit added');
  };

  const handleQuickTask = async (e: React.FormEvent) => {
    e.preventDefault();
    const title = quickTaskTitle.trim();
    if (!title) return;
    await repo.saveTask(userId, {
      id: `task_${Date.now()}`,
      userId,
      title,
      description: '',
      dueDate: todayDate,
      priority: 'MEDIUM',
      completed: false,
    });
    setQuickTaskTitle('');
    showToast('Task added');
  };

  const incrementGoal = async (goal: Goal, delta: number) => {
    const rec = recordsByKey.get(`${todayDate}_${goal.id}`);
    const cur = rec?.actualValue ?? 0;
    const step = goal.trackingType === 'BOOLEAN' ? (cur >= 1 ? 0 : 1) : delta;
    const next = goal.trackingType === 'BOOLEAN' ? step : Math.max(0, cur + step);
    await logDailyProgress(todayDate, goal, next, rec?.notes ?? '', rec?.practiceTags ?? [], rec?.checklistDoneIndices ?? []);
  };

  return (
    <div className="space-y-6">
      {/* Hero Summary Card */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 sm:p-6 shadow-sm flex flex-col sm:flex-row items-center justify-between gap-6">
        <div className="flex items-center gap-5">
          <CompletionRingSvg percent={todaySummary.completionPercent} label="Today" />
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-blue-600 dark:text-blue-400">{todayDate}</p>
            <h1 className="text-xl sm:text-2xl font-bold mt-0.5">
              {todaySummary.isRestDay
                ? 'Rest Day'
                : todaySummary.isPerfectDay
                ? 'Perfect Day Achieved'
                : `${todaySummary.completedGoalsCount} of ${todaySummary.applicableGoalsCount} goals complete`}
            </h1>
            <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
              {todaySummary.isRestDay
                ? 'Scheduled rest day — streaks remain protected.'
                : 'Keep logging habits and focus sessions to lock in your streak.'}
            </p>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 w-full sm:w-auto">
          <KpiTile icon={<Flame className="w-4 h-4 text-amber-500" />} label="Streak" value={`${streakSummary.currentStreak}d`} />
          <KpiTile icon={<Award className="w-4 h-4 text-emerald-500" />} label="Perfect" value={`${streakSummary.perfectDaysTotal}`} />
          <KpiTile icon={<CalendarCheck className="w-4 h-4 text-blue-500" />} label="Week" value={`${Math.round(streakSummary.weeklyConsistencyPercent)}%`} />
          <KpiTile icon={<TrendingUp className="w-4 h-4 text-indigo-500" />} label="Month" value={`${Math.round(streakSummary.monthlyConsistencyPercent)}%`} />
        </div>
      </section>

      {/* Focus Studio Summary Card */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 shadow-sm space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 rounded-xl bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center">
              <Timer className="w-5 h-5" />
            </div>
            <div>
              <h2 className="font-bold text-base">Focus Studio Today</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {formatCompactDuration(todayFocusSummary.totalSec)} focused across {todayFocusSummary.count} session{todayFocusSummary.count === 1 ? '' : 's'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => navigate('/studio')}
            className="rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold px-3.5 py-2 transition"
          >
            Open Activity Studio
          </button>
        </div>

        {favoriteCategories.length > 0 && (
          <div className="flex flex-wrap gap-2 pt-1">
            {favoriteCategories.map((cat) => (
              <button
                key={cat.id}
                type="button"
                onClick={() => navigate(`/studio/${encodeURIComponent(cat.id)}`)}
                className="inline-flex items-center gap-1.5 rounded-full border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800/70 hover:bg-slate-100 dark:hover:bg-slate-800 px-3 py-1.5 text-xs font-medium transition"
              >
                <span className="h-2 w-2 rounded-full" style={{ backgroundColor: cat.colorHex }} />
                <GoalFlowIcon name={cat.iconName} className="w-3.5 h-3.5" />
                <span>{cat.name}</span>
              </button>
            ))}
          </div>
        )}
      </section>

      {/* Quick Add Row */}
      <div className="grid md:grid-cols-2 gap-4">
        <form onSubmit={handleQuickGoal} className="flex gap-2">
          <input
            type="text"
            value={quickGoalTitle}
            onChange={(e) => setQuickGoalTitle(e.target.value)}
            placeholder="Quick-add daily habit..."
            className="flex-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm"
          />
          <button type="submit" className="rounded-xl bg-slate-900 dark:bg-blue-600 text-white px-4 py-2.5 text-xs font-semibold">
            Add Habit
          </button>
        </form>
        <form onSubmit={handleQuickTask} className="flex gap-2">
          <input
            type="text"
            value={quickTaskTitle}
            onChange={(e) => setQuickTaskTitle(e.target.value)}
            placeholder="Quick-add task for today..."
            className="flex-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3.5 py-2.5 text-sm"
          />
          <button type="submit" className="rounded-xl bg-slate-900 dark:bg-blue-600 text-white px-4 py-2.5 text-xs font-semibold">
            Add Task
          </button>
        </form>
      </div>

      {/* Main Two-Column Grid */}
      <div className="grid lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-lg">Today&apos;s Habits &amp; Goals ({todayGoals.length})</h2>
            <button type="button" onClick={() => navigate('/goals')} className="text-xs font-semibold text-blue-600 dark:text-blue-400">
              Manage All
            </button>
          </div>

          {todayGoals.length === 0 ? (
            <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-6 text-center text-sm text-slate-500">
              No habits scheduled for today. Add one above or switch off Rest Day in Settings.
            </div>
          ) : (
            <div className="space-y-2.5">
              {todayGoals.map((goal) => {
                const rec = recordsByKey.get(`${todayDate}_${goal.id}`);
                const actual = rec?.actualValue ?? 0;
                const target = Math.max(1, goal.dailyTarget);
                const done = rec?.completed ?? false;
                const pct = rec ? recordProgressPercent(rec) : 0;
                const step = goal.trackingType === 'DURATION' ? 10 : 1;

                return (
                  <div
                    key={goal.id}
                    className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      <div
                        className="h-10 w-10 rounded-xl flex items-center justify-center shrink-0 text-white"
                        style={{ backgroundColor: goal.colorHex || '#2563EB' }}
                      >
                        <GoalFlowIcon name={goal.iconName} className="w-5 h-5" />
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          <p className={`font-semibold text-sm truncate ${done ? 'line-through text-slate-400' : ''}`}>
                            {goal.title}
                          </p>
                          <span className="text-[11px] px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-500">
                            {goal.category}
                          </span>
                        </div>
                        <div className="mt-1.5 flex items-center gap-2">
                          <div className="h-1.5 flex-1 max-w-[180px] rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                            <div
                              className="h-full rounded-full transition-all"
                              style={{ width: `${Math.round(pct)}%`, backgroundColor: goal.colorHex || '#2563EB' }}
                            />
                          </div>
                          <span className="text-xs text-slate-500 tabular-nums">
                            {Math.round(actual)} / {Math.round(target)} {goal.unit}
                          </span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center gap-1.5 shrink-0">
                      {goal.trackingType !== 'BOOLEAN' && (
                        <>
                          <button
                            type="button"
                            onClick={() => incrementGoal(goal, -step)}
                            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
                            aria-label={`Decrease ${goal.title}`}
                          >
                            <Minus className="w-3.5 h-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => incrementGoal(goal, step)}
                            className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800"
                            aria-label={`Increase ${goal.title}`}
                          >
                            <Plus className="w-3.5 h-3.5" />
                          </button>
                        </>
                      )}
                      <button
                        type="button"
                        onClick={() =>
                          logDailyProgress(
                            todayDate,
                            goal,
                            done ? 0 : target,
                            rec?.notes ?? '',
                            rec?.practiceTags ?? [],
                            rec?.checklistDoneIndices ?? []
                          )
                        }
                        className={`h-9 px-3 rounded-xl text-xs font-semibold inline-flex items-center gap-1 transition ${
                          done
                            ? 'bg-emerald-600 text-white'
                            : 'bg-slate-100 dark:bg-slate-800 text-slate-700 dark:text-slate-200 hover:bg-blue-600 hover:text-white'
                        }`}
                      >
                        <Check className="w-3.5 h-3.5" />
                        {done ? 'Done' : 'Check'}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Side Column: Today's Tasks & Recent Activity */}
        <div className="space-y-6">
          <section className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="font-bold text-base">Tasks</h2>
              <button type="button" onClick={() => navigate('/tasks')} className="text-xs font-semibold text-blue-600 dark:text-blue-400">
                View All
              </button>
            </div>
            {todayTasks.length === 0 ? (
              <p className="text-xs text-slate-500">No pending tasks due today.</p>
            ) : (
              <div className="space-y-2">
                {todayTasks.map((t) => (
                  <label
                    key={t.id}
                    className="flex items-start gap-2.5 p-2 rounded-xl hover:bg-slate-50 dark:hover:bg-slate-800/60 cursor-pointer"
                  >
                    <input
                      type="checkbox"
                      checked={t.completed}
                      onChange={() => repo.toggleTaskCompleted(userId, t.id, !t.completed)}
                      className="mt-0.5 rounded border-slate-300 text-blue-600"
                    />
                    <div className="min-w-0">
                      <p className={`text-sm font-medium ${t.completed ? 'line-through text-slate-400' : ''}`}>{t.title}</p>
                      <p className="text-[11px] text-slate-400">{t.dueDate} • {t.priority}</p>
                    </div>
                  </label>
                ))}
              </div>
            )}
          </section>

          {settings.showRecentActivity && (
            <section className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-3">
              <h2 className="font-bold text-base">Recent Activity</h2>
              {recentActivity.length === 0 ? (
                <p className="text-xs text-slate-500">Log a habit or complete a focus session to see activity here.</p>
              ) : (
                <div className="space-y-2">
                  {recentActivity.slice(0, 6).map((item) => (
                    <div key={item.id} className="flex items-center justify-between text-xs py-1 border-b border-slate-100 dark:border-slate-800 last:border-0">
                      <div className="min-w-0 pr-2">
                        <p className="font-medium truncate">{item.title}</p>
                        <p className="text-slate-400">{item.subtitle}</p>
                      </div>
                      <span
                        className={`h-2 w-2 rounded-full shrink-0 ${item.isCompleted ? 'bg-emerald-500' : 'bg-amber-400'}`}
                      />
                    </div>
                  ))}
                </div>
              )}
            </section>
          )}
        </div>
      </div>
    </div>
  );
};

const KpiTile: React.FC<{ icon: React.ReactNode; label: string; value: string }> = ({ icon, label, value }) => (
  <div className="rounded-2xl bg-slate-50 dark:bg-slate-800/70 px-3.5 py-2.5 border border-slate-100 dark:border-slate-800 text-center min-w-[78px]">
    <div className="flex items-center justify-center gap-1 text-xs text-slate-500 dark:text-slate-400">
      {icon}
      <span>{label}</span>
    </div>
    <p className="text-base font-bold mt-0.5 tabular-nums">{value}</p>
  </div>
);
