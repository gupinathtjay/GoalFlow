import React, { useState } from 'react';
import { Download, Printer, Upload } from 'lucide-react';
import { useGoalFlow } from '../context/AppContext';
import {
  ValidatedImportResult,
  buildCsvExport,
  buildJsonBackup,
  parseCsvImport,
  parseJsonBackupImport,
  triggerTextDownload,
} from '../lib/portability';

export const ImportExportPage: React.FC = () => {
  const {
    userId,
    repo,
    goals,
    records,
    tasks,
    activityCategories,
    recentSessions,
    todayDate,
    showToast,
  } = useGoalFlow();

  const [preview, setPreview] = useState<ValidatedImportResult | null>(null);
  const [importError, setImportError] = useState<string | null>(null);

  const handleFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setImportError(null);
    try {
      const text = await file.text();
      const existingIds = new Set(records.map((r) => r.id));
      const parsed = file.name.toLowerCase().endsWith('.json')
        ? parseJsonBackupImport(text, userId, goals, existingIds)
        : parseCsvImport(text, userId, goals, existingIds);
      setPreview(parsed);
    } catch (err) {
      setImportError(err instanceof Error ? err.message : 'Failed to parse file');
    }
  };

  const commitImport = async () => {
    if (!preview) return;
    const existingIds = new Set(records.map((r) => r.id));
    const added = await repo.importData(userId, preview.newGoalsToCreate, preview.recordsToInsert, existingIds);
    setPreview(null);
    showToast(`Imported ${added} items safely`);
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Import &amp; Export</h1>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Portability with CSV spreadsheets, full V4 JSON backups, and printable PDF reports.
        </p>
      </div>

      {/* Exports */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4 no-print">
        <h2 className="font-bold text-base">Export Workspace</h2>
        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() =>
              triggerTextDownload(
                `goalflow_records_${todayDate}.csv`,
                buildCsvExport(records),
                'text/csv;charset=utf-8'
              )
            }
            className="inline-flex items-center gap-2 rounded-xl bg-blue-600 hover:bg-blue-700 text-white px-4 py-2.5 text-xs font-semibold"
          >
            <Download className="w-4 h-4" /> Export CSV (Excel Compatible)
          </button>

          <button
            type="button"
            onClick={() =>
              triggerTextDownload(
                `goalflow_v4_backup_${todayDate}.json`,
                buildJsonBackup(goals, records, tasks, activityCategories, recentSessions),
                'application/json'
              )
            }
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2.5 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <Download className="w-4 h-4" /> Export V4 JSON Backup
          </button>

          <button
            type="button"
            onClick={() => window.print()}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2.5 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <Printer className="w-4 h-4" /> Print / Save PDF Report
          </button>
        </div>
      </section>

      {/* Imports */}
      <section className="rounded-3xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 p-5 space-y-4 no-print">
        <h2 className="font-bold text-base">Import CSV or V4 JSON Backup</h2>
        <p className="text-xs text-slate-500">
          Duplicate date+goal records are skipped automatically so existing progress is never overwritten.
        </p>
        <label className="inline-flex items-center gap-2 rounded-xl border border-dashed border-slate-300 dark:border-slate-700 px-4 py-3 text-xs font-semibold cursor-pointer hover:bg-slate-50 dark:hover:bg-slate-800">
          <Upload className="w-4 h-4 text-blue-600" />
          <span>Choose .csv or .json file</span>
          <input type="file" accept=".csv,.json,text/csv,application/json" onChange={handleFile} className="hidden" />
        </label>

        {importError && <p className="text-xs text-rose-600">{importError}</p>}

        {preview && (
          <div className="rounded-2xl bg-slate-50 dark:bg-slate-800/60 p-4 space-y-3 border border-slate-200 dark:border-slate-700">
            <p className="text-sm font-semibold">Import Preview</p>
            <ul className="text-xs text-slate-600 dark:text-slate-300 space-y-1">
              <li>New goals to create: {preview.newGoalsToCreate.length}</li>
              <li>New daily records to import: {preview.recordsToInsert.length}</li>
              <li>Skipped duplicate records: {preview.skippedDuplicates}</li>
              <li>Invalid rows ignored: {preview.invalidRows}</li>
            </ul>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={commitImport}
                className="rounded-xl bg-blue-600 text-white px-4 py-2 text-xs font-semibold"
              >
                Confirm Import
              </button>
              <button
                type="button"
                onClick={() => setPreview(null)}
                className="rounded-xl px-4 py-2 text-xs text-slate-500"
              >
                Cancel
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  );
};
