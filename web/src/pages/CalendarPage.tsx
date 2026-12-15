import React, { useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { datesInMonth, isoDayOfWeek, parseYearMonthDay } from '../lib/calendar';
import { CalendarDayState, evaluateDay } from '../lib/deterministic';

export const CalendarPage: React.FC = () => {
  const { goals, recordsByKey, settings, todayDate } = useGoalFlow();
  const parsedToday = parseYearMonthDay(todayDate) ?? [2026, 12, 1];
  const [year, setYear] = useState(parsedToday[0]);
  const [month, setMonth] = useState(parsedToday[1]);
  const [selectedDate, setSelectedDate] = useState(todayDate);

  const monthDates = useMemo(() => datesInMonth(year, month), [year, month]);
  const leadingBlanks = monthDates.length > 0 ? isoDayOfWeek(monthDates[0]) - 1 : 0;

  const dayCells = useMemo(
    () =>
      monthDates.map((d) => ({
        date: d,
        dayNum: Number.parseInt(d.slice(8, 10), 10),
        eval: evaluateDay(d, todayDate, goals, recordsByKey, settings),
      })),
    [monthDates, todayDate, goals, recordsByKey, settings]
  );

  const selectedSummary = useMemo(
    () => evaluateDay(selectedDate, todayDate, goals, recordsByKey, settings),
    [selectedDate, todayDate, goals, recordsByKey, settings]
  );

  const prevMonth = () => {
    if (month === 1) {
      setYear((y) => y - 1);
      setMonth(12);
    } else setMonth((m) => m - 1);
  };
  const nextMonth = () => {
    if (month === 12) {
      setYear((y) => y + 1);
      setMonth(1);
    } else setMonth((m) => m + 1);
  };

  const badgeCls = (s: CalendarDayState) => {
    switch (s) {
      case 'PERFECT':
        return 'bg-emerald-500 text-white';
      case 'COMPLETED':
        return 'bg-blue-600 text-white';
      case 'PARTIAL':
        return 'bg-amber-400 text-slate-900';
      case 'MISSED':
        return 'bg-rose-400 text-white';
      case 'REST':
        return 'bg-purple-200 dark:bg-purple-900/60 text-purple-900 dark:text-purple-100';
      case 'FUTURE':
        return 'bg-slate-50 dark:bg-slate-800/40 text-slate-400';
      default:
        return 'bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300';
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Calendar</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">Daily execution states &amp; leap-year aware history</p>
        </div>
        <div className="flex items-center gap-2">
          <button type="button" onClick={prevMonth} className="p-2 rounded-xl border border-slate-200 dark:border-slate-700" aria-label="Previous month">
            <ChevronLeft className="w-4 h-4" />
          </button>
          <span className="font-bold text-sm px-2">
            {year}-{String(month).padStart(2, '0')}
          </span>
          <button type="button" onClick={nextMonth} className="p-2 rounded-xl border border-slate-200 dark:border-slate-700" aria-label="Next month">
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>

      <div className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 sm:p-5 space-y-3">
        <div className="grid grid-cols-7 gap-2 text-center text-xs font-semibold text-slate-400">
          {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((d) => (
            <div key={d}>{d}</div>
          ))}
        </div>
        <div className="grid grid-cols-7 gap-2">
          {Array.from({ length: leadingBlanks }).map((_, i) => (
            <div key={`b_${i}`} />
          ))}
          {dayCells.map((c) => (
            <button
              key={c.date}
              type="button"
              onClick={() => setSelectedDate(c.date)}
              className={`aspect-square rounded-2xl flex flex-col items-center justify-center text-xs font-bold transition ${badgeCls(
                c.eval.dayState
              )} ${selectedDate === c.date ? 'ring-2 ring-offset-2 ring-blue-600 dark:ring-offset-slate-900' : ''}`}
            >
              <span>{c.dayNum}</span>
              {c.eval.applicableGoalsCount > 0 && c.eval.dayState !== 'FUTURE' && (
                <span className="text-[10px] font-normal opacity-90">{Math.round(c.eval.completionPercent)}%</span>
              )}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap gap-3 pt-2 text-[11px] text-slate-500">
          <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-emerald-500" /> Perfect</span>
          <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-blue-600" /> Completed (≥80%)</span>
          <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-amber-400" /> Partial</span>
          <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-rose-400" /> Missed</span>
          <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-purple-300" /> Rest</span>
        </div>
      </div>

      <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex items-center justify-between">
        <div>
          <p className="text-xs font-semibold text-slate-400">Selected Date: {selectedDate}</p>
          <p className="font-bold text-base mt-0.5">
            {selectedSummary.dayState} • {selectedSummary.completedGoalsCount}/{selectedSummary.applicableGoalsCount} goals complete
          </p>
        </div>
        <span className="text-lg font-bold text-blue-600 dark:text-blue-400">{Math.round(selectedSummary.completionPercent)}%</span>
      </div>
    </div>
  );
};
