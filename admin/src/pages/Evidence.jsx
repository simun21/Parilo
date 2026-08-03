import { useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';
import {
  buildWorkerEvidence,
  COMPANY,
  groupWorkDaysByWorker,
  monthLabel,
  recalculateFromShifts,
} from '../utils/evidence';
import {
  applyRowOverrides,
  clearOverrides,
  computeTotalLabel,
  countModifiedRows,
  EDITABLE_FIELDS,
  loadOverrides,
  loadWorkLocation,
  saveOverrides,
  saveWorkLocation,
} from '../utils/evidenceOverrides';

function currentYearMonth() {
  const d = new Date();
  return { year: d.getFullYear(), month: d.getMonth() + 1 };
}

function EditableCell({ value, onChange, modified, ariaLabel }) {
  return (
    <input
      type="text"
      className={`evidence-cell-input${modified ? ' is-modified' : ''}`}
      value={value ?? ''}
      onChange={(e) => onChange(e.target.value)}
      aria-label={ariaLabel}
    />
  );
}

function EvidenceSheet({
  report,
  overrides,
  workLocation,
  onCellChange,
  onReset,
  onWorkLocationChange,
  t,
}) {
  const { worker, monthLabel: period, rows } = report;
  const displayRows = rows.map((row) => applyRowOverrides(row, overrides));
  const totalLabel = computeTotalLabel(displayRows);
  const modifiedCount = countModifiedRows(overrides);

  return (
    <section className="evidence-sheet">
      <div className="evidence-sheet-accent" aria-hidden="true" />

      <header className="evidence-header">
        <p className="evidence-company">
          {COMPANY.name}, {COMPANY.address} (OIB: {COMPANY.oib})
        </p>
        <h2 className="evidence-title">EVIDENCIJA RADNOG VREMENA — {period}</h2>
        <div className="evidence-worker-row">
          <p className="evidence-worker">
            Radnik: <strong>{worker.name}</strong>
            {worker.payroll_id && (
              <span className="evidence-payroll-id"> (ID: {worker.payroll_id})</span>
            )}
          </p>
          {modifiedCount > 0 && (
            <div className="evidence-sheet-actions no-print">
              <span className="evidence-modified-badge">
                {modifiedCount === 1 ? t.evidence.modifiedOne : t.evidence.modifiedMany(modifiedCount)}
              </span>
              <button type="button" className="btn-text evidence-reset-btn" onClick={onReset}>
                {t.evidence.resetData}
              </button>
            </div>
          )}
        </div>
      </header>

      <div className="evidence-table-wrap">
        <table className="evidence-table">
          <thead>
            <tr>
              <th>Datum</th>
              <th>Prva smjena<br /><span className="th-sub">(Od — Do)</span></th>
              <th>Druga smjena<br /><span className="th-sub">(Od — Do)</span></th>
              <th>Pauza</th>
              <th>Redovni rad</th>
              <th>Prekovremeni</th>
              <th>Ukupno</th>
              <th>Neto</th>
            </tr>
          </thead>
          <tbody>
            {displayRows.map((row) => (
              <tr
                key={row.iso}
                className={[
                  row.isWeekend ? 'evidence-weekend-row' : '',
                  row.isModified ? 'evidence-modified-row' : '',
                ].filter(Boolean).join(' ')}
              >
                <td className="evidence-date-cell">{row.dateLabel}</td>
                <td className="evidence-shift-cell">
                  <EditableCell
                    value={row.firstShift}
                    modified={Boolean(overrides?.[row.iso]?.firstShift)}
                    ariaLabel={t.evidence.editCell}
                    onChange={(value) => onCellChange(row.iso, 'firstShift', value)}
                  />
                  {row.firstLocation && row.firstShift !== 'SLOBODNO' && (
                    <span className="evidence-locations" title={row.firstLocation}>
                      ({row.firstLocation})
                    </span>
                  )}
                </td>
                <td className="evidence-shift-cell">
                  <EditableCell
                    value={row.secondShift}
                    modified={Boolean(overrides?.[row.iso]?.secondShift)}
                    ariaLabel={t.evidence.editCell}
                    onChange={(value) => onCellChange(row.iso, 'secondShift', value)}
                  />
                  {row.secondLocation && row.secondShift !== '—' && (
                    <span className="evidence-locations" title={row.secondLocation}>
                      ({row.secondLocation})
                    </span>
                  )}
                </td>
                {EDITABLE_FIELDS.slice(2).map((field) => (
                  <td key={field}>
                    <EditableCell
                      value={row[field]}
                      modified={Boolean(overrides?.[row.iso]?.[field])}
                      ariaLabel={t.evidence.editCell}
                      onChange={(value) => onCellChange(row.iso, field, value)}
                    />
                  </td>
                ))}
              </tr>
            ))}
            <tr className="evidence-total-row">
              <td colSpan={5}><strong>UKUPNO</strong></td>
              <td colSpan={3}><strong>{totalLabel}</strong></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div className="evidence-work-location">
        <label className="evidence-work-location-label">
          <span>Radno mjesto:</span>
          <input
            type="text"
            className="evidence-work-location-input"
            value={workLocation}
            onChange={(e) => onWorkLocationChange(e.target.value)}
            placeholder={COMPANY.address}
          />
        </label>
        <span className="evidence-work-location-hint no-print muted">{t.evidence.workLocationHint}</span>
      </div>

      <footer className="evidence-signatures">
        <div>
          <span>Potpis radnika:</span>
          <span className="signature-line">{worker.name}</span>
        </div>
        <div>
          <span>Direktor:</span>
          <span className="signature-line">{COMPANY.director}</span>
        </div>
      </footer>
    </section>
  );
}

export default function Evidence() {
  const { t } = useLanguage();
  const initial = currentYearMonth();
  const [year, setYear] = useState(initial.year);
  const [month, setMonth] = useState(initial.month);
  const [workerId, setWorkerId] = useState('');
  const [allWorkers, setAllWorkers] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [workDays, setWorkDays] = useState([]);
  const [overridesByWorker, setOverridesByWorker] = useState({});
  const [workLocationByWorker, setWorkLocationByWorker] = useState({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  async function loadData() {
    setLoading(true);
    try {
      const [allWorkersData, evidenceData] = await Promise.all([
        api.getWorkers(),
        api.getMonthlyEvidenceData({ year, month, workerId: workerId || undefined }),
      ]);
      setAllWorkers(allWorkersData);
      setWorkers(evidenceData.workers);
      setWorkDays(evidenceData.workDays);
      setError('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, [year, month, workerId]);

  useEffect(() => {
    const loadedOverrides = {};
    const loadedLocations = {};
    for (const worker of workers) {
      loadedOverrides[worker.id] = loadOverrides(worker.id, year, month);
      loadedLocations[worker.id] = loadWorkLocation(worker.id, year, month, COMPANY.address);
    }
    setOverridesByWorker(loadedOverrides);
    setWorkLocationByWorker(loadedLocations);
  }, [workers, year, month]);

  const reports = useMemo(() => {
    const grouped = groupWorkDaysByWorker(workDays);
    return workers.map((worker) => {
      const daysByDate = grouped[worker.id] || {};
      return buildWorkerEvidence(worker, year, month, daysByDate);
    });
  }, [workers, workDays, year, month]);

  const years = useMemo(() => {
    const current = new Date().getFullYear();
    return [current - 1, current, current + 1];
  }, []);

  function handleCellChange(workerReportId, originalRows, iso, field, value) {
    setOverridesByWorker((prev) => {
      const workerOverrides = { ...(prev[workerReportId] || {}) };
      const rowOverrides = { ...(workerOverrides[iso] || {}) };
      rowOverrides[field] = value;

      if (field === 'firstShift' || field === 'secondShift') {
        const originalRow = originalRows.find((row) => row.iso === iso);
        const firstShift = field === 'firstShift'
          ? value
          : (rowOverrides.firstShift ?? originalRow?.firstShift ?? '');
        const secondShift = field === 'secondShift'
          ? value
          : (rowOverrides.secondShift ?? originalRow?.secondShift ?? '');
        Object.assign(rowOverrides, recalculateFromShifts(firstShift, secondShift));
      }

      workerOverrides[iso] = rowOverrides;
      saveOverrides(workerReportId, year, month, workerOverrides);
      return { ...prev, [workerReportId]: workerOverrides };
    });
  }

  function handleWorkLocationChange(workerReportId, location) {
    setWorkLocationByWorker((prev) => ({ ...prev, [workerReportId]: location }));
    saveWorkLocation(workerReportId, year, month, location);
  }

  function handleResetWorker(workerReportId) {
    clearOverrides(workerReportId, year, month);
    setOverridesByWorker((prev) => ({ ...prev, [workerReportId]: {} }));
  }

  function handlePrint() {
    window.print();
  }

  return (
    <div className="evidence-page">
      <header className="page-header row-header no-print">
        <div>
          <h1>{t.evidence.title}</h1>
          <p className="muted">{t.evidence.subtitle}</p>
        </div>
        <button type="button" className="btn-primary" onClick={handlePrint} disabled={loading || reports.length === 0}>
          {t.evidence.printPdf}
        </button>
      </header>

      <div className="evidence-hint card no-print">
        <span className="evidence-hint-icon" aria-hidden="true">✎</span>
        <div>
          <strong>{t.evidence.manualEdit}</strong>
          <p className="muted evidence-hint-text">{t.evidence.manualEditHint}</p>
        </div>
      </div>

      <div className="card filters-card evidence-filters no-print">
        <label>
          {t.evidence.year}
          <select value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {years.map((y) => (
              <option key={y} value={y}>{y}</option>
            ))}
          </select>
        </label>
        <label>
          {t.evidence.month}
          <select value={month} onChange={(e) => setMonth(Number(e.target.value))}>
            {t.months.map((name, index) => (
              <option key={name} value={index + 1}>{name}</option>
            ))}
          </select>
        </label>
        <label>
          {t.evidence.worker}
          <select value={workerId} onChange={(e) => setWorkerId(e.target.value)}>
            <option value="">{t.evidence.allWorkers}</option>
            {allWorkers.map((w) => (
              <option key={w.id} value={w.id}>{w.name}</option>
            ))}
          </select>
        </label>
        <button type="button" className="btn-secondary" onClick={loadData}>
          {t.evidence.refresh}
        </button>
      </div>

      {error && <p className="error no-print">{error}</p>}

      <div className="evidence-meta no-print">
        <span>{t.evidence.workerCount(reports.length)}</span>
        <span className="muted">{monthLabel(year, month)}</span>
      </div>

      {loading ? (
        <p className="muted no-print">{t.evidence.loading}</p>
      ) : reports.length === 0 ? (
        <p className="muted no-print">{t.evidence.noWorkers}</p>
      ) : (
        <div className="evidence-reports">
          {reports.map((report) => (
            <EvidenceSheet
              key={report.worker.id}
              report={report}
              overrides={overridesByWorker[report.worker.id] || {}}
              workLocation={workLocationByWorker[report.worker.id] ?? COMPANY.address}
              onCellChange={(iso, field, value) => handleCellChange(report.worker.id, report.rows, iso, field, value)}
              onWorkLocationChange={(location) => handleWorkLocationChange(report.worker.id, location)}
              onReset={() => handleResetWorker(report.worker.id)}
              t={t}
            />
          ))}
        </div>
      )}
    </div>
  );
}
