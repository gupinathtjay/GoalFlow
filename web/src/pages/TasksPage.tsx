import React, { useMemo, useState } from 'react';
import { Plus, Trash2 } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { GoalPriority } from '../types/models';

export const TasksPage: React.FC = () => {
  const { userId, repo, tasks, todayDate } = useGoalFlow();
  const [filter, setFilter] = useState<'ALL' | 'TODAY' | 'UPCOMING' | 'OVERDUE' | 'COMPLETED'>('ALL');
  const [title, setTitle] = useState('');
  const [dueDate, setDueDate] = useState(todayDate);
  const [priority, setPriority] = useState<GoalPriority>('MEDIUM');

  const filtered = useMemo(() => {
    return tasks.filter((t) => {
      if (filter === 'TODAY') return !t.completed && t.dueDate === todayDate;
      if (filter === 'UPCOMING') return !t.completed && t.dueDate > todayDate;
      if (filter === 'OVERDUE') return !t.completed && t.dueDate < todayDate;
      if (filter === 'COMPLETED') return t.completed;
      return true;
    });
  }, [tasks, filter, todayDate]);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await repo.saveTask(userId, {
      id: `task_${Date.now()}`,
      userId,
      title: title.trim(),
      description: '',
      dueDate,
      priority,
      completed: false,
    });
    setTitle('');
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold">Tasks</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">One-off action items synced in real time across devices.</p>
      </div>

      <form onSubmit={handleAdd} className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex flex-wrap gap-2">
        <input
          type="text"
          required
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="Add new task..."
          className="flex-1 min-w-[180px] rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3.5 py-2 text-sm"
        />
        <input
          type="date"
          value={dueDate}
          onChange={(e) => setDueDate(e.target.value)}
          className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-2 text-sm"
        />
        <select
          value={priority}
          onChange={(e) => setPriority(e.target.value as GoalPriority)}
          className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-sm"
        >
          <option value="HIGH">High</option>
          <option value="MEDIUM">Medium</option>
          <option value="LOW">Low</option>
        </select>
        <button type="submit" className="inline-flex items-center gap-1 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold">
          <Plus className="w-4 h-4" /> Add
        </button>
      </form>

      <div className="flex flex-wrap gap-1.5">
        {(['ALL', 'TODAY', 'UPCOMING', 'OVERDUE', 'COMPLETED'] as const).map((f) => (
          <button
            key={f}
            type="button"
            onClick={() => setFilter(f)}
            className={`px-3 py-1.5 rounded-full text-xs font-semibold border ${
              filter === f ? 'bg-blue-600 text-white border-blue-600' : 'border-slate-200 dark:border-slate-700'
            }`}
          >
            {f}
          </button>
        ))}
      </div>

      <div className="space-y-2">
        {filtered.map((t) => (
          <div
            key={t.id}
            className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-3.5 flex items-center justify-between gap-3"
          >
            <label className="flex items-center gap-3 cursor-pointer min-w-0 flex-1">
              <input
                type="checkbox"
                checked={t.completed}
                onChange={() => repo.toggleTaskCompleted(userId, t.id, !t.completed)}
                className="rounded border-slate-300 text-blue-600"
              />
              <div className="min-w-0">
                <p className={`text-sm font-semibold truncate ${t.completed ? 'line-through text-slate-400' : ''}`}>{t.title}</p>
                <p className="text-xs text-slate-400">{t.dueDate} • {t.priority}</p>
              </div>
            </label>
            <button type="button" onClick={() => repo.deleteTask(userId, t.id)} className="p-1.5 text-rose-500">
              <Trash2 className="w-4 h-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
};
