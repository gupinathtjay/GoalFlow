const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
];

const SHORT_MONTH_NAMES = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const SHORT_DAY_NAMES = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

export function monthName(month1To12: number): string {
  return MONTH_NAMES[Math.min(11, Math.max(0, month1To12 - 1))] ?? 'January';
}

export function shortMonthName(month1To12: number): string {
  return SHORT_MONTH_NAMES[Math.min(11, Math.max(0, month1To12 - 1))] ?? 'Jan';
}

export function shortDayName(isoDay1To7: number): string {
  return SHORT_DAY_NAMES[Math.min(6, Math.max(0, isoDay1To7 - 1))] ?? 'Mon';
}

export function isLeapYear(year: number): boolean {
  return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
}

export function daysInMonth(year: number, month1To12: number): number {
  switch (month1To12) {
    case 1:
    case 3:
    case 5:
    case 7:
    case 8:
    case 10:
    case 12:
      return 31;
    case 4:
    case 6:
    case 9:
    case 11:
      return 30;
    case 2:
      return isLeapYear(year) ? 29 : 28;
    default:
      return 30;
  }
}

export function formatDate(year: number, month1To12: number, day: number): string {
  return `${String(year).padStart(4, '0')}-${String(month1To12).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function parseYearMonthDay(dateStr: string): [number, number, number] | null {
  const parts = dateStr.split('-');
  if (parts.length !== 3) return null;
  const y = Number.parseInt(parts[0], 10);
  const m = Number.parseInt(parts[1], 10);
  const d = Number.parseInt(parts[2], 10);
  if (Number.isNaN(y) || Number.isNaN(m) || Number.isNaN(d)) return null;
  return [y, m, d];
}

export function todayDateString(timezoneId?: string): string {
  try {
    const tz = timezoneId && timezoneId.trim().length > 0 ? timezoneId : Intl.DateTimeFormat().resolvedOptions().timeZone;
    const fmt = new Intl.DateTimeFormat('en-CA', {
      timeZone: tz,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    });
    return fmt.format(new Date());
  } catch {
    const d = new Date();
    return formatDate(d.getFullYear(), d.getMonth() + 1, d.getDate());
  }
}

export function addDays(dateStr: string, deltaDays: number): string {
  const parsed = parseYearMonthDay(dateStr);
  if (!parsed) return dateStr;
  const [y, m, d] = parsed;
  const utc = new Date(Date.UTC(y, m - 1, d, 12, 0, 0));
  utc.setUTCDate(utc.getUTCDate() + deltaDays);
  return formatDate(utc.getUTCFullYear(), utc.getUTCMonth() + 1, utc.getUTCDate());
}

/** Returns ISO day of week: 1 = Monday .. 7 = Sunday */
export function isoDayOfWeek(dateStr: string): number {
  const parsed = parseYearMonthDay(dateStr);
  if (!parsed) return 1;
  const [y, m, d] = parsed;
  const utc = new Date(Date.UTC(y, m - 1, d, 12, 0, 0));
  const jsDay = utc.getUTCDay(); // 0=Sun..6=Sat
  return jsDay === 0 ? 7 : jsDay;
}

export function prettyDate(dateStr: string): string {
  const parsed = parseYearMonthDay(dateStr);
  if (!parsed) return dateStr;
  const [y, m, d] = parsed;
  const dow = shortDayName(isoDayOfWeek(dateStr));
  return `${dow}, ${shortMonthName(m)} ${d}, ${y}`;
}

export function datesInMonth(year: number, month1To12: number): string[] {
  const count = daysInMonth(year, month1To12);
  return Array.from({ length: count }, (_, idx) => formatDate(year, month1To12, idx + 1));
}

export function startOfWeekMonday(dateStr: string): string {
  const dow = isoDayOfWeek(dateStr);
  return addDays(dateStr, -(dow - 1));
}

export function weekDatesMondayToSunday(anchorDate: string): string[] {
  const monday = startOfWeekMonday(anchorDate);
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i));
}

export function weekKey(dateStr: string): string {
  const parsed = parseYearMonthDay(dateStr);
  if (!parsed) return '2026-W01';
  const [y, m, d] = parsed;
  const date = new Date(Date.UTC(y, m - 1, d, 12, 0, 0));
  // ISO week calculation matching java.util.Calendar(MONDAY, minimalDaysInFirstWeek=4)
  const dayNum = date.getUTCDay() || 7;
  date.setUTCDate(date.getUTCDate() + 4 - dayNum);
  const weekYear = date.getUTCFullYear();
  const yearStart = new Date(Date.UTC(weekYear, 0, 1, 12, 0, 0));
  const weekNo = Math.ceil(((date.getTime() - yearStart.getTime()) / 86_400_000 + 1) / 7);
  return `${String(weekYear).padStart(4, '0')}-W${String(weekNo).padStart(2, '0')}`;
}

export function dateRange(startDate: string, endDate: string): string[] {
  if (startDate > endDate) return [];
  const res: string[] = [];
  let cursor = startDate;
  let guard = 0;
  while (cursor <= endDate && guard < 1500) {
    res.push(cursor);
    cursor = addDays(cursor, 1);
    guard++;
  }
  return res;
}
