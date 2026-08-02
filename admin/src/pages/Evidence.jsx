import { useEffect, useMemo, useState } from 'react';
import { api } from '../api';
import {
  buildWorkerEvidence,
  COMPANY,
  groupWorkDaysByWorker,
  monthLabel,
} from '../utils/evidence';

function currentYearMonth() {
  const d = new Date();
  return { year: d.getFullYear(), month: d.getMonth() + 1 };
}

function EvidenceSheet({ report }) {
  const { worker, monthLabel: period, rows, totalLabel } = report;

  return (
    <section className="evidence-sheet">
      <header className="evidence-header">
        <p className="evidence-company">
          {COMPANY.name}, {COMPANY.address} (OIB: {COMPANY.oib})
        </p>
        <h2 className="evidence-title">EVIDENCIJA RADNOG VREMENA — {period}</h2>
        <p className="evidence-worker">
          Radnik: <strong>{worker.name}</strong>
          {worker.payroll_id && (
            <span className="evidence-payroll-id"> (ID: {worker.payroll_id})</span>
          )}
        </p>
      </header>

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
          {rows.map((row) => (
            <tr key={row.dateLabel}>
              <td>{row.dateLabel}</td>
              <td>
                {row.firstShift}
                {row.locations.length > 0 && row.firstShift !== 'SLOBODNO' && (
                  <span className="evidence-locations" title={row.locations.join(', ')}>
                    {' '}({row.locations.join(', ')})
                  </span>
                )}
              </td>
              <td>{row.secondShift}</td>
              <td>{row.breakTime}</td>
              <td>{row.regularTime}</td>
              <td>{row.overtimeTime}</td>
              <td>{row.totalTime}</td>
              <td>{row.netTime}</td>
            </tr>
          ))}
          <tr className="evidence-total-row">
            <td colSpan={5}><strong>UKUPNO</strong></td>
            <td colSpan={3}><strong>{totalLabel}</strong></td>
          </tr>
        </tbody>
      </table>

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
  const initial = currentYearMonth();
  const [year, setYear] = useState(initial.year);
  const [month, setMonth] = useState(initial.month);
  const [workerId, setWorkerId] = useState('');
  const [allWorkers, setAllWorkers] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [workDays, setWorkDays] = useState([]);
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

  const reports = useMemo(() => {
    const grouped = groupWorkDaysByWorker(workDays);
    return workers.map((worker) => {
      const hoursByDate = grouped[worker.id] || {};
      return buildWorkerEvidence(worker, year, month, hoursByDate);
    });
  }, [workers, workDays, year, month]);

  const years = useMemo(() => {
    const current = new Date().getFullYear();
    return [current - 1, current, current + 1];
  }, []);

  const monthNames = [
    'Siječanj', 'Veljača', 'Ožujak', 'Travanj', 'Svibanj', 'Lipanj',
    'Srpanj', 'Kolovoz', 'Rujan', 'Listopad', 'Studeni', 'Prosinac',
  ];

  function handlePrint() {
    window.print();
  }

  return (
    <div className="evidence-page">
      <header className="page-header row-header no-print">
        <div>
          <h1>Evidencija radnog vremena</h1>
          <p className="muted">
            Mjesečni pregled i ispis evidencije po radniku — format kao službena tablica.
          </p>
        </div>
        <button type="button" className="btn-primary" onClick={handlePrint} disabled={loading || reports.length === 0}>
          Ispis / PDF
        </button>
      </header>

      <div className="card filters-card no-print">
        <label>
          Godina
          <select value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {years.map((y) => (
              <option key={y} value={y}>{y}</option>
            ))}
          </select>
        </label>
        <label>
          Mjesec
          <select value={month} onChange={(e) => setMonth(Number(e.target.value))}>
            {monthNames.map((name, index) => (
              <option key={name} value={index + 1}>{name}</option>
            ))}
          </select>
        </label>
        <label>
          Radnik
          <select value={workerId} onChange={(e) => setWorkerId(e.target.value)}>
            <option value="">Svi radnici</option>
            {allWorkers.map((w) => (
              <option key={w.id} value={w.id}>{w.name}</option>
            ))}
          </select>
        </label>
        <button type="button" className="btn-secondary" onClick={loadData}>
          Osvježi
        </button>
      </div>

      {error && <p className="error no-print">{error}</p>}

      <div className="evidence-meta no-print">
        <span>{reports.length} radnik{reports.length === 1 ? '' : 'a'}</span>
        <span className="muted">{monthLabel(year, month)}</span>
      </div>

      {loading ? (
        <p className="muted no-print">Učitavanje…</p>
      ) : reports.length === 0 ? (
        <p className="muted no-print">Nema radnika za prikaz.</p>
      ) : (
        <div className="evidence-reports">
          {reports.map((report) => (
            <EvidenceSheet key={report.worker.id} report={report} />
          ))}
        </div>
      )}
    </div>
  );
}
