import { ActivityCategory, ActivitySession, DailyRecord, Goal, TaskItem } from '../types/models';
import { formatDate, todayDateString } from './calendar';

export function buildJsonBackup(
  goals: Goal[],
  records: DailyRecord[],
  tasks: TaskItem[],
  categories: ActivityCategory[],
  sessions: ActivitySession[]
): string {
  return JSON.stringify(
    {
      schemaVersion: '4.0',
      exportedAt: Date.now(),
      goalsCount: goals.length,
      recordsCount: records.length,
      sessionsCount: sessions.length,
      goals: goals.map((g) => ({
        id: g.id,
        title: g.title,
        category: g.category,
        kind: g.kind,
        trackingType: g.trackingType,
        dailyTarget: g.dailyTarget,
        unit: g.unit,
        status: g.status,
      })),
      dailyRecords: records.map((r) => ({
        date: r.date,
        goalId: r.goalId,
        goalTitle: r.goalTitleSnapshot,
        targetValue: r.targetValue,
        actualValue: r.actualValue,
        completed: r.completed,
        notes: r.notes,
      })),
      tasks: tasks.map((t) => ({
        title: t.title,
        dueDate: t.dueDate,
        priority: t.priority,
        completed: t.completed,
      })),
      activityCategories: categories.map((c) => ({
        id: c.id,
        name: c.name,
        dailyTargetSeconds: c.dailyTargetSeconds,
        iconName: c.iconName,
        colorHex: c.colorHex,
        status: c.status,
      })),
      activitySessions: sessions.map((s) => ({
        id: s.id,
        date: s.date,
        categoryId: s.categoryId,
        categoryNameSnapshot: s.categoryNameSnapshot,
        subActivityId: s.subActivityId ?? '',
        subActivityNameSnapshot: s.subActivityNameSnapshot ?? '',
        actualSeconds: s.actualSeconds,
        targetSeconds: s.targetSeconds,
        notes: s.notes,
      })),
    },
    null,
    2
  );
}

function csvEscape(v: string): string {
  const clean = v.replace(/"/g, '""');
  return clean.includes(',') || clean.includes('"') || clean.includes('\n') ? `"${clean}"` : clean;
}

export function buildCsvExport(records: DailyRecord[]): string {
  const lines = ['Date,Goal,TrackingType,Target,Actual,Completed,Notes'];
  for (const r of records) {
    lines.push(
      [
        r.date,
        csvEscape(r.goalTitleSnapshot),
        r.trackingType,
        String(r.targetValue),
        String(r.actualValue),
        String(r.completed),
        csvEscape(r.notes),
      ].join(',')
    );
  }
  return lines.join('\n');
}

function parseCsvLine(line: string): string[] {
  const out: string[] = [];
  let cur = '';
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        cur += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === ',' && !inQuotes) {
      out.push(cur);
      cur = '';
    } else {
      cur += ch;
    }
  }
  out.push(cur);
  return out;
}

function normalizeDate(raw: string): string | null {
  const trimmed = raw.trim();
  if (/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) return trimmed;
  const slash = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(trimmed);
  if (slash) {
    const m = Number.parseInt(slash[1], 10);
    const d = Number.parseInt(slash[2], 10);
    const y = Number.parseInt(slash[3], 10);
    if (m >= 1 && m <= 12 && d >= 1 && d <= 31) return formatDate(y, m, d);
  }
  return null;
}

export interface ValidatedImportResult {
  newGoalsToCreate: Goal[];
  recordsToInsert: DailyRecord[];
  skippedDuplicates: number;
  invalidRows: number;
}

