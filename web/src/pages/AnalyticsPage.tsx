import React, { useMemo, useState } from 'react';
import { useGoalFlow } from '../context/AppContext';
import { addDays, dateRange, datesInMonth, parseYearMonthDay, weekDatesMondayToSunday } from '../lib/calendar';
import {
  computeGoalPerformance,
  computeMonthlyBreakdownsForYear,
  evaluateDay,
  formatCompactDuration,
} from '../lib/deterministic';
import { GoalPerformanceBars, HeatmapGrid, MonthlyBarChartSvg, TrendLineChartSvg } from '../components/SvgCharts';

export const AnalyticsPage: React.FC = () => {
  const {
    goals,
    records,
    recordsByKey,
    settings,
    todayDate,
    streakSummary,
    activityCategories,
    recentSessions,
    dailySummaries,
  } = useGoalFlow();

  const [scope, setScope] = useState<'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY'>('WEEKLY');
  const currentYear = parseYearMonthDay(todayDate)?.[0] ?? 2026;
  const currentMonth = parseYearMonthDay(todayDate)?.[1] ?? 12;

  const trendPoints = useMemo(() => {
    const start = addDays(todayDate, -29);
    return dateRange(start, todayDate).map((d) => {
      const ev = evaluateDay(d, todayDate, goals, recordsByKey, settings);
      return { label: d, value: ev.isRestDay ? 100 : ev.completionPercent };
    });
  }, [todayDate, goals, recordsByKey, settings]);

  const monthlyStats = useMemo(
    () => computeMonthlyBreakdownsForYear(currentYear, todayDate, goals, records, settings),
    [currentYear, todayDate, goals, records, settings]
  );

  const heatmapDays = useMemo(() => {
    const start = addDays(todayDate, -83); // 12 weeks
    return dateRange(start, todayDate).map((d) => {
      const ev = evaluateDay(d, todayDate, goals, recordsByKey, settings);
      return { date: d, state: ev.dayState, percent: ev.completionPercent };
    });
  }, [todayDate, goals, recordsByKey, settings]);

  const goalPerf = useMemo(() => {
    const dates =
      scope === 'DAILY'
        ? [todayDate]
        : scope === 'WEEKLY'
        ? weekDatesMondayToSunday(todayDate)
        : scope === 'MONTHLY'
        ? datesInMonth(currentYear, currentMonth)
        : dateRange(`${currentYear}-01-01`, todayDate);
    return computeGoalPerformance(
      goals.filter((g) => g.status !== 'ARCHIVED'),
      records,
      dates,
      todayDate
    );
  }, [scope, todayDate, currentYear, currentMonth, goals, records]);

  // Focus Studio category time breakdown using dailySummaries with fallback to recentSessions for uncovered dates (prevent double-counting)
  const studioBreakdown = useMemo(() => {
    const dateSet = new Set(
      scope === 'DAILY'
        ? [todayDate]
        : scope === 'WEEKLY'
        ? weekDatesMondayToSunday(todayDate)
        : scope === 'MONTHLY'
        ? datesInMonth(currentYear, currentMonth)
        : dateRange(`${currentYear}-01-01`, todayDate)
    );
    const byCat = new Map<string, number>();
    const coveredDates = new Set<string>();

    for (const d of dailySummaries) {
      if (dateSet.has(d.date)) {
        coveredDates.add(d.date);
        for (const [catId, sec] of Object.entries(d.categorySeconds || {})) {
          byCat.set(catId, (byCat.get(catId) ?? 0) + sec);
        }
      }
    }
    for (const s of recentSessions) {
      if (s.status !== 'CANCELLED' && dateSet.has(s.date) && !coveredDates.has(s.date)) {
        byCat.set(s.categoryId, (byCat.get(s.categoryId) ?? 0) + s.actualSeconds);
      }
    }

    const totalSec = Array.from(byCat.values()).reduce((a, b) => a + b, 0);
    const rows = Array.from(byCat.entries())
      .map(([catId, sec]) => {
        const cat = activityCategories.find((c) => c.id === catId);
        return {
          catId,
          name: cat?.name ?? catId,
          colorHex: cat?.colorHex ?? '#2563EB',
          seconds: sec,
          percent: totalSec > 0 ? (sec / totalSec) * 100 : 0,
        };
      })
      .sort((a, b) => b.seconds - a.seconds);
    return { totalSec, rows };
  }, [scope, todayDate, currentYear, currentMonth, dailySummaries, recentSessions, activityCategories]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Analytics</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Deterministic consistency trends, streaks, and Focus Studio breakdowns
          </p>
        </div>
        <div className="inline-flex rounded-xl bg-slate-200/70 dark:bg-slate-800 p-1">
          {(['DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY'] as const).map((s) => (
            <button
              key={s}
              type="button"
              onClick={() => setScope(s)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition ${
                scope === s ? 'bg-white dark:bg-slate-900 text-blue-600 shadow-sm' : 'text-slate-600 dark:text-slate-300'
              }`}
            >
              {s}
            </button>
          ))}
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <StatCard label="Current Streak" value={`${streakSummary.currentStreak} days`} />
        <StatCard label="Longest Streak" value={`${streakSummary.longestStreak} days`} />
        <StatCard label="Weekly Consistency" value={`${Math.round(streakSummary.weeklyConsistencyPercent)}%`} />
        <StatCard label="Perfect Days" value={`${streakSummary.perfectDaysTotal}`} />
      </div>

      {/* Focus Studio Breakdown */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-bold text-base">Focus Studio Time Breakdown ({scope})</h2>
          <span className="text-sm font-bold text-blue-600 dark:text-blue-400">
            {formatCompactDuration(studioBreakdown.totalSec)} total
          </span>
        </div>
        {studioBreakdown.rows.length === 0 ? (
          <p className="text-sm text-slate-500">No completed focus sessions recorded in this range.</p>
        ) : (
          <div className="space-y-2.5">
            {studioBreakdown.rows.map((r) => (
              <div key={r.catId} className="space-y-1">
                <div className="flex justify-between text-xs font-semibold">
                  <span>{r.name}</span>
                  <span>
                    {formatCompactDuration(r.seconds)} ({Math.round(r.percent)}%)
                  </span>
                </div>
                <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                  <div className="h-full rounded-full" style={{ width: `${Math.round(r.percent)}%`, backgroundColor: r.colorHex }} />
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Trend + Monthly Charts */}
      <div className="grid lg:grid-cols-2 gap-6">
        <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-2">
          <h2 className="font-bold text-base">30-Day Consistency Trend</h2>
          <TrendLineChartSvg points={trendPoints} />
        </section>

        <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-2">
          <h2 className="font-bold text-base">{currentYear} Monthly Performance</h2>
          <MonthlyBarChartSvg stats={monthlyStats} />
        </section>
      </div>

      {/* Heatmap + Goal Performance */}
      <div className="grid lg:grid-cols-2 gap-6">
        <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-3">
          <h2 className="font-bold text-base">12-Week Execution Heatmap</h2>
          <HeatmapGrid days={heatmapDays} />
        </section>

        <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-3">
          <h2 className="font-bold text-base">Goal Completion Breakdown ({scope})</h2>
          <GoalPerformanceBars stats={goalPerf} />
        </section>
      </div>
    </div>
  );
};

const StatCard: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4">
    <p className="text-xs text-slate-500">{label}</p>
    <p className="text-xl font-bold mt-1">{value}</p>
  </div>
);
