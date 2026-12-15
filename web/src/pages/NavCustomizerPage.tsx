import React, { useState } from 'react';
import { ArrowDown, ArrowUp, RotateCcw, Save } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import { NavItemPref, defaultNavItems } from '../types/models';
import { GoalFlowIcon, ICON_CHOICES } from '../components/IconResolver';

const ROUTE_TARGETS = [
  { value: 'dashboard', label: 'Home' },
  { value: 'planners', label: 'Planner' },
  { value: 'studio', label: 'Activity Studio' },
  { value: 'analytics', label: 'Analytics' },
  { value: 'goals', label: 'Goals & Habits' },
  { value: 'tasks', label: 'Tasks' },
  { value: 'calendar', label: 'Calendar' },
  { value: 'history', label: 'Session History' },
  { value: 'more', label: 'More Hub' },
];

export const NavCustomizerPage: React.FC = () => {
  const { userId, repo, navigationPreferences, activityCategories, showToast } = useGoalFlow();
  const [items, setItems] = useState<NavItemPref[]>(() =>
    [...(navigationPreferences.items ?? defaultNavItems())].sort((a, b) => a.order - b.order)
  );
  const [favorites, setFavorites] = useState<string[]>(navigationPreferences.favoriteCategoryIds ?? []);

  const visiblePreview = items.filter((i) => i.visible).slice(0, 5);

  const moveItem = (idx: number, delta: number) => {
    const next = [...items];
    const target = idx + delta;
    if (target < 0 || target >= next.length) return;
    const [m] = next.splice(idx, 1);
    next.splice(target, 0, m);
    setItems(next.map((it, i) => ({ ...it, order: i })));
  };

  const updateItem = (idx: number, patch: Partial<NavItemPref>) => {
    setItems((prev) => prev.map((it, i) => (i === idx ? { ...it, ...patch } : it)));
  };

  const toggleFav = (catId: string) => {
    setFavorites((prev) => (prev.includes(catId) ? prev.filter((id) => id !== catId) : [...prev, catId]));
  };

  const save = async () => {
    await repo.saveNavigationPreferences(userId, {
      ...navigationPreferences,
      items: items.map((it, i) => ({ ...it, order: i })),
      favoriteCategoryIds: favorites,
    });
    showToast('Navigation preferences saved & synced');
  };

  const restore = async () => {
    await repo.restoreDefaultNavigationPreferences(userId);
    setItems(defaultNavItems());
    setFavorites([]);
    showToast('Restored default navigation');
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Customize Navigation</h1>
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Rename, reorder, swap icons, or pin Activity Studio categories directly to your 5-slot mobile bar.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={restore}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2 text-xs font-semibold"
          >
            <RotateCcw className="w-3.5 h-3.5" /> Restore Defaults
          </button>
          <button
            type="button"
            onClick={save}
            className="inline-flex items-center gap-1.5 rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
          >
            <Save className="w-3.5 h-3.5" /> Save Changes
          </button>
        </div>
      </div>

      {/* Live Preview */}
      <section className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-2">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">Live 5-Slot Mobile Bar Preview</p>
        <div
          className="grid border border-slate-200 dark:border-slate-800 rounded-2xl bg-slate-50 dark:bg-slate-950 py-2"
          style={{ gridTemplateColumns: `repeat(${Math.max(1, visiblePreview.length)}, minmax(0, 1fr))` }}
        >
          {visiblePreview.map((item) => (
            <div key={item.id} className="flex flex-col items-center justify-center py-1 text-blue-600 dark:text-blue-400">
              <GoalFlowIcon name={item.iconName} className="w-5 h-5" />
              <span className="text-[11px] font-medium mt-0.5 truncate max-w-full px-1">{item.label}</span>
            </div>
          ))}
        </div>
      </section>

      {/* Item Editor Rows */}
      <div className="space-y-3">
        {items.map((item, idx) => (
          <div
            key={item.id}
            className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-3"
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <GoalFlowIcon name={item.iconName} className="w-5 h-5 text-blue-600" />
                <input
                  type="text"
                  value={item.label}
                  maxLength={24}
                  onChange={(e) => updateItem(idx, { label: e.target.value })}
                  className="rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent px-3 py-1.5 text-sm font-semibold w-40"
                />
              </div>
              <div className="flex items-center gap-2">
                <label className="inline-flex items-center gap-1.5 text-xs font-medium cursor-pointer">
                  <input
                    type="checkbox"
                    checked={item.visible}
                    onChange={(e) => updateItem(idx, { visible: e.target.checked })}
                  />
                  Visible
                </label>
                <button type="button" onClick={() => moveItem(idx, -1)} disabled={idx === 0} className="p-1.5 rounded-lg disabled:opacity-30">
                  <ArrowUp className="w-4 h-4" />
                </button>
                <button type="button" onClick={() => moveItem(idx, 1)} disabled={idx === items.length - 1} className="p-1.5 rounded-lg disabled:opacity-30">
                  <ArrowDown className="w-4 h-4" />
                </button>
              </div>
            </div>

            <div className="grid sm:grid-cols-3 gap-2">
              <select
                value={item.destinationType}
                onChange={(e) => {
                  const destType = e.target.value as 'ROUTE' | 'CATEGORY';
                  updateItem(idx, {
                    destinationType: destType,
                    routeOrCategoryId:
                      destType === 'CATEGORY'
                        ? activityCategories[0]?.id ?? 'cat_study'
                        : 'dashboard',
                  });
                }}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-xs"
              >
                <option value="ROUTE">App Screen</option>
                <option value="CATEGORY">Activity Category Shortcut</option>
              </select>

              {item.destinationType === 'ROUTE' ? (
                <select
                  value={item.routeOrCategoryId}
                  onChange={(e) => updateItem(idx, { routeOrCategoryId: e.target.value })}
                  className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-xs"
                >
                  {ROUTE_TARGETS.map((r) => (
                    <option key={r.value} value={r.value}>
                      {r.label}
                    </option>
                  ))}
                </select>
              ) : (
                <select
                  value={item.routeOrCategoryId}
                  onChange={(e) => updateItem(idx, { routeOrCategoryId: e.target.value })}
                  className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-xs"
                >
                  {activityCategories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              )}

              <select
                value={item.iconName}
                onChange={(e) => updateItem(idx, { iconName: e.target.value })}
                className="rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 px-3 py-2 text-xs"
              >
                {ICON_CHOICES.map((ic) => (
                  <option key={ic.name} value={ic.name}>
                    Icon: {ic.label}
                  </option>
                ))}
              </select>
            </div>
          </div>
        ))}
      </div>

      {/* Favorite Categories on Dashboard */}
      <section className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 space-y-3">
        <h2 className="font-bold text-sm">Pinned Dashboard Studio Shortcuts</h2>
        <div className="flex flex-wrap gap-2">
          {activityCategories
            .filter((c) => c.status !== 'ARCHIVED')
            .map((cat) => {
              const selected = favorites.includes(cat.id);
              return (
                <button
                  key={cat.id}
                  type="button"
                  onClick={() => toggleFav(cat.id)}
                  className={`px-3 py-1.5 rounded-full text-xs font-semibold border transition ${
                    selected
                      ? 'bg-blue-600 text-white border-blue-600'
                      : 'border-slate-200 dark:border-slate-700'
                  }`}
                >
                  {cat.name}
                </button>
              );
            })}
        </div>
      </section>
    </div>
  );
};
