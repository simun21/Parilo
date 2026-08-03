import { useEffect, useState } from 'react';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

function monthStartIso() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`;
}

export default function Entries() {
  const { t } = useLanguage();
  const [entries, setEntries] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [filters, setFilters] = useState({
    from: monthStartIso(),
    to: todayIso(),
    workerId: '',
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  async function loadData() {
    setLoading(true);
    try {
      const params = { from: filters.from, to: filters.to };
      if (filters.workerId) params.workerId = filters.workerId;

      const [entriesData, workersData] = await Promise.all([
        api.getEntries(params),
        api.getWorkers(),
      ]);
      setEntries(entriesData);
      setWorkers(workersData);
      setError('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadData();
  }, []);

  async function handleExport() {
    try {
      const params = { from: filters.from, to: filters.to };
      if (filters.workerId) params.workerId = filters.workerId;
      const csv = await api.exportCsv(params);
      const blob = new Blob([csv], { type: 'text/csv' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `parilo-${filters.from}-${filters.to}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(err.message);
    }
  }

  const totalHours = entries.reduce((sum, e) => sum + e.hours, 0);

  return (
    <div>
      <header className="page-header row-header">
        <div>
          <h1>{t.entries.title}</h1>
          <p className="muted">{t.entries.subtitle}</p>
        </div>
        <button type="button" className="btn-primary" onClick={handleExport}>
          {t.entries.exportCsv}
        </button>
      </header>

      <div className="card filters-card">
        <label>
          {t.entries.from}
          <input
            type="date"
            value={filters.from}
            onChange={(e) => setFilters({ ...filters, from: e.target.value })}
          />
        </label>
        <label>
          {t.entries.to}
          <input
            type="date"
            value={filters.to}
            onChange={(e) => setFilters({ ...filters, to: e.target.value })}
          />
        </label>
        <label>
          {t.entries.worker}
          <select
            value={filters.workerId}
            onChange={(e) => setFilters({ ...filters, workerId: e.target.value })}
          >
            <option value="">{t.entries.allWorkers}</option>
            {workers.map((w) => (
              <option key={w.id} value={w.id}>{w.name}</option>
            ))}
          </select>
        </label>
        <button type="button" className="btn-secondary" onClick={loadData}>
          {t.entries.apply}
        </button>
      </div>

      {error && <p className="error">{error}</p>}

      <div className="card table-card">
        <div className="table-meta">
          <span>{entries.length} {t.entries.entries}</span>
          <strong>{Math.round(totalHours * 10) / 10} h {t.entries.total.toLowerCase()}</strong>
        </div>
        {loading ? (
          <p className="muted">{t.entries.loading}</p>
        ) : entries.length === 0 ? (
          <p className="muted">{t.entries.noEntries}</p>
        ) : (
          <table>
            <thead>
              <tr>
                <th>{t.entries.worker}</th>
                <th>{t.entries.date}</th>
                <th>{t.entries.location}</th>
                <th>{t.entries.hours}</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((entry) => (
                <tr key={entry.id}>
                  <td>{entry.worker}</td>
                  <td>{entry.date}</td>
                  <td>{entry.location}</td>
                  <td>{entry.hours} h</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
