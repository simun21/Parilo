import { useEffect, useState } from 'react';
import { api } from '../api';

export default function Dashboard() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.getStats()
      .then(setStats)
      .catch((err) => setError(err.message));
  }, []);

  if (error) return <p className="error">{error}</p>;
  if (!stats) return <p className="muted">Loading dashboard…</p>;

  return (
    <div>
      <header className="page-header">
        <h1>Dashboard</h1>
        <p className="muted">Overview of your cleaning team activity.</p>
      </header>
      <div className="stats-grid">
        <article className="card stat-card">
          <span className="stat-label">Active workers</span>
          <strong className="stat-value">{stats.activeWorkers}</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">Hours today</span>
          <strong className="stat-value">{stats.todayHours} h</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">Work days today</span>
          <strong className="stat-value">{stats.todayWorkDays}</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">Total hours (all time)</span>
          <strong className="stat-value">{stats.totalHours} h</strong>
        </article>
      </div>
    </div>
  );
}
