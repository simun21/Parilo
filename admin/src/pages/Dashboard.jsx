import { useEffect, useState } from 'react';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';

export default function Dashboard() {
  const { t } = useLanguage();
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.getStats()
      .then(setStats)
      .catch((err) => setError(err.message));
  }, []);

  if (error) return <p className="error">{error}</p>;
  if (!stats) return <p className="muted">{t.dashboard.loading}</p>;

  return (
    <div>
      <header className="page-header">
        <h1>{t.dashboard.title}</h1>
        <p className="muted">{t.dashboard.subtitle}</p>
      </header>
      <div className="stats-grid">
        <article className="card stat-card">
          <span className="stat-label">{t.dashboard.activeWorkers}</span>
          <strong className="stat-value">{stats.activeWorkers}</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">{t.dashboard.hoursToday}</span>
          <strong className="stat-value">{stats.todayHours} h</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">{t.dashboard.workDaysToday}</span>
          <strong className="stat-value">{stats.todayWorkDays}</strong>
        </article>
        <article className="card stat-card">
          <span className="stat-label">{t.dashboard.totalHours}</span>
          <strong className="stat-value">{stats.totalHours} h</strong>
        </article>
      </div>
    </div>
  );
}
