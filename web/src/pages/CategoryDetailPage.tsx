import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowDown, ArrowLeft, ArrowUp, Clock, Edit2, History, Play, Plus, Trash2 } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { SubActivity } from '../types/models';
import {
  activityProgressPercent,
  formatCompactDuration,
  resolveEffectiveDailyTargetSeconds,
} from '../lib/deterministic';
import { GoalFlowIcon } from '../components/IconResolver';

export const CategoryDetailPage: React.FC = () => {
  const { categoryId } = useParams<{ categoryId: string }>();
  const decodedId = decodeURIComponent(categoryId || '');
  const {
    userId,
    repo,
    todayDate,
    activityCategories,
    activityTargets,
    recentSessions,
    activeTimer,
    startCategoryTimer,
    logManualSession,
    updateCategoryDailyTarget,
  } = useGoalFlow();
  const navigate = useNavigate();

  const [subs, setSubs] = useState<SubActivity[]>([]);
  const [newSubName, setNewSubName] = useState('');
  const [newSubMinutes, setNewSubMinutes] = useState(15);
  const [editingTargetMin, setEditingTargetMin] = useState<string>('');
  const [editingSub, setEditingSub] = useState<SubActivity | null>(null);
  const [manualModalOpen, setManualModalOpen] = useState(false);
  const [manualSub, setManualSub] = useState<SubActivity | null>(null);
  const [manualMins, setManualMins] = useState(15);
  const [manualNotes, setManualNotes] = useState('');

  const category = activityCategories.find((c) => c.id === decodedId);

  useEffect(() => {
    if (!decodedId) return;
    return repo.subscribeSubActivities(userId, decodedId, setSubs);
  }, [repo, userId, decodedId]);

  const effectiveTarget = category
    ? resolveEffectiveDailyTargetSeconds(category, activityTargets, todayDate)
    : 0;

  useEffect(() => {
    if (category) setEditingTargetMin(String(Math.round(effectiveTarget / 60)));
  }, [category, effectiveTarget]);

  const isTimerActive = Boolean(activeTimer && (activeTimer.state === 'RUNNING' || activeTimer.state === 'PAUSED'));

  const categorySessions = useMemo(
    () => recentSessions.filter((s) => s.categoryId === decodedId),
    [recentSessions, decodedId]
  );

  const todaySec = useMemo(
    () => categorySessions.filter((s) => s.date === todayDate && s.status !== 'CANCELLED').reduce((a, b) => a + b.actualSeconds, 0),
    [categorySessions, todayDate]
  );

  if (!category) {
    return (
      <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-6 space-y-3">
        <p className="text-sm text-slate-500">Category not found.</p>
        <button type="button" onClick={() => navigate('/studio')} className="text-xs font-semibold text-blue-600">
          Back to Activity Studio
        </button>
      </div>
    );
  }

  const handleAddOrUpdateSub = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newSubName.trim()) return;
    await repo.saveSubActivity(userId, {
      id: editingSub?.id ?? `sub_${Date.now()}`,
      userId,
      categoryId: category.id,
      name: newSubName.trim(),
      description: editingSub?.description ?? '',
      iconName: editingSub?.iconName ?? category.iconName,
      colorHex: editingSub?.colorHex ?? category.colorHex,
      targetSeconds: Math.max(0, newSubMinutes * 60),
      sortOrder: editingSub?.sortOrder ?? subs.length,
      status: editingSub?.status ?? 'ACTIVE',
    });
    setNewSubName('');
    setNewSubMinutes(15);
    setEditingSub(null);
  };

  const moveSub = async (idx: number, delta: number) => {
    const next = [...subs];
    const target = idx + delta;
    if (target < 0 || target >= next.length) return;
    const [moved] = next.splice(idx, 1);
    next.splice(target, 0, moved);
    await repo.reorderSubActivities(userId, category.id, next);
  };

  const pct = activityProgressPercent(todaySec, effectiveTarget);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <button
          type="button"
          onClick={() => navigate('/studio')}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-600 dark:text-slate-300 hover:text-blue-600"
        >
          <ArrowLeft className="w-4 h-4" /> Activity Studio
        </button>
        <button
          type="button"
          onClick={() => navigate(`/history?categoryId=${encodeURIComponent(category.id)}`)}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold"
        >
          <History className="w-3.5 h-3.5" /> Filtered History
        </button>
      </div>

      {/* Category Header */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3.5">
            <div
              className="h-12 w-12 rounded-2xl text-white flex items-center justify-center"
              style={{ backgroundColor: category.colorHex }}
            >
              <GoalFlowIcon name={category.iconName} className="w-6 h-6" />
            </div>
            <div>
              <h1 className="text-xl font-bold">{category.name}</h1>
              <p className="text-xs text-slate-500">
                Today: {formatCompactDuration(todaySec)} / {formatCompactDuration(effectiveTarget)} ({Math.round(pct)}%)
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={isTimerActive}
              onClick={() => startCategoryTimer(category, null, '')}
              className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-40 text-white px-3.5 py-2 text-xs font-semibold"
            >
              <Play className="w-3.5 h-3.5" /> Start Category Timer
            </button>
            <button
              type="button"
              onClick={() => {
                setManualSub(null);
                setManualMins(30);
                setManualNotes('');
                setManualModalOpen(true);
              }}
              className="inline-flex items-center gap-1 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-2 text-xs font-semibold"
            >
              <Clock className="w-3.5 h-3.5" /> + Log
            </button>
          </div>
        </div>

        {/* Effective Target Editor */}
        <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-slate-100 dark:border-slate-800">
          <label className="text-xs font-semibold text-slate-500">Daily Target (min, effective {todayDate}):</label>
          <input
            type="number"
            min={0}
            max={1440}
            value={editingTargetMin}
            onChange={(e) => setEditingTargetMin(e.target.value)}
            className="w-24 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-1.5 text-sm"
          />
          <button
            type="button"
            onClick={() => {
              const mins = Math.max(0, Number.parseInt(editingTargetMin || '0', 10) || 0);
              updateCategoryDailyTarget(category, mins * 60);
            }}
            className="rounded-xl bg-slate-900 dark:bg-blue-600 text-white px-3 py-1.5 text-xs font-semibold"
          >
            Update Target
          </button>
        </div>
      </section>

      {/* Sub-Activities */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4">
        <h2 className="font-bold text-base">Sub-Activities ({subs.length})</h2>
        <form onSubmit={handleAddOrUpdateSub} className="flex flex-wrap gap-2">
          <input
            type="text"
            required
            value={newSubName}
            onChange={(e) => setNewSubName(e.target.value)}
            placeholder={editingSub ? 'Update sub-activity name...' : 'New sub-activity (e.g., Chord Transitions)...'}
            className="flex-1 min-w-[200px] rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
          />
          <input
            type="number"
            min={0}
            max={1440}
            value={newSubMinutes}
            onChange={(e) => setNewSubMinutes(Math.max(0, Number.parseInt(e.target.value || '0', 10)))}
            className="w-24 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
            title="Target minutes"
          />
          <button type="submit" className="inline-flex items-center gap-1 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
            <Plus className="w-3.5 h-3.5" /> {editingSub ? 'Update' : 'Add'}
          </button>
          {editingSub && (
            <button
              type="button"
              onClick={() => {
                setEditingSub(null);
                setNewSubName('');
              }}
              className="px-3 py-2 text-xs text-slate-500"
            >
              Cancel
            </button>
          )}
        </form>

        {subs.length === 0 ? (
          <p className="text-sm text-slate-500">No sub-activities yet.</p>
        ) : (
          <div className="space-y-2">
            {subs.map((s, idx) => (
              <div
                key={s.id}
                className="rounded-2xl border border-slate-100 dark:border-slate-800 p-3.5 flex flex-wrap items-center justify-between gap-3 bg-slate-50/60 dark:bg-slate-800/40"
              >
                <div>
                  <p className="font-semibold text-sm">{s.name}</p>
                  <p className="text-xs text-slate-500">Target: {formatCompactDuration(s.targetSeconds)}</p>
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    disabled={isTimerActive}
                    onClick={() => startCategoryTimer(category, s, '')}
                    className="inline-flex items-center gap-1 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-40 text-white px-3 py-1.5 text-xs font-semibold"
                  >
                    <Play className="w-3 h-3" /> Start
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setManualSub(s);
                      setManualMins(Math.max(1, Math.round(s.targetSeconds / 60) || 15));
                      setManualNotes('');
                      setManualModalOpen(true);
                    }}
                    className="rounded-xl border border-slate-200 dark:border-slate-700 px-2.5 py-1.5 text-xs font-semibold"
                  >
                    + Log
                  </button>
                  <button type="button" onClick={() => moveSub(idx, -1)} disabled={idx === 0} className="p-1.5 rounded-lg disabled:opacity-30">
                    <ArrowUp className="w-3.5 h-3.5" />
                  </button>
                  <button type="button" onClick={() => moveSub(idx, 1)} disabled={idx === subs.length - 1} className="p-1.5 rounded-lg disabled:opacity-30">
                    <ArrowDown className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setEditingSub(s);
                      setNewSubName(s.name);
                      setNewSubMinutes(Math.round(s.targetSeconds / 60));
                    }}
                    className="p-1.5 rounded-lg"
                  >
                    <Edit2 className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() => repo.deleteSubActivity(userId, category.id, s.id)}
                    className="p-1.5 rounded-lg text-rose-500"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Manual Modal */}
      <ManualModalWrapper
        open={manualModalOpen}
        title={`${category.name}${manualSub ? ` • ${manualSub.name}` : ''}`}
        mins={manualMins}
        notes={manualNotes}
        onChangeMins={setManualMins}
        onChangeNotes={setManualNotes}
        onClose={() => {
          setManualModalOpen(false);
          setManualSub(null);
        }}
        onSave={async () => {
          await logManualSession(category, manualSub, todayDate, manualMins * 60, manualNotes);
          setManualModalOpen(false);
          setManualSub(null);
        }}
      />
    </div>
  );
};

