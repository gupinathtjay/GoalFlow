import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Archive,
  ArrowDown,
  ArrowUp,
  ChevronRight,
  Clock,
  Edit2,
  History,
  Pause,
  Play,
  Plus,
  Square,
  Trash2,
  X,
} from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { ActivityCategory } from '../types/models';
import {
  activityProgressPercent,
  formatCompactDuration,
  formatDurationClock,
  resolveEffectiveDailyTargetSeconds,
} from '../lib/deterministic';
import { GoalFlowIcon, ICON_CHOICES } from '../components/IconResolver';

const COLORS = ['#2563EB', '#7C3AED', '#059669', '#D97706', '#DC2626', '#0891B2'];

export const ActivityStudioPage: React.FC = () => {
  const {
    userId,
    repo,
    todayDate,
    activityCategories,
    activityTargets,
    activeTimer,
    activeTimerElapsedSeconds,
    recentSessions,
    startCategoryTimer,
    pauseCategoryTimer,
    resumeCategoryTimer,
    finishCategoryTimer,
    cancelCategoryTimer,
    updateActiveTimerNotes,
    logManualSession,
  } = useGoalFlow();
  const navigate = useNavigate();

  const [showArchived, setShowArchived] = useState(false);
  const [editingCat, setEditingCat] = useState<ActivityCategory | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [manualCat, setManualCat] = useState<ActivityCategory | null>(null);
  const [manualMinutes, setManualMinutes] = useState(30);
  const [manualNotes, setManualNotes] = useState('');
  const [timerNotes, setTimerNotes] = useState(activeTimer?.notes ?? '');

  // Create/Edit form state
  const [name, setName] = useState('');
  const [desc, setDesc] = useState('');
  const [targetMins, setTargetMins] = useState(30);
  const [iconName, setIconName] = useState('timer');
  const [colorHex, setColorHex] = useState('#2563EB');

  const isTimerActive = Boolean(activeTimer && (activeTimer.state === 'RUNNING' || activeTimer.state === 'PAUSED'));

  const visibleCategories = useMemo(
    () =>
      activityCategories
        .filter((c) => (showArchived ? c.status === 'ARCHIVED' : c.status !== 'ARCHIVED'))
        .sort((a, b) => a.sortOrder - b.sortOrder),
    [activityCategories, showArchived]
  );

  const todaySecondsByCat = useMemo(() => {
    const map = new Map<string, number>();
    for (const s of recentSessions) {
      if (s.date === todayDate && s.status !== 'CANCELLED') {
        map.set(s.categoryId, (map.get(s.categoryId) ?? 0) + s.actualSeconds);
      }
    }
    return map;
  }, [recentSessions, todayDate]);

  const openEditor = (cat: ActivityCategory | null) => {
    if (cat) {
      setEditingCat(cat);
      setName(cat.name);
      setDesc(cat.description);
      setTargetMins(Math.round(cat.dailyTargetSeconds / 60));
      setIconName(cat.iconName);
      setColorHex(cat.colorHex);
    } else {
      setEditingCat(null);
      setName('');
      setDesc('');
      setTargetMins(30);
      setIconName('timer');
      setColorHex('#2563EB');
    }
    setShowCreate(true);
  };

  const handleSaveCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await repo.saveActivityCategory(userId, {
      id: editingCat?.id ?? `cat_${Date.now()}`,
      userId,
      name: name.trim(),
      description: desc.trim(),
      iconName,
      colorHex,
      dailyTargetSeconds: Math.max(0, targetMins * 60),
      weeklyTargetSeconds: editingCat?.weeklyTargetSeconds ?? null,
      monthlyTargetSeconds: editingCat?.monthlyTargetSeconds ?? null,
      startDate: editingCat?.startDate ?? todayDate,
      sortOrder: editingCat?.sortOrder ?? activityCategories.length,
      status: editingCat?.status ?? 'ACTIVE',
      linkedGoalId: editingCat?.linkedGoalId ?? null,
      starterKey: editingCat?.starterKey ?? null,
    });
    setShowCreate(false);
  };

  const moveCategory = async (index: number, delta: number) => {
    const next = [...visibleCategories];
    const targetIdx = index + delta;
    if (targetIdx < 0 || targetIdx >= next.length) return;
    const [moved] = next.splice(index, 1);
    next.splice(targetIdx, 0, moved);
    await repo.reorderActivityCategories(userId, next);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Activity Studio</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Track live focus sessions, nested sub-activities, and manual logs across any custom category.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => navigate('/history')}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-2 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <History className="w-4 h-4" /> History
          </button>
          <button
            type="button"
            onClick={() => openEditor(null)}
            className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white px-3.5 py-2 text-xs font-semibold"
          >
            <Plus className="w-4 h-4" /> New Category
          </button>
        </div>
      </div>

      {/* Live Active Timer Panel */}
      {isTimerActive && activeTimer && (
        <section className="rounded-3xl bg-gradient-to-br from-blue-600 to-indigo-700 text-white p-6 shadow-md space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <p className="text-xs uppercase tracking-wider text-blue-100 font-semibold">
                {activeTimer.state === 'RUNNING' ? 'Running Live Timer' : 'Timer Paused'} • {activeTimer.categoryNameSnapshot}
                {activeTimer.subActivityNameSnapshot ? ` • ${activeTimer.subActivityNameSnapshot}` : ''}
              </p>
              <p className="text-4xl font-bold tabular-nums mt-1">{formatDurationClock(activeTimerElapsedSeconds)}</p>
              {activeTimer.targetSeconds > 0 && (
                <p className="text-xs text-blue-100 mt-1">
                  Daily Session Target: {formatDurationClock(activeTimer.targetSeconds)} (
                  {Math.round(activityProgressPercent(activeTimerElapsedSeconds, activeTimer.targetSeconds))}%)
                </p>
              )}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => (activeTimer.state === 'RUNNING' ? pauseCategoryTimer() : resumeCategoryTimer())}
                className="inline-flex items-center gap-2 rounded-2xl bg-white/20 hover:bg-white/30 px-4 py-2.5 text-sm font-semibold"
              >
                {activeTimer.state === 'RUNNING' ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                {activeTimer.state === 'RUNNING' ? 'Pause' : 'Resume'}
              </button>
              <button
                type="button"
                onClick={() => finishCategoryTimer(timerNotes || activeTimer.notes)}
                className="inline-flex items-center gap-2 rounded-2xl bg-white text-blue-700 hover:bg-blue-50 px-4 py-2.5 text-sm font-semibold"
              >
                <Square className="w-4 h-4" />
                Finish &amp; Save
              </button>
              <button
                type="button"
                onClick={() => cancelCategoryTimer()}
                className="inline-flex items-center gap-1 rounded-2xl bg-white/10 hover:bg-white/20 px-3 py-2.5 text-sm"
              >
                <X className="w-4 h-4" /> Discard
              </button>
            </div>
          </div>

          <div className="flex gap-2">
            <input
              type="text"
              value={timerNotes}
              onChange={(e) => setTimerNotes(e.target.value)}
              onBlur={() => updateActiveTimerNotes(timerNotes)}
              placeholder="Session notes (synced on blur or finish)..."
              className="flex-1 rounded-xl bg-white/15 placeholder:text-blue-100/70 text-white px-3.5 py-2 text-sm border border-white/20"
            />
          </div>
        </section>
      )}

      {/* Filter */}
      <div className="flex items-center justify-between">
        <p className="text-sm font-semibold text-slate-600 dark:text-slate-300">
          {showArchived ? 'Archived Categories' : `Active Categories (${visibleCategories.length})`}
        </p>
        <button
          type="button"
          onClick={() => setShowArchived((s) => !s)}
          className="text-xs font-semibold text-blue-600 dark:text-blue-400"
        >
          {showArchived ? 'Show Active' : 'Show Archived'}
        </button>
      </div>

      {/* Category Cards */}
      {visibleCategories.length === 0 ? (
        <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-8 text-center text-sm text-slate-500">
          {showArchived ? 'No archived categories.' : 'No activity categories yet. Click "New Category" to create one.'}
        </div>
      ) : (
        <div className="grid md:grid-cols-2 gap-4">
          {visibleCategories.map((cat, idx) => {
            const todaySec = todaySecondsByCat.get(cat.id) ?? 0;
            const targetSec = resolveEffectiveDailyTargetSeconds(cat, activityTargets, todayDate);
            const pct = activityProgressPercent(todaySec, targetSec);

            return (
              <div
                key={cat.id}
                className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-3 shadow-sm"
              >
                <div className="flex items-start justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => navigate(`/studio/${encodeURIComponent(cat.id)}`)}
                    className="flex items-center gap-3 text-left min-w-0 flex-1 group"
                  >
                    <div
                      className="h-11 w-11 rounded-2xl text-white flex items-center justify-center shrink-0"
                      style={{ backgroundColor: cat.colorHex || '#2563EB' }}
                    >
                      <GoalFlowIcon name={cat.iconName} className="w-5 h-5" />
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <h3 className="font-bold text-base truncate group-hover:text-blue-600">{cat.name}</h3>
                        <ChevronRight className="w-4 h-4 text-slate-400 shrink-0" />
                      </div>
                      <p className="text-xs text-slate-500 dark:text-slate-400 truncate">
                        {formatCompactDuration(todaySec)} / {formatCompactDuration(targetSec)} today
                        {cat.linkedGoalId ? ' • Linked Goal' : ''}
                      </p>
                    </div>
                  </button>

                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() => moveCategory(idx, -1)}
                      disabled={idx === 0}
                      className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-30"
                      aria-label={`Move ${cat.name} up`}
                    >
                      <ArrowUp className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => moveCategory(idx, 1)}
                      disabled={idx === visibleCategories.length - 1}
                      className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-30"
                      aria-label={`Move ${cat.name} down`}
                    >
                      <ArrowDown className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => openEditor(cat)}
                      className="p-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800"
                      aria-label={`Edit ${cat.name}`}
                    >
                      <Edit2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>

                <div className="h-2 rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
                  <div
                    className="h-full rounded-full transition-all duration-300"
                    style={{ width: `${Math.round(pct)}%`, backgroundColor: cat.colorHex || '#2563EB' }}
                  />
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      disabled={isTimerActive}
                      onClick={() => startCategoryTimer(cat, null, '')}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-40 text-white px-3 py-1.5 text-xs font-semibold"
                    >
                      <Play className="w-3.5 h-3.5" /> Start Timer
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setManualCat(cat);
                        setManualMinutes(30);
                        setManualNotes('');
                      }}
                      className="inline-flex items-center gap-1 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
                    >
                      <Clock className="w-3.5 h-3.5" /> + Log
                    </button>
                  </div>

                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() =>
                        repo.setActivityCategoryStatus(userId, cat.id, cat.status === 'ARCHIVED' ? 'ACTIVE' : 'ARCHIVED')
                      }
                      className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 dark:hover:text-slate-200"
                      title={cat.status === 'ARCHIVED' ? 'Restore' : 'Archive'}
                    >
                      <Archive className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => repo.deleteActivityCategory(userId, cat.id, true)}
                      className="p-1.5 rounded-lg text-slate-400 hover:text-rose-600"
                      title="Delete category (keep past sessions)"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Create / Edit Category Modal */}
      {showCreate && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <form
            onSubmit={handleSaveCategory}
            className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl"
          >
            <h2 className="font-bold text-lg">{editingCat ? 'Edit Category' : 'New Activity Category'}</h2>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Category name (e.g., Study, Guitar, Deep Work)"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
            />
            <input
              type="text"
              value={desc}
              onChange={(e) => setDesc(e.target.value)}
              placeholder="Description (optional)"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
            />
            <div>
              <label className="text-xs font-semibold text-slate-500">Daily Target (minutes)</label>
              <input
                type="number"
                min={0}
                max={1440}
                value={targetMins}
                onChange={(e) => setTargetMins(Math.max(0, Number.parseInt(e.target.value || '0', 10)))}
                className="w-full mt-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-500">Icon</label>
              <div className="grid grid-cols-6 gap-1.5 mt-1">
                {ICON_CHOICES.slice(0, 12).map((ic) => (
                  <button
                    key={ic.name}
                    type="button"
                    onClick={() => setIconName(ic.name)}
                    className={`p-2 rounded-xl flex items-center justify-center border ${
                      iconName === ic.name ? 'border-blue-600 bg-blue-50 dark:bg-blue-950/60 text-blue-600' : 'border-slate-200 dark:border-slate-700'
                    }`}
                  >
                    <GoalFlowIcon name={ic.name} className="w-4 h-4" />
                  </button>
                ))}
              </div>
            </div>
            <div className="flex items-center gap-2">
              {COLORS.map((c) => (
                <button
                  key={c}
                  type="button"
                  onClick={() => setColorHex(c)}
                  className={`h-7 w-7 rounded-full border-2 ${colorHex === c ? 'border-slate-900 dark:border-white scale-110' : 'border-transparent'}`}
                  style={{ backgroundColor: c }}
                />
              ))}
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowCreate(false)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-500">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-blue-600 text-white text-xs font-semibold">
                Save Category
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Manual Session Modal */}
      {manualCat && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              await logManualSession(manualCat, null, todayDate, manualMinutes * 60, manualNotes);
              setManualCat(null);
            }}
            className="w-full max-w-sm rounded-3xl bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl"
          >
            <h2 className="font-bold text-lg">Log Session • {manualCat.name}</h2>
            <div>
              <label className="text-xs font-semibold text-slate-500">Duration (minutes)</label>
              <input
                type="number"
                min={1}
                max={1440}
                value={manualMinutes}
                onChange={(e) => setManualMinutes(Math.max(1, Number.parseInt(e.target.value || '1', 10)))}
                className="w-full mt-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
              />
            </div>
            <input
              type="text"
              value={manualNotes}
              onChange={(e) => setManualNotes(e.target.value)}
              placeholder="Session notes (optional)"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setManualCat(null)} className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-500">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-blue-600 text-white text-xs font-semibold">
                Save Log
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
