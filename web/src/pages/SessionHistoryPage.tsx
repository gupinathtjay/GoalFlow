import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Edit2, Trash2 } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { ActivitySession } from '../types/models';
import { formatCompactDuration } from '../lib/deterministic';

export const SessionHistoryPage: React.FC = () => {
  const { userId, repo, activityCategories, showToast } = useGoalFlow();
  const [searchParams, setSearchParams] = useSearchParams();
  const initialCat = searchParams.get('categoryId') || '';

  const [selectedCategoryId, setSelectedCategoryId] = useState<string>(initialCat);
  const [sessions, setSessions] = useState<ActivitySession[]>([]);
  const [nextCursor, setNextCursor] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState<ActivitySession | null>(null);
  const [editMinutes, setEditMinutes] = useState(30);
  const [editNotes, setEditNotes] = useState('');

  const loadPage = useCallback(
    async (cursor: string | null, reset: boolean) => {
      setLoading(true);
      try {
        const res = await repo.loadActivitySessionsPage(
          userId,
          selectedCategoryId || null,
          20,
          cursor
        );
        setSessions((prev) => (reset ? res.sessions : [...prev, ...res.sessions]));
        setNextCursor(res.nextCursorId);
        setHasMore(res.hasMore);
      } finally {
        setLoading(false);
      }
    },
    [repo, userId, selectedCategoryId]
  );

  useEffect(() => {
    loadPage(null, true);
  }, [loadPage]);

  const handleSaveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    const updated: ActivitySession = {
      ...editing,
      actualSeconds: Math.max(60, editMinutes * 60),
      notes: editNotes.slice(0, 1000),
    };
    await repo.updateActivitySession(userId, updated);
    setSessions((prev) => prev.map((s) => (s.id === updated.id ? updated : s)));
    setEditing(null);
    showToast('Session updated');
  };

  const handleDelete = async (s: ActivitySession) => {
    await repo.deleteActivitySession(userId, s);
    setSessions((prev) => prev.filter((x) => x.id !== s.id));
    showToast('Session deleted');
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">Session History</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Cursor-paginated Activity Studio logs with category filtering and retroactive edits.
        </p>
      </div>

      {/* Category filter chips */}
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => {
            setSelectedCategoryId('');
            setSearchParams({});
          }}
          className={`px-3 py-1.5 rounded-full text-xs font-semibold border ${
            selectedCategoryId === ''
              ? 'bg-blue-600 text-white border-blue-600'
              : 'border-slate-200 dark:border-slate-700'
          }`}
        >
          All Categories
        </button>
        {activityCategories.map((c) => (
          <button
            key={c.id}
            type="button"
            onClick={() => {
              setSelectedCategoryId(c.id);
              setSearchParams({ categoryId: c.id });
            }}
            className={`px-3 py-1.5 rounded-full text-xs font-semibold border ${
              selectedCategoryId === c.id
                ? 'bg-blue-600 text-white border-blue-600'
                : 'border-slate-200 dark:border-slate-700'
            }`}
          >
            {c.name}
          </button>
        ))}
      </div>

      {sessions.length === 0 && !loading ? (
        <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-8 text-center text-sm text-slate-500">
          No sessions recorded for this filter yet.
        </div>
      ) : (
        <div className="space-y-2.5">
          {sessions.map((s) => (
            <div
              key={s.id}
              className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex items-center justify-between gap-3"
            >
              <div className="min-w-0">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-semibold text-sm">{s.categoryNameSnapshot}</span>
                  {s.subActivityNameSnapshot && (
                    <span className="text-xs px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                      {s.subActivityNameSnapshot}
                    </span>
                  )}
                  <span className="text-xs text-slate-400">{s.date}</span>
                  {s.manualEntry && (
                    <span className="text-[10px] uppercase tracking-wider px-1.5 py-0.5 rounded bg-amber-50 dark:bg-amber-950/50 text-amber-700 dark:text-amber-300">
                      Manual
                    </span>
                  )}
                </div>
                <p className="text-xs text-slate-500 mt-1">
                  Duration: <strong>{formatCompactDuration(s.actualSeconds)}</strong>
                  {s.notes ? ` • ${s.notes}` : ''}
                </p>
              </div>
              <div className="flex items-center gap-1 shrink-0">
                <button
                  type="button"
                  onClick={() => {
                    setEditing(s);
                    setEditMinutes(Math.max(1, Math.round(s.actualSeconds / 60)));
                    setEditNotes(s.notes);
                  }}
                  className="p-2 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-800"
                  aria-label="Edit session"
                >
                  <Edit2 className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => handleDelete(s)}
                  className="p-2 rounded-xl text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-950/40"
                  aria-label="Delete session"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {hasMore && (
        <div className="flex justify-center">
          <button
            type="button"
            disabled={loading}
            onClick={() => loadPage(nextCursor, false)}
            className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            {loading ? 'Loading…' : 'Load More Sessions'}
          </button>
        </div>
      )}

      {editing && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <form
            onSubmit={handleSaveEdit}
            className="w-full max-w-sm rounded-3xl bg-white dark:bg-slate-900 p-6 space-y-4 shadow-xl"
          >
            <h2 className="font-bold text-lg">Edit Session • {editing.categoryNameSnapshot}</h2>
            <div>
              <label className="text-xs font-semibold text-slate-500">Duration (minutes)</label>
              <input
                type="number"
                min={1}
                max={1440}
                value={editMinutes}
                onChange={(e) => setEditMinutes(Math.max(1, Number.parseInt(e.target.value || '1', 10)))}
                className="w-full mt-1 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
              />
            </div>
            <input
              type="text"
              value={editNotes}
              onChange={(e) => setEditNotes(e.target.value)}
              placeholder="Notes"
              className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setEditing(null)} className="px-4 py-2 text-xs text-slate-500">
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
