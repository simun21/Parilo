const DAY_NAMES = ['Ned', 'Pon', 'Uto', 'Sri', 'Čet', 'Pet', 'Sub'];

const MONTH_NAMES = [
  'Siječanj', 'Veljača', 'Ožujak', 'Travanj', 'Svibanj', 'Lipanj',
  'Srpanj', 'Kolovoz', 'Rujan', 'Listopad', 'Studeni', 'Prosinac',
];

export const COMPANY = {
  name: 'PARILO d.o.o.',
  address: 'Ulica Ante Starčevića 23, 20260 Korčula',
  oib: '25870525863',
  director: 'Nikola Granić',
};

export function monthLabel(year, month) {
  return `${MONTH_NAMES[month - 1]} ${year}.`;
}

export function formatHoursToClock(hours) {
  const totalMinutes = Math.round(Math.max(0, hours) * 60);
  const h = Math.floor(totalMinutes / 60);
  const m = totalMinutes % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function formatTotalHours(hours) {
  const totalMinutes = Math.round(Math.max(0, hours) * 60);
  const h = Math.floor(totalMinutes / 60);
  const m = totalMinutes % 60;
  return `${h}:${String(m).padStart(2, '0')} h`;
}

function addMinutesToTime(startHour, startMin, addMinutes) {
  const total = startHour * 60 + startMin + addMinutes;
  const h = Math.floor(total / 60) % 24;
  const m = total % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function parseShiftDuration(shiftStr) {
  if (!shiftStr || shiftStr === '—' || shiftStr === 'SLOBODNO') return 0;
  const match = String(shiftStr).trim().match(/(\d{1,2}):(\d{2})\s*[-–—]\s*(\d{1,2}):(\d{2})/);
  if (!match) return 0;
  const startMinutes = Number(match[1]) * 60 + Number(match[2]);
  let endMinutes = Number(match[3]) * 60 + Number(match[4]);
  if (endMinutes <= startMinutes) endMinutes += 24 * 60;
  return (endMinutes - startMinutes) / 60;
}

export function recalculateFromShifts(firstShift, secondShift) {
  if (firstShift === 'SLOBODNO') {
    return {
      breakTime: formatHoursToClock(0),
      regularTime: formatHoursToClock(0),
      overtimeTime: formatHoursToClock(0),
      totalTime: formatHoursToClock(0),
      netTime: formatHoursToClock(0),
    };
  }

  const firstHours = parseShiftDuration(firstShift);
  const secondHours = parseShiftDuration(secondShift);

  if (firstHours === 0 && secondHours === 0) {
    return {
      breakTime: formatHoursToClock(0),
      regularTime: formatHoursToClock(0),
      overtimeTime: formatHoursToClock(0),
      totalTime: formatHoursToClock(0),
      netTime: formatHoursToClock(0),
    };
  }

  const totalHours = firstHours + secondHours;
  const breakHours = totalHours > 4 ? 0.5 : 0;
  const regularHours = Math.min(totalHours, 8);
  const overtimeHours = Math.max(0, totalHours - 8);

  return {
    breakTime: formatHoursToClock(breakHours),
    regularTime: formatHoursToClock(regularHours),
    overtimeTime: formatHoursToClock(overtimeHours),
    totalTime: formatHoursToClock(totalHours),
    netTime: formatHoursToClock(totalHours),
  };
}

function formatTimeHHMM(time) {
  if (!time) return null;
  return String(time).slice(0, 5);
}

function formatShiftRange(start, end) {
  const startLabel = formatTimeHHMM(start);
  const endLabel = formatTimeHHMM(end);
  if (!startLabel || !endLabel) return '';
  return `${startLabel} - ${endLabel}`;
}

function deriveShiftFromTotal(hours) {
  if (hours <= 0) {
    return {
      firstShift: 'SLOBODNO',
      secondShift: '',
      breakHours: 0,
      regularHours: 0,
      overtimeHours: 0,
      totalHours: 0,
    };
  }

  const breakHours = hours >= 8 ? 0.5 : (hours > 4 ? 0.5 : 0);
  const endTime = addMinutesToTime(8, 0, Math.round((hours + breakHours) * 60));
  const regularHours = Math.min(hours, 8);
  const overtimeHours = Math.max(0, hours - 8);

  return {
    firstShift: `08:00 - ${endTime}`,
    secondShift: '',
    breakHours,
    regularHours,
    overtimeHours,
    totalHours: hours,
  };
}

function buildRowFromDayData(iso, label, isWeekend, dayData) {
  if (!dayData || dayData.is_day_off) {
    return {
      iso,
      dateLabel: label,
      isWeekend,
      firstShift: 'SLOBODNO',
      secondShift: '—',
      breakTime: formatHoursToClock(0),
      regularTime: formatHoursToClock(0),
      overtimeTime: formatHoursToClock(0),
      totalTime: formatHoursToClock(0),
      netTime: formatHoursToClock(0),
      firstLocation: '',
      secondLocation: '',
    };
  }

  const firstShift = formatShiftRange(dayData.first_shift_start, dayData.first_shift_end);
  const secondShift = formatShiftRange(dayData.second_shift_start, dayData.second_shift_end);
  const hasStoredShifts = Boolean(firstShift || secondShift);

  if (hasStoredShifts) {
    const calc = recalculateFromShifts(
      firstShift || '—',
      secondShift || '—',
    );

    return {
      iso,
      dateLabel: label,
      isWeekend,
      firstShift: firstShift || '—',
      secondShift: secondShift || '—',
      breakTime: calc.breakTime,
      regularTime: calc.regularTime,
      overtimeTime: calc.overtimeTime,
      totalTime: calc.totalTime,
      netTime: calc.netTime,
      firstLocation: dayData.first_shift_location || '',
      secondLocation: dayData.second_shift_location || '',
    };
  }

  const entries = dayData.apartment_entries || [];
  const dayHours = entries.reduce((sum, e) => sum + Number(e.hours_spent || 0), 0);
  const shift = deriveShiftFromTotal(dayHours);
  const locations = entries
    .filter((e) => Number(e.hours_spent) > 0)
    .map((e) => e.apartment_name);

  return {
    iso,
    dateLabel: label,
    isWeekend,
    firstShift: shift.firstShift,
    secondShift: shift.secondShift || '—',
    breakTime: formatHoursToClock(shift.breakHours),
    regularTime: formatHoursToClock(shift.regularHours),
    overtimeTime: formatHoursToClock(shift.overtimeHours),
    totalTime: formatHoursToClock(shift.totalHours),
    netTime: formatHoursToClock(shift.totalHours),
    firstLocation: locations[0] || '',
    secondLocation: locations[1] || '',
  };
}

export function buildMonthDays(year, month) {
  const days = [];
  const count = new Date(year, month, 0).getDate();
  for (let day = 1; day <= count; day += 1) {
    const date = new Date(year, month - 1, day);
    const iso = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
    days.push({
      iso,
      label: `${DAY_NAMES[date.getDay()]}, ${String(day).padStart(2, '0')}.${String(month).padStart(2, '0')}.`,
      isWeekend: date.getDay() === 0 || date.getDay() === 6,
    });
  }
  return days;
}

export function buildWorkerEvidence(worker, year, month, daysByDate) {
  const days = buildMonthDays(year, month);
  let totalHours = 0;

  const rows = days.map(({ iso, label, isWeekend }) => {
    const row = buildRowFromDayData(iso, label, isWeekend, daysByDate[iso]);
    totalHours += parseShiftDuration(row.firstShift) + parseShiftDuration(row.secondShift);
    return row;
  });

  return {
    worker,
    monthLabel: monthLabel(year, month),
    rows,
    totalHours,
    totalLabel: formatTotalHours(totalHours),
  };
}

export function groupWorkDaysByWorker(workDays) {
  const map = {};

  for (const day of workDays || []) {
    const workerId = day.worker_id;
    if (!map[workerId]) map[workerId] = {};
    map[workerId][day.work_date] = day;
  }

  return map;
}