const ManualModalWrapper: React.FC<{
  open: boolean;
  title: string;
  mins: number;
  notes: string;
  onChangeMins: (n: number) => void;
  onChangeNotes: (s: string) => void;
  onClose: () => void;
  onSave: () => Promise<void>;
}> = ({ open, title, mins, notes, onChangeMins, onChangeNotes, onClose, onSave }) => {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
      <form
        onSubmit={async (e) => {
          e.preventDefault();
          await onSave();
        }}
        className="w-full max-w-sm rounded-3xl bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl"
      >
        <h3 className="font-bold text-base">Manual Log • {title}</h3>
        <input
          type="number"
          min={1}
          max={1440}
          value={mins}
          onChange={(e) => onChangeMins(Math.max(1, Number.parseInt(e.target.value || '1', 10)))}
          className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          value={notes}
          onChange={(e) => onChangeNotes(e.target.value)}
          placeholder="Notes"
          className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
        />
        <div className="flex justify-end gap-2">
          <button type="button" onClick={onClose} className="px-4 py-2 text-xs font-semibold text-slate-500">
            Cancel
          </button>
          <button type="submit" className="px-4 py-2 rounded-xl bg-blue-600 text-white text-xs font-semibold">
            Save
          </button>
        </div>
      </form>
    </div>
  );
};
