import React, { useMemo, useState } from 'react';
import { Archive, ArrowDown, ArrowUp, Edit2, Plus, Trash2 } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { Goal, GoalKind, GoalPriority, TrackingType } from '../types/models';
import { GoalFlowIcon } from '../components/IconResolver';

export const GoalsHabitsPage: React.FC = () => {
  const { userId, repo, goals, todayDate, showToast } = useGoalFlow();
  const [kindFilter, setKindFilter] = useState<'ALL' | GoalKind>('ALL');
  const [showArchived, setShowArchived] = useState(false);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState<Goal | null>(null);

  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('Personal');
  const [kind, setKind] = useState<GoalKind>('HABIT');
  const [trackingType, setTrackingType] = useState<TrackingType>('BOOLEAN');
  const [dailyTarget, setDailyTarget] = useState(1);
  const [unit, setUnit] = useState('done');
  const [priority, setPriority] = useState<GoalPriority>('MEDIUM');

  const filtered = useMemo(
    () =>
      goals
        .filter((g) => (showArchived ? g.status === 'ARCHIVED' : g.status !== 'ARCHIVED'))
        .filter((g) => kindFilter === 'ALL' || g.kind === kindFilter)
        .sort((a, b) => a.sortOrder - b.sortOrder),
    [goals, showArchived, kindFilter]
  );

  const openEditor = (g: Goal | null) => {
    if (g) {
      setEditing(g);
      setTitle(g.title);
      setCategory(g.category);
      setKind(g.kind);
      setTrackingType(g.trackingType);
      setDailyTarget(g.dailyTarget);
      setUnit(g.unit);
      setPriority(g.priority);
    } else {
      setEditing(null);
      setTitle('');
      setCategory('Personal');
      setKind('HABIT');
      setTrackingType('DURATION');
      setDailyTarget(30);
      setUnit('minutes');
      setPriority('MEDIUM');
    }
    setShowModal(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await repo.saveGoal(userId, {
      id: editing?.id ?? `goal_${Date.now()}`,
      userId,
      title: title.trim(),
      description: editing?.description ?? '',
      category: category.trim() || 'Personal',
      iconName: editing?.iconName ?? 'flag',
      colorHex: editing?.colorHex ?? '#2563EB',
      kind,
      trackingType,
      dailyTarget: Math.max(1, dailyTarget),
      unit: unit.trim() || 'units',
      priority,
      status: editing?.status ?? 'ACTIVE',
      scheduledDays: editing?.scheduledDays ?? [1, 2, 3, 4, 5, 6, 7],
      sortOrder: editing?.sortOrder ?? goals.length,
      startDate: editing?.startDate ?? todayDate,
      checklistItems: editing?.checklistItems ?? [],
      starterKey: editing?.starterKey ?? null,
    });
    setShowModal(false);
    showToast(editing ? 'Goal updated' : 'Goal created');
  };

  const move = async (idx: number, delta: number) => {
    const next = [...filtered];
    const target = idx + delta;
    if (target < 0 || target >= next.length) return;
    const [m] = next.splice(idx, 1);
    next.splice(target, 0, m);
    await repo.reorderGoals(userId, next);
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Goals &amp; Habits</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            13 starter habits preserved + unlimited custom goals and tracking types.
          </p>
        </div>
        <button
          type="button"
          onClick={() => openEditor(null)}
          className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
        >
          <Plus className="w-4 h-4" /> New Goal / Habit
        </button>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex gap-1.5">
          {(['ALL', 'HABIT', 'GOAL'] as const).map((k) => (
            <button
              key={k}
              type="button"
              onClick={() => setKindFilter(k)}
              className={`px-3 py-1.5 rounded-full text-xs font-semibold border ${
                kindFilter === k ? 'bg-blue-600 text-white border-blue-600' : 'border-slate-200 dark:border-slate-700'
              }`}
            >
              {k === 'ALL' ? 'All' : k === 'HABIT' ? 'Habits' : 'Goals'}
            </button>
          ))}
        </div>
        <button type="button" onClick={() => setShowArchived((s) => !s)} className="text-xs font-semibold text-blue-600">
          {showArchived ? 'Show Active' : 'Show Archived'}
        </button>
      </div>

      <div className="space-y-2.5">
        {filtered.map((g, idx) => (
          <div
            key={g.id}
            className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex flex-wrap items-center justify-between gap-3"
          >
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <div
                className="h-10 w-10 rounded-xl text-white flex items-center justify-center shrink-0"
                style={{ backgroundColor: g.colorHex || '#2563EB' }}
              >
                <GoalFlowIcon name={g.iconName} className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className="font-semibold text-sm truncate">{g.title}</p>
                <p className="text-xs text-slate-500">
                  {g.category} • {g.trackingType} • Target: {g.dailyTarget} {g.unit}
                </p>
              </div>
            </div>

            <div className="flex items-center gap-1">
              <button type="button" onClick={() => move(idx, -1)} disabled={idx === 0} className="p-1.5 rounded-lg disabled:opacity-30">
                <ArrowUp className="w-4 h-4" />
              </button>
              <button type="button" onClick={() => move(idx, 1)} disabled={idx === filtered.length - 1} className="p-1.5 rounded-lg disabled:opacity-30">
                <ArrowDown className="w-4 h-4" />
              </button>
              <button type="button" onClick={() => openEditor(g)} className="p-1.5 rounded-lg">
                <Edit2 className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => repo.setGoalStatus(userId, g.id, g.status === 'ARCHIVED' ? 'ACTIVE' : 'ARCHIVED')}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700"
              >
                <Archive className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => repo.deleteGoal(userId, g.id, true)}
                className="p-1.5 rounded-lg text-rose-500"
                title="Delete goal (retain historical logs)"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          </div>
        ))}
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <form onSubmit={handleSave} className="w-full max-w-md rounded-3xl bg-white dark:bg-slate-900 p-6 space-y-3.5 shadow-xl">
            <h2 className="font-bold text-lg">{editing ? 'Edit Goal / Habit' : 'Create Goal / Habit'}</h2>
            <input
              type="text"
              required
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Title"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                placeholder="Category"
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
              />
              <select
                value={kind}
                onChange={(e) => setKind(e.target.value as GoalKind)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm"
              >
                <option value="HABIT">Habit</option>
                <option value="GOAL">Goal</option>
              </select>
            </div>
            <div className="grid grid-cols-3 gap-2">
              <select
                value={trackingType}
                onChange={(e) => setTrackingType(e.target.value as TrackingType)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-2 py-2 text-xs"
              >
                <option value="BOOLEAN">Done/Not Done</option>
                <option value="DURATION">Duration</option>
                <option value="NUMERIC">Numeric</option>
                <option value="QUANTITY">Quantity</option>
              </select>
              <input
                type="number"
                min={1}
                value={dailyTarget}
                onChange={(e) => setDailyTarget(Math.max(1, Number.parseInt(e.target.value || '1', 10)))}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
              />
              <input
                type="text"
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                placeholder="Unit"
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
              />
            </div>
            <select
              value={priority}
              onChange={(e) => setPriority(e.target.value as GoalPriority)}
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm"
            >
              <option value="HIGH">High Priority</option>
              <option value="MEDIUM">Medium Priority</option>
              <option value="LOW">Low Priority</option>
            </select>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowModal(false)} className="px-4 py-2 text-xs text-slate-500">
                Cancel
              </button>
              <button type="submit" className="px-4 py-2 rounded-xl bg-blue-600 text-white text-xs font-semibold">
                Save
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
