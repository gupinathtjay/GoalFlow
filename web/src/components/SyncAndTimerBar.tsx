import React from 'react';
import { useNavigate } from 'react-router-dom';
import { CheckCircle2, CloudOff, Pause, Play, RefreshCw, Square, X } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { formatDurationClock } from '../lib/deterministic';

export const SyncStatusBadge: React.FC = () => {
  const { syncStatus, isDemo } = useGoalFlow();
  if (isDemo) {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 dark:bg-indigo-950/60 px-2.5 py-1 text-xs font-medium text-indigo-700 dark:text-indigo-300 border border-indigo-200 dark:border-indigo-800">
        <span className="h-2 w-2 rounded-full bg-indigo-500" />
        Demo Local
      </span>
    );
  }
  const map = {
    SYNCED: {
      cls: 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/60 dark:text-emerald-300 dark:border-emerald-800',
      label: 'Synced',
      icon: <CheckCircle2 className="w-3.5 h-3.5" />,
    },
    SYNCING: {
      cls: 'bg-blue-50 text-blue-700 border-blue-200 dark:bg-blue-950/60 dark:text-blue-300 dark:border-blue-800',
      label: 'Syncing…',
      icon: <RefreshCw className="w-3.5 h-3.5 animate-spin" />,
    },
    OFFLINE: {
      cls: 'bg-amber-50 text-amber-800 border-amber-200 dark:bg-amber-950/60 dark:text-amber-300 dark:border-amber-800',
      label: 'Offline Cached',
      icon: <CloudOff className="w-3.5 h-3.5" />,
    },
    SYNC_FAILED: {
      cls: 'bg-rose-50 text-rose-700 border-rose-200 dark:bg-rose-950/60 dark:text-rose-300 dark:border-rose-800',
      label: 'Sync Issue',
      icon: <CloudOff className="w-3.5 h-3.5" />,
    },
  } as const;
  const cur = map[syncStatus];
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium border ${cur.cls}`}>
      {cur.icon}
      {cur.label}
    </span>
  );
};

export const ActiveFocusTimerBanner: React.FC = () => {
  const {
    activeTimer,
    activeTimerElapsedSeconds,
    pauseCategoryTimer,
    resumeCategoryTimer,
    finishCategoryTimer,
    cancelCategoryTimer,
  } = useGoalFlow();
  const navigate = useNavigate();

  if (!activeTimer || (activeTimer.state !== 'RUNNING' && activeTimer.state !== 'PAUSED')) {
    return null;
  }

  const isRunning = activeTimer.state === 'RUNNING';
  const target = activeTimer.targetSeconds > 0 ? formatDurationClock(activeTimer.targetSeconds) : null;

  return (
    <div className="mb-4 rounded-2xl bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-3.5 shadow-sm flex flex-wrap items-center justify-between gap-3">
      <button
        type="button"
        onClick={() => navigate('/studio')}
        className="text-left flex items-center gap-3 min-w-0 flex-1"
      >
        <div className="h-10 w-10 rounded-xl bg-white/15 flex items-center justify-center shrink-0">
          <span className={`h-3 w-3 rounded-full ${isRunning ? 'bg-emerald-300 animate-pulse' : 'bg-amber-300'}`} />
        </div>
        <div className="min-w-0">
          <p className="text-xs uppercase tracking-wider text-blue-100 font-semibold">
            {isRunning ? 'Live Focus Session' : 'Timer Paused'} • {activeTimer.categoryNameSnapshot}
          </p>
          <p className="text-lg font-bold tabular-nums leading-tight">
            {formatDurationClock(activeTimerElapsedSeconds)}
            {target && <span className="text-xs font-normal text-blue-100 ml-2">/ {target}</span>}
            {activeTimer.subActivityNameSnapshot && (
              <span className="text-xs font-normal text-blue-100 ml-2">• {activeTimer.subActivityNameSnapshot}</span>
            )}
          </p>
        </div>
      </button>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => (isRunning ? pauseCategoryTimer() : resumeCategoryTimer())}
          className="inline-flex items-center gap-1.5 rounded-xl bg-white/20 hover:bg-white/30 px-3 py-2 text-xs font-semibold transition"
          aria-label={isRunning ? 'Pause active timer' : 'Resume active timer'}
        >
          {isRunning ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
          {isRunning ? 'Pause' : 'Resume'}
        </button>
        <button
          type="button"
          onClick={() => finishCategoryTimer()}
          className="inline-flex items-center gap-1.5 rounded-xl bg-white text-blue-700 hover:bg-blue-50 px-3 py-2 text-xs font-semibold transition"
        >
          <Square className="w-3.5 h-3.5" />
          Finish
        </button>
        <button
          type="button"
          onClick={() => cancelCategoryTimer()}
          className="rounded-xl p-2 bg-white/10 hover:bg-white/20 transition"
          title="Discard timer"
          aria-label="Discard active timer"
        >
          <X className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};

export const ToastBanner: React.FC = () => {
  const { toast, clearToast } = useGoalFlow();
  if (!toast) return null;
  return (
    <div className="fixed bottom-20 md:bottom-6 right-4 z-50 max-w-sm rounded-xl bg-slate-900 text-white dark:bg-slate-100 dark:text-slate-900 px-4 py-3 shadow-lg flex items-center justify-between gap-3">
      <span className="text-sm font-medium">{toast}</span>
      <button type="button" onClick={clearToast} className="opacity-70 hover:opacity-100" aria-label="Dismiss notification">
        <X className="w-4 h-4" />
      </button>
    </div>
  );
};
