import { CalendarDayState, GoalPerformanceStat, MonthlyBreakdownStat } from '../lib/deterministic';

export function CompletionRingSvg({
  percent,
  size = 112,
  strokeWidth = 10,
  label,
}: {
  percent: number;
  size?: number;
  strokeWidth?: number;
  label?: string;
}) {
  const clamped = Math.min(100, Math.max(0, percent));
  const r = (size - strokeWidth) / 2;
  const c = 2 * Math.PI * r;
  const dash = c - (clamped / 100) * c;

  return (
    <div className="relative inline-flex items-center justify-center" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="-rotate-90" aria-label={`Completion ${Math.round(clamped)}%`}>
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="currentColor"
          strokeWidth={strokeWidth}
          className="text-slate-200 dark:text-slate-800"
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="currentColor"
          strokeWidth={strokeWidth}
          strokeDasharray={c}
          strokeDashoffset={dash}
          strokeLinecap="round"
          className="text-blue-600 dark:text-blue-400 transition-all duration-300"
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
        <span className="text-xl font-bold text-slate-900 dark:text-slate-100">{Math.round(clamped)}%</span>
        {label && <span className="text-[11px] text-slate-500 dark:text-slate-400">{label}</span>}
      </div>
    </div>
  );
}

export function TrendLineChartSvg({ points }: { points: Array<{ label: string; value: number }> }) {
  const w = 520;
  const h = 160;
  const padX = 24;
  const padY = 16;
  const plotW = w - padX * 2;
  const plotH = h - padY * 2;

  if (points.length === 0) {
    return <p className="text-sm text-slate-500 dark:text-slate-400 py-8 text-center">No data available yet.</p>;
  }

  const coords = points.map((p, idx) => {
    const x = padX + (points.length === 1 ? plotW / 2 : (idx / (points.length - 1)) * plotW);
    const y = padY + plotH - (Math.min(100, Math.max(0, p.value)) / 100) * plotH;
    return { x, y, ...p };
  });

  const pathD = coords.map((pt, i) => `${i === 0 ? 'M' : 'L'} ${pt.x.toFixed(1)} ${pt.y.toFixed(1)}`).join(' ');
  const areaD = `${pathD} L ${coords[coords.length - 1].x.toFixed(1)} ${(padY + plotH).toFixed(1)} L ${coords[0].x.toFixed(1)} ${(padY + plotH).toFixed(1)} Z`;

  return (
    <svg viewBox={`0 0 ${w} ${h}`} className="w-full h-44 overflow-visible" role="img" aria-label="Completion trend chart">
      {[0, 25, 50, 75, 100].map((v) => {
        const y = padY + plotH - (v / 100) * plotH;
        return (
          <g key={v}>
            <line x1={padX} y1={y} x2={w - padX} y2={y} stroke="currentColor" strokeDasharray="3 3" className="text-slate-200 dark:text-slate-800" />
            <text x={2} y={y + 3} fontSize="9" fill="currentColor" className="text-slate-400">
              {v}%
            </text>
          </g>
        );
      })}
      <path d={areaD} fill="rgba(37, 99, 235, 0.12)" />
      <path d={pathD} fill="none" stroke="#2563EB" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
      {coords.map((pt, idx) => (
        <circle key={idx} cx={pt.x} cy={pt.y} r="2.8" fill="#2563EB">
          <title>{`${pt.label}: ${Math.round(pt.value)}%`}</title>
        </circle>
      ))}
    </svg>
  );
}

const MONTH_NAMES = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

export function MonthlyBarChartSvg({ stats }: { stats: MonthlyBreakdownStat[] }) {
  const w = 520;
  const h = 170;
  const padX = 24;
  const padB = 24;
  const padT = 14;
  const plotW = w - padX * 2;
  const plotH = h - padT - padB;
  const barW = Math.max(12, plotW / 12 - 10);

  return (
    <svg viewBox={`0 0 ${w} ${h}`} className="w-full h-44" role="img" aria-label="12-month consistency bar chart">
      {stats.map((m, idx) => {
        const pct = Math.min(100, Math.max(0, m.completionPercent));
        const barH = (pct / 100) * plotH;
        const x = padX + idx * (plotW / 12) + 5;
        const y = padT + plotH - barH;
        return (
          <g key={m.month}>
            <rect
              x={x}
              y={padT}
              width={barW}
              height={plotH}
              rx={5}
              fill="currentColor"
              className="text-slate-100 dark:text-slate-800/80"
            />
            {pct > 0 && (
              <rect
                x={x}
                y={y}
                width={barW}
                height={Math.max(3, barH)}
                rx={5}
                fill={pct >= 80 ? '#16A34A' : pct >= 50 ? '#2563EB' : '#F59E0B'}
              >
                <title>{`${MONTH_NAMES[m.month - 1]}: ${Math.round(pct)}% (${m.perfectDays} perfect days)`}</title>
              </rect>
            )}
            <text
              x={x + barW / 2}
              y={h - 6}
              textAnchor="middle"
              fontSize="10"
              fill="currentColor"
              className="text-slate-500 dark:text-slate-400"
            >
              {MONTH_NAMES[m.month - 1]}
            </text>
          </g>
        );
      })}
    </svg>
  );
}

export function HeatmapGrid({
  days,
}: {
  days: Array<{ date: string; state: CalendarDayState; percent: number }>;
}) {
  const colorFor = (s: CalendarDayState) => {
    switch (s) {
      case 'PERFECT':
        return 'bg-emerald-500 text-white';
      case 'COMPLETED':
        return 'bg-blue-600 text-white';
      case 'PARTIAL':
        return 'bg-amber-400 text-slate-900';
      case 'MISSED':
        return 'bg-rose-400/80 text-white';
      case 'REST':
        return 'bg-purple-300/60 dark:bg-purple-800/60';
      case 'FUTURE':
        return 'bg-slate-100 dark:bg-slate-800/50';
      default:
        return 'bg-slate-200 dark:bg-slate-800';
    }
  };
  return (
    <div className="grid grid-cols-14 gap-1.5 sm:grid-cols-12 md:grid-cols-14" style={{ gridTemplateColumns: 'repeat(14, minmax(0, 1fr))' }}>
      {days.map((d) => (
        <div
          key={d.date}
          title={`${d.date}: ${d.state} (${Math.round(d.percent)}%)`}
          className={`aspect-square rounded-[4px] ${colorFor(d.state)} transition-transform hover:scale-110`}
        />
      ))}
    </div>
  );
}

export function GoalPerformanceBars({ stats }: { stats: GoalPerformanceStat[] }) {
  return (
    <div className="space-y-3">
      {stats.map((s) => (
        <div key={s.goalId} className="space-y-1">
          <div className="flex items-center justify-between text-sm">
            <span className="font-medium text-slate-800 dark:text-slate-200 truncate pr-3">{s.title}</span>
            <span className="text-xs text-slate-500 dark:text-slate-400 shrink-0">
              {s.completedDays}/{s.scheduledDaysCount} days ({Math.round(s.completionRate)}%)
            </span>
          </div>
          <div className="h-2.5 w-full rounded-full bg-slate-100 dark:bg-slate-800 overflow-hidden">
            <div
              className="h-full rounded-full transition-all duration-300"
              style={{
                width: `${Math.min(100, Math.max(0, s.completionRate))}%`,
                backgroundColor: s.colorHex || '#2563EB',
              }}
            />
          </div>
        </div>
      ))}
    </div>
  );
}
