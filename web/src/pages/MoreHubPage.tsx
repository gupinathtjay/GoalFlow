import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { GoalFlowIcon } from '../components/IconResolver';

export const MoreHubPage: React.FC = () => {
  const navigate = useNavigate();
  const items = [
    { to: '/studio', title: 'Activity Studio', subtitle: 'Focus timer, custom categories & sub-activities', icon: 'timer' },
    { to: '/history', title: 'Session History', subtitle: 'Paginated focus logs & edits', icon: 'history' },
    { to: '/goals', title: 'Goals & Habits', subtitle: 'Manage 13 starter goals + custom habits', icon: 'flag' },
    { to: '/tasks', title: 'Tasks', subtitle: 'Daily, upcoming & overdue action items', icon: 'tasks' },
    { to: '/calendar', title: 'Calendar', subtitle: 'Monthly execution states & streaks', icon: 'calendar' },
    { to: '/nav-customizer', title: 'Customize Navigation', subtitle: 'Edit mobile bar tabs, icons & shortcuts', icon: 'tune' },
    { to: '/import-export', title: 'Import & Export', subtitle: 'CSV, V4 JSON backup & PDF report', icon: 'import_export' },
    { to: '/settings', title: 'Settings', subtitle: 'Theme, Low Data Mode, timezone & profile', icon: 'tune' },
  ];

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-bold">More</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">All GoalFlow tools, history, and customization</p>
      </div>

      <div className="grid sm:grid-cols-2 gap-3">
        {items.map((it) => (
          <button
            key={it.to}
            type="button"
            onClick={() => navigate(it.to)}
            className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-4 flex items-center justify-between gap-3 text-left hover:border-blue-400 transition"
          >
            <div className="flex items-center gap-3 min-w-0">
              <div className="h-10 w-10 rounded-xl bg-blue-50 dark:bg-blue-950/60 text-blue-600 dark:text-blue-400 flex items-center justify-center shrink-0">
                <GoalFlowIcon name={it.icon} className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className="font-semibold text-sm">{it.title}</p>
                <p className="text-xs text-slate-500 truncate">{it.subtitle}</p>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 text-slate-400 shrink-0" />
          </button>
        ))}
      </div>
    </div>
  );
};
