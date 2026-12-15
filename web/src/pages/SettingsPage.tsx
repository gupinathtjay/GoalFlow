import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { LogOut, RefreshCw, SlidersHorizontal } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { ThemeMode } from '../types/models';

const DAYS = [
  { id: 1, label: 'Mon' },
  { id: 2, label: 'Tue' },
  { id: 3, label: 'Wed' },
  { id: 4, label: 'Thu' },
  { id: 5, label: 'Fri' },
  { id: 6, label: 'Sat' },
  { id: 7, label: 'Sun' },
];

export const SettingsPage: React.FC = () => {
  const {
    userId,
    repo,
    profile,
    settings,
    todayDate,
    isDemo,
    signOut,
    resetDemoData,
    showToast,
  } = useGoalFlow();
  const navigate = useNavigate();

  const [displayName, setDisplayName] = useState(profile?.displayName ?? '');
  const [timezoneId, setTimezoneId] = useState(settings.timezoneId);

  const toggleRestDay = async (day: number) => {
    const next = settings.restDays.includes(day)
      ? settings.restDays.filter((d) => d !== day)
      : [...settings.restDays, day];
    await repo.updateSettings(userId, { ...settings, restDays: next });
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <h1 className="text-2xl font-bold">Settings</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Profile, theme, Low Data Mode, navigation customization, and deterministic summary repair
        </p>
      </div>

      {/* Profile */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-3">
        <h2 className="font-bold text-base">Profile</h2>
        <div className="flex flex-wrap gap-2">
          <input
            type="text"
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            placeholder="Display Name"
            className="flex-1 min-w-[200px] rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
          />
          <button
            type="button"
            onClick={async () => {
              await repo.updateProfile(userId, displayName, profile?.photoLocalUri ?? null);
              showToast('Profile saved');
            }}
            className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
          >
            Save Name
          </button>
        </div>
        <p className="text-xs text-slate-500">Account email: {profile?.email || 'Demo Local'}</p>
      </section>

      {/* Theme & Timezone */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
        <h2 className="font-bold text-base">Appearance &amp; Schedule</h2>
        <div className="flex flex-wrap gap-2">
          {(['SYSTEM', 'LIGHT', 'DARK'] as ThemeMode[]).map((mode) => (
            <button
              key={mode}
              type="button"
              onClick={() => repo.updateSettings(userId, { ...settings, themeMode: mode })}
              className={`px-3.5 py-2 rounded-xl text-xs font-semibold border ${
                settings.themeMode === mode
                  ? 'bg-blue-600 text-white border-blue-600'
                  : 'border-slate-200 dark:border-slate-700'
              }`}
            >
              {mode}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <input
            type="text"
            value={timezoneId}
            onChange={(e) => setTimezoneId(e.target.value)}
            className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-1.5 text-sm w-64"
          />
          <button
            type="button"
            onClick={async () => {
              await repo.updateSettings(userId, { ...settings, timezoneId: timezoneId.trim() || 'UTC' });
              showToast('Timezone saved');
            }}
            className="rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold"
          >
            Apply Timezone
          </button>
        </div>

        <div>
          <p className="text-xs font-semibold text-slate-500 mb-2">Rest Days (Streaks Protected)</p>
          <div className="flex flex-wrap gap-1.5">
            {DAYS.map((d) => {
              const active = settings.restDays.includes(d.id);
              return (
                <button
                  key={d.id}
                  type="button"
                  onClick={() => toggleRestDay(d.id)}
                  className={`px-3 py-1.5 rounded-full text-xs font-semibold border ${
                    active ? 'bg-purple-600 text-white border-purple-600' : 'border-slate-200 dark:border-slate-700'
                  }`}
                >
                  {d.label}
                </button>
              );
            })}
          </div>
        </div>
      </section>

      {/* Low Data Mode & Navigation & Summary Rebuild */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
        <h2 className="font-bold text-base">Performance, Navigation &amp; Integrity</h2>
        <label className="flex items-center justify-between gap-4 cursor-pointer">
          <div>
            <p className="text-sm font-semibold">Low Data Mode</p>
            <p className="text-xs text-slate-500">
              Limits real-time Firestore listeners to the latest 35 days and 20 recent sessions to save bandwidth &amp; RAM.
            </p>
          </div>
          <input
            type="checkbox"
            checked={settings.lowDataMode}
            onChange={(e) => repo.updateSettings(userId, { ...settings, lowDataMode: e.target.checked })}
            className="h-5 w-5 rounded border-slate-300 text-blue-600"
          />
        </label>

        <div className="flex flex-wrap gap-3 pt-1">
          <button
            type="button"
            onClick={() => navigate('/nav-customizer')}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 text-xs font-semibold"
          >
            <SlidersHorizontal className="w-4 h-4" /> Customize Bottom Navigation
          </button>
          <button
            type="button"
            onClick={async () => {
              const count = await repo.rebuildAllSummaries(userId, todayDate);
              showToast(`Rebuilt ${count} daily deterministic summaries`);
            }}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 text-xs font-semibold"
          >
            <RefreshCw className="w-4 h-4" /> Rebuild Deterministic Summaries
          </button>
        </div>
      </section>

      {/* Session / Account Actions */}
      <div className="flex flex-wrap gap-3">
        {isDemo && (
          <button
            type="button"
            onClick={() => resetDemoData()}
            className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2.5 text-xs font-semibold"
          >
            Reset Demo Workspace
          </button>
        )}
        <button
          type="button"
          onClick={() => signOut()}
          className="inline-flex items-center gap-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white px-4 py-2.5 text-xs font-semibold"
        >
          <LogOut className="w-4 h-4" /> {isDemo ? 'Exit Demo Mode' : 'Sign Out'}
        </button>
      </div>
    </div>
  );
};