export function parseCsvImport(
  text: string,
  userId: string,
  existingGoals: Goal[],
  existingRecordIds: Set<string>
): ValidatedImportResult {
  const rows = text
    .split(/\r?\n/)
    .filter((l) => l.trim().length > 0)
    .map(parseCsvLine);
  if (rows.length < 2) {
    return { newGoalsToCreate: [], recordsToInsert: [], skippedDuplicates: 0, invalidRows: 0 };
  }
  const headers = rows[0].map((h) => h.toLowerCase());
  const dateCol = Math.max(0, headers.findIndex((h) => h.includes('date') || h.includes('day')));
  const goalCol = headers.findIndex((h) => h.includes('goal') || h.includes('habit') || h.includes('title'));
  const actualCol = headers.findIndex((h) => h.includes('actual') || h.includes('value') || h.includes('done'));
  const targetCol = headers.findIndex((h) => h.includes('target'));
  const notesCol = headers.findIndex((h) => h.includes('note'));

  const gCol = goalCol >= 0 ? goalCol : Math.min(1, headers.length - 1);
  const aCol = actualCol >= 0 ? actualCol : Math.min(2, headers.length - 1);

  const byTitle = new Map(existingGoals.map((g) => [g.title.trim().toLowerCase(), g]));
  const newGoals: Goal[] = [];
  const records: DailyRecord[] = [];
  let skippedDuplicates = 0;
  let invalidRows = 0;

  for (const row of rows.slice(1)) {
    const normDate = normalizeDate(row[dateCol] ?? '');
    const goalName = (row[gCol] ?? '').trim();
    const rawActual = (row[aCol] ?? '').trim();
    if (!normDate || !goalName) {
      invalidRows++;
      continue;
    }
    const lowerActual = rawActual.toLowerCase();
    const actualVal = ['true', 'yes', 'done', 'completed', 'x'].includes(lowerActual)
      ? 1
      : ['false', 'no', 'missed'].includes(lowerActual)
      ? 0
      : Number.parseFloat(rawActual.replace(/,/g, ''));
    if (Number.isNaN(actualVal)) {
      invalidRows++;
      continue;
    }

    const parsedTarget = targetCol >= 0 ? Number.parseFloat(row[targetCol] ?? '') : NaN;
    let goal = byTitle.get(goalName.toLowerCase());
    if (!goal) {
      const id = `imp_${goalName.toLowerCase().replace(/[^a-z0-9]+/g, '_').slice(0, 28)}_${newGoals.length}`;
      goal = {
        id,
        userId,
        title: goalName.slice(0, 120),
        description: 'Imported from CSV',
        category: 'Imported',
        iconName: 'flag',
        colorHex: '#2563EB',
        kind: 'HABIT',
        trackingType: ['true', 'yes', 'done', 'false', 'no'].includes(lowerActual) ? 'BOOLEAN' : 'NUMERIC',
        dailyTarget: Number.isNaN(parsedTarget) ? 1 : Math.max(1, parsedTarget),
        unit: 'units',
        priority: 'MEDIUM',
        status: 'ACTIVE',
        scheduledDays: [1, 2, 3, 4, 5, 6, 7],
        sortOrder: existingGoals.length + newGoals.length,
        startDate: normDate,
        checklistItems: [],
      };
      byTitle.set(goalName.toLowerCase(), goal);
      newGoals.push(goal);
    }

    const recId = `${normDate}_${goal.id}`;
    if (existingRecordIds.has(recId) || records.some((r) => r.id === recId)) {
      skippedDuplicates++;
      continue;
    }
    const targetVal = Number.isNaN(parsedTarget) ? Math.max(1, goal.dailyTarget) : Math.max(1, parsedTarget);
    records.push({
      id: recId,
      userId,
      date: normDate,
      goalId: goal.id,
      goalTitleSnapshot: goal.title,
      trackingType: goal.trackingType,
      targetValue: targetVal,
      actualValue: Math.max(0, actualVal),
      completed: actualVal >= targetVal,
      notes: notesCol >= 0 ? (row[notesCol] ?? '').slice(0, 1000) : '',
      practiceTags: [],
      checklistDoneIndices: [],
    });
  }

  return { newGoalsToCreate: newGoals, recordsToInsert: records, skippedDuplicates, invalidRows };
}

