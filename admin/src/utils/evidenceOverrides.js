const STORAGE_PREFIX = 'parilo-evidence-overrides';
const WORK_LOCATION_PREFIX = 'parilo-evidence-work-location';

export const EDITABLE_FIELDS = [
  'firstShift',
  'secondShift',
  'breakTime',
  'regularTime',
  'overtimeTime',
  'totalTime',
  'netTime',
];

function storageKey(workerId, year, month) {
  return `${STORAGE_PREFIX}:${workerId}:${year}:${month}`;
}

export function loadOverrides(workerId, year, month) {
  try {
    const raw = localStorage.getItem(storageKey(workerId, year, month));
    return raw ? JSON.parse(raw) : {};
  } catch {
    return {};
  }
}

export function saveOverrides(workerId, year, month, overrides) {
  localStorage.setItem(storageKey(workerId, year, month), JSON.stringify(overrides));
}

export function clearOverrides(workerId, year, month) {
  localStorage.removeItem(storageKey(workerId, year, month));
}

export function parseClockToHours(value) {
  if (!value || value === '—' || value === 'SLOBODNO') return 0;
  const match = String(value).trim().match(/^(\d+):(\d{2})$/);
  if (!match) return 0;
  return Number(match[1]) + Number(match[2]) / 60;
}

export function applyRowOverrides(row, overrides) {
  const rowOverrides = overrides?.[row.iso];
  if (!rowOverrides) return row;

  return {
    ...row,
    ...rowOverrides,
    isModified: true,
  };
}

export function computeTotalLabel(rows) {
  const totalHours = rows.reduce((sum, row) => sum + parseClockToHours(row.netTime), 0);
  const totalMinutes = Math.round(Math.max(0, totalHours) * 60);
  const h = Math.floor(totalMinutes / 60);
  const m = totalMinutes % 60;
  return `${h}:${String(m).padStart(2, '0')} h`;
}

export function countModifiedRows(overrides) {
  return Object.keys(overrides || {}).length;
}

function workLocationKey(workerId, year, month) {
  return `${WORK_LOCATION_PREFIX}:${workerId}:${year}:${month}`;
}

export function loadWorkLocation(workerId, year, month, fallback = '') {
  try {
    return localStorage.getItem(workLocationKey(workerId, year, month)) ?? fallback;
  } catch {
    return fallback;
  }
}

export function saveWorkLocation(workerId, year, month, location) {
  localStorage.setItem(workLocationKey(workerId, year, month), location);
}
