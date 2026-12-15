import React from 'react';
import { AlertCircle, CheckCircle2, Play, Sparkles } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';

export const LoginPage: React.FC = () => {
  const { firebaseConfigured, signInGoogle, enterDemoMode } = useGoalFlow();

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-50 via-blue-50/50 to-indigo-50 dark:from-slate-950 dark:via-slate-900 dark:to-slate-950 p-4">
      <div className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 shadow-xl p-7 space-y-6">
        <div className="flex items-center gap-3">
          <div className="h-12 w-12 rounded-2xl bg-blue-600 text-white flex items-center justify-center shadow-sm">
            <Sparkles className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">GoalFlow</h1>
            <p className="text-xs text-slate-500 dark:text-slate-400">Cross-Platform Goal, Habit &amp; Focus Studio</p>
          </div>
        </div>

        <div className="space-y-2.5 text-sm text-slate-600 dark:text-slate-300">
          {[
            'Real-time Android & Web synchronization via Firestore',
            'Deterministic integer-second focus timers & streaks',
            '13 starter goals + customizable Activity Studio categories',
          ].map((line) => (
            <div key={line} className="flex items-start gap-2">
              <CheckCircle2 className="w-4 h-4 text-emerald-500 shrink-0 mt-0.5" />
              <span>{line}</span>
            </div>
          ))}
        </div>

        {!firebaseConfigured && (
          <div className="rounded-2xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 p-3.5 text-xs text-amber-800 dark:text-amber-200 flex items-start gap-2.5">
            <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
            <div>
              <p className="font-semibold">Firebase Web config not found</p>
              <p className="mt-0.5 opacity-90">
                Register a Web App in Firebase Console and copy <code>web/.env.example</code> to <code>web/.env</code> to enable Google Sign-In &amp; live sync. You can use Interactive Demo Mode immediately.
              </p>
            </div>
          </div>
        )}

        <div className="space-y-3 pt-1">
          <button
            type="button"
            disabled={!firebaseConfigured}
            onClick={() => signInGoogle()}
            className="w-full flex items-center justify-center gap-2.5 rounded-2xl bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed text-white font-semibold py-3.5 px-4 transition shadow-sm"
          >
            <svg className="w-5 h-5 bg-white rounded-full p-0.5" viewBox="0 0 24 24" aria-hidden="true">
              <path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z" />
              <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24Z" />
              <path fill="#FBBC05" d="M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14Z" />
              <path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96Z" />
            </svg>
            Continue with Google
          </button>

          <button
            type="button"
            onClick={() => enterDemoMode()}
            className="w-full flex items-center justify-center gap-2 rounded-2xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 hover:bg-slate-100 dark:hover:bg-slate-700 text-slate-800 dark:text-slate-100 font-semibold py-3.5 px-4 transition"
          >
            <Play className="w-4 h-4 text-blue-600 dark:text-blue-400" />
            Try Interactive Demo Mode
          </button>
        </div>

        <p className="text-[11px] text-center text-slate-400">
          Same Google account = synchronized Android &amp; Web workspace.
        </p>
      </div>
    </div>
  );
};