export function parseJsonBackupImport(
  rawText: string,
  userId: string,
  existingGoals: Goal[],
  existingRecordIds: Set<string>
): ValidatedImportResult {
  const root = JSON.parse(rawText) as {
    goals?: Array<Record<string, unknown>>;
    dailyRecords?: Array<Record<string, unknown>>;
  };
  const byId = new Map(existingGoals.map((g) => [g.id, g]));
  const byTitle = new Map(existingGoals.map((g) => [g.title.trim().toLowerCase(), g]));
  const newGoals: Goal[] = [];
  const records: DailyRecord[] = [];
  let skippedDuplicates = 0;
  let invalidRows = 0;
  const today = todayDateString();

  (root.goals ?? []).forEach((obj, idx) => {
    const title = String(obj.title ?? '').trim();
    if (!title) {
      invalidRows++;
      return;
    }
    const id = String(obj.id ?? '').trim() || `imp_json_${title.toLowerCase().replace(/[^a-z0-9]+/g, '_').slice(0, 28)}_${idx}`;
    if (byId.has(id) || byTitle.has(title.toLowerCase())) return;
    const g: Goal = {
      id,
      userId,
      title: title.slice(0, 120),
      description: '',
      category: String(obj.category ?? 'Imported').slice(0, 60) || 'Imported',
      iconName: 'flag',
      colorHex: '#2563EB',
      kind: obj.kind === 'GOAL' ? 'GOAL' : 'HABIT',
      trackingType: (['BOOLEAN', 'NUMERIC', 'DURATION', 'QUANTITY', 'CHECKLIST'].includes(String(obj.trackingType))
        ? String(obj.trackingType)
        : 'NUMERIC') as Goal['trackingType'],
      dailyTarget: Math.max(1, Number(obj.dailyTarget ?? 1) || 1),
      unit: String(obj.unit ?? 'units').slice(0, 40) || 'units',
      priority: 'MEDIUM',
      status: obj.status === 'ARCHIVED' ? 'ARCHIVED' : 'ACTIVE',
      scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: existingGoals.length + newGoals.length,
      startDate: today,
      checklistItems: [],
    };
    byId.set(g.id, g);
    byTitle.set(g.title.toLowerCase(), g);
    newGoals.push(g);
  });

  (root.dailyRecords ?? []).forEach((obj) => {
    const date = normalizeDate(String(obj.date ?? ''));
    const rawGoalId = String(obj.goalId ?? '').trim();
    const goalTitle = String(obj.goalTitle ?? obj.goalTitleSnapshot ?? '').trim();
    const resolved = byId.get(rawGoalId) ?? byTitle.get(goalTitle.toLowerCase());
    if (!date || (!resolved && !rawGoalId && !goalTitle)) {
      invalidRows++;
      return;
    }
    const finalGoalId =
      resolved?.id ??
      (rawGoalId || `imp_json_${goalTitle.toLowerCase().replace(/[^a-z0-9]+/g, '_').slice(0, 28)}`);
    const recId = `${date}_${finalGoalId}`;
    if (existingRecordIds.has(recId) || records.some((r) => r.id === recId)) {
      skippedDuplicates++;
      return;
    }
    const targetVal = Math.max(1, Number(obj.targetValue ?? resolved?.dailyTarget ?? 1) || 1);
    const actualVal = Math.max(0, Number(obj.actualValue ?? 0) || 0);
    records.push({
      id: recId,
      userId,
      date,
      goalId: finalGoalId,
      goalTitleSnapshot: (resolved?.title ?? goalTitle) || 'Imported Goal',
      trackingType: resolved?.trackingType ?? 'NUMERIC',
      targetValue: targetVal,
      actualValue: actualVal,
      completed: typeof obj.completed === 'boolean' ? obj.completed : actualVal >= targetVal,
      notes: String(obj.notes ?? '').slice(0, 1000),
      practiceTags: [],
      checklistDoneIndices: [],
    });
  });

  return { newGoalsToCreate: newGoals, recordsToInsert: records, skippedDuplicates, invalidRows };
}

export function triggerTextDownload(filename: string, content: string, mimeType: string): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
