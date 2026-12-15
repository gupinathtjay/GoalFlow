import React, { useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, Save } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { addDays, parseYearMonthDay, weekDatesMondayToSunday, weekKey } from '../lib/calendar';
import { applicableGoalsForDate, computeMonthlyBreakdownsForYear, evaluateDay } from '../lib/deterministic';

export const PlannersPage: React.FC = () => {
  const {
    userId,
    repo,
    goals,
    records,
    recordsByKey,
    settings,
    todayDate,
    weeklyPlans,
    yearlyPlans,
    logDailyProgress,
    showToast,
  } = useGoalFlow();

  const [tab, setTab] = useState<'daily' | 'weekly' | 'yearly'>('daily');
  const [selectedDate, setSelectedDate] = useState(todayDate);

  const daySummary = useMemo(
    () => evaluateDay(selectedDate, todayDate, goals, recordsByKey, settings),
    [selectedDate, todayDate, goals, recordsByKey, settings]
  );
  const dayGoals = useMemo(
    () => applicableGoalsForDate(goals, selectedDate, settings.restDays),
    [goals, selectedDate, settings.restDays]
  );

  // Weekly plan state matching Android & firestore.rules
  const currentWeekKey = weekKey(todayDate);
  const weekDates = weekDatesMondayToSunday(todayDate);
  const existingWeekly = weeklyPlans.find((w) => w.id === currentWeekKey || w.weekKey === currentWeekKey);
  const [weeklyReflection, setWeeklyReflection] = useState(existingWeekly?.reflection ?? '');
  const [focusGoalIds, setFocusGoalIds] = useState<string[]>(existingWeekly?.focusGoalIds ?? []);

  // Yearly plan state matching Android & firestore.rules
  const currentYear = parseYearMonthDay(todayDate)?.[0] ?? 2026;
  const existingYearly = yearlyPlans.find((y) => y.year === currentYear);
  const [focusTheme, setFocusTheme] = useState(existingYearly?.focusTheme ?? '');
  const [yearlyNotes, setYearlyNotes] = useState(existingYearly?.notes ?? '');

  const monthlyMatrix = useMemo(
    () => computeMonthlyBreakdownsForYear(currentYear, todayDate, goals, records, settings),
    [currentYear, todayDate, goals, records, settings]
  );

  const saveWeekly = async (e: React.FormEvent) => {
    e.preventDefault();
    await repo.saveWeeklyPlan(userId, {
      id: currentWeekKey,
      userId,
      weekKey: currentWeekKey,
      reflection: weeklyReflection,
      focusGoalIds,
    });
    showToast('Weekly reflection saved');
  };

  const saveYearly = async (e: React.FormEvent) => {
    e.preventDefault();
    await repo.saveYearlyPlan(userId, {
      id: String(currentYear),
      userId,
      year: currentYear,
      focusTheme,
      targetGoalsCount: goals.filter((g) => g.status !== 'ARCHIVED').length,
      notes: yearlyNotes,
    });
    showToast('Yearly plan saved');
  };

  const toggleFocusGoal = (id: string) => {
    setFocusGoalIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Planners</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Daily tracker, weekly reflection, and yearly execution matrix</p>
        </div>
        <div className="inline-flex rounded-xl bg-slate-200/70 dark:bg-slate-800 p-1">
          {(['daily', 'weekly', 'yearly'] as const).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setTab(t)}
              className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold capitalize transition ${
                tab === t ? 'bg-white dark:bg-slate-900 text-blue-600 shadow-sm' : 'text-slate-600 dark:text-slate-300'
              }`}
            >
              {t}
            </button>
          ))}
        </div>
      </div>

      {tab === 'daily' && (
        <div className="space-y-4">
          <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setSelectedDate(addDays(selectedDate, -1))}
                className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800"
                aria-label="Previous day"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <input
                type="date"
                value={selectedDate}
                onChange={(e) => setSelectedDate(e.target.value)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-1.5 text-sm font-semibold"
              />
              <button
                type="button"
                onClick={() => setSelectedDate(addDays(selectedDate, 1))}
                className="p-2 rounded-xl border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800"
                aria-label="Next day"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
            <div className="text-sm font-semibold">
              {Math.round(daySummary.completionPercent)}% • {daySummary.completedGoalsCount}/{daySummary.applicableGoalsCount} completed
            </div>
          </div>

          <div className="space-y-2.5">
            {dayGoals.map((goal) => {
              const rec = recordsByKey.get(`${selectedDate}_${goal.id}`);
              const actual = rec?.actualValue ?? 0;
              const target = Math.max(1, goal.dailyTarget);
              return (
                <div
                  key={goal.id}
                  className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex flex-wrap items-center justify-between gap-3"
                >
                  <div>
                    <p className="font-semibold text-sm">{goal.title}</p>
                    <p className="text-xs text-slate-500">
                      Target: {target} {goal.unit} • Logged: {Math.round(actual)} {goal.unit}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <input
                      type="number"
                      min={0}
                      step="any"
                      value={actual}
                      onChange={(e) => {
                        const v = Number.parseFloat(e.target.value);
                        if (!Number.isNaN(v)) {
                          logDailyProgress(selectedDate, goal, v, rec?.notes ?? '');
                        }
                      }}
                      className="w-24 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-1.5 text-sm"
                    />
                    <button
                      type="button"
                      onClick={() => logDailyProgress(selectedDate, goal, rec?.completed ? 0 : target, rec?.notes ?? '')}
                      className={`px-3 py-1.5 rounded-xl text-xs font-semibold ${
                        rec?.completed ? 'bg-emerald-600 text-white' : 'bg-blue-600 text-white'
                      }`}
                    >
                      {rec?.completed ? 'Completed' : 'Complete'}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {tab === 'weekly' && (
        <form onSubmit={saveWeekly} className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-bold text-lg">Week {currentWeekKey} ({weekDates[0]} → {weekDates[6]})</h2>
            <button type="submit" className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
              <Save className="w-3.5 h-3.5" /> Save Reflection
            </button>
          </div>
          <div>
            <p className="text-xs font-semibold text-slate-500 mb-2">Priority Focus Goals</p>
            <div className="flex flex-wrap gap-1.5">
              {goals.filter((g) => g.status !== 'ARCHIVED').map((g) => {
                const selected = focusGoalIds.includes(g.id);
                return (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => toggleFocusGoal(g.id)}
                    className={`px-3 py-1 rounded-full text-xs font-medium border ${
                      selected ? 'bg-blue-600 text-white border-blue-600' : 'border-slate-200 dark:border-slate-700'
                    }`}
                  >
                    {g.title}
                  </button>
                );
              })}
            </div>
          </div>
          <div className="space-y-1">
            <label className="text-xs font-semibold text-slate-500">Weekly Reflection &amp; Next-Week Adjustments</label>
            <textarea
              rows={4}
              value={weeklyReflection}
              onChange={(e) => setWeeklyReflection(e.target.value)}
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent p-3 text-sm"
            />
          </div>
        </form>
      )}

      {tab === 'yearly' && (
        <div className="space-y-5">
          <form onSubmit={saveYearly} className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-bold text-lg">{currentYear} Vision &amp; Focus</h2>
              <button type="submit" className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
                <Save className="w-3.5 h-3.5" /> Save Yearly Plan
              </button>
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-500">Focus Theme</label>
              <input
                type="text"
                value={focusTheme}
                onChange={(e) => setFocusTheme(e.target.value)}
                placeholder="e.g., Deep Consistency & Daily Guitar Mastery"
                className="w-full mt-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-500">Yearly Notes &amp; Milestones</label>
              <textarea
                rows={4}
                value={yearlyNotes}
                onChange={(e) => setYearlyNotes(e.target.value)}
                className="w-full mt-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent p-3 text-sm"
              />
            </div>
          </form>

          <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5">
            <h3 className="font-bold text-base mb-3">{currentYear} Monthly Performance Matrix</h3>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3">
              {monthlyMatrix.map((m) => (
                <div key={m.month} className="rounded-xl border border-slate-100 dark:border-slate-800 p-3 bg-slate-50/70 dark:bg-slate-800/40">
                  <div className="flex items-center justify-between text-xs font-semibold">
                    <span>Month {m.month}</span>
                    <span className="text-blue-600 dark:text-blue-400">{Math.round(m.completionPercent)}%</span>
                  </div>
                  <p className="text-[11px] text-slate-500 mt-1">
                    {m.completedEntries} done • {m.perfectDays} perfect
                  </p>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
