import React, { useState } from 'react';
import { Layers, Sparkles, CheckCircle2 } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';

export const OnboardingPage: React.FC = () => {
  const { completeOnboarding, profile } = useGoalFlow();
  const [busy, setBusy] = useState(false);

  const choose = async (starter: boolean) => {
    setBusy(true);
    try {
      await completeOnboarding(starter);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-slate-50 dark:bg-slate-950 p-4">
      <div className="w-full max-w-xl rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-lg p-7 space-y-6">
        <div className="space-y-1">
          <p className="text-xs font-semibold uppercase tracking-wider text-blue-600 dark:text-blue-400">Welcome to GoalFlow V4</p>
          <h1 className="text-2xl font-bold">Hi {profile?.displayName || 'there'}, set up your workspace</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Start with our proven 13 starter habits and Activity Studio categories, or begin with a clean slate.
          </p>
        </div>

        <div className="grid sm:grid-cols-2 gap-4">
          <button
            type="button"
            disabled={busy}
            onClick={() => choose(true)}
            className="text-left rounded-2xl border-2 border-blue-600 bg-blue-50/60 dark:bg-blue-950/30 p-5 space-y-3 hover:bg-blue-50 dark:hover:bg-blue-950/50 transition"
          >
            <div className="h-10 w-10 rounded-xl bg-blue-600 text-white flex items-center justify-center">
              <Sparkles className="w-5 h-5" />
            </div>
            <div>
              <p className="font-bold text-base">13 Starter Goals + Studio</p>
              <p className="text-xs text-slate-600 dark:text-slate-300 mt-1">
                Includes Exercise, Reading, Coding, Guitar Practice (30m) plus Study, Guitar, Reading &amp; Writing Studio categories.
              </p>
            </div>
            <span className="inline-flex items-center gap-1 text-xs font-semibold text-blue-700 dark:text-blue-300">
              <CheckCircle2 className="w-3.5 h-3.5" /> Recommended
            </span>
          </button>

          <button
            type="button"
            disabled={busy}
            onClick={() => choose(false)}
            className="text-left rounded-2xl border border-slate-200 dark:border-slate-700 p-5 space-y-3 hover:bg-slate-50 dark:hover:bg-slate-800 transition"
          >
            <div className="h-10 w-10 rounded-xl bg-slate-200 dark:bg-slate-800 text-slate-700 dark:text-slate-200 flex items-center justify-center">
              <Layers className="w-5 h-5" />
            </div>
            <div>
              <p className="font-bold text-base">Blank Workspace</p>
              <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                Start completely empty and create your own custom goals, habits, and focus categories from scratch.
              </p>
            </div>
          </button>
        </div>
      </div>
    </div>
  );
};
