import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { api } from '../api';
import { useLanguage } from '../i18n/LanguageContext';
import BrandLogo from './BrandLogo';

export default function Layout() {
  const navigate = useNavigate();
  const { locale, setLocale, t } = useLanguage();

  async function handleLogout() {
    await api.logout();
    navigate('/login');
  }

  return (
    <div className="layout">
      <aside className="sidebar">
        <BrandLogo />
        <nav>
          <NavLink to="/" end>{t.nav.dashboard}</NavLink>
          <NavLink to="/workers">{t.nav.workers}</NavLink>
          <NavLink to="/entries">{t.nav.entries}</NavLink>
          <NavLink to="/evidence">{t.nav.evidence}</NavLink>
        </nav>
        <div className="language-switcher">
          <span className="language-label">{t.language}</span>
          <div className="language-buttons">
            <button
              type="button"
              className={`lang-btn${locale === 'en' ? ' active' : ''}`}
              onClick={() => setLocale('en')}
            >
              EN
            </button>
            <button
              type="button"
              className={`lang-btn${locale === 'hr' ? ' active' : ''}`}
              onClick={() => setLocale('hr')}
            >
              HR
            </button>
          </div>
        </div>
        <button type="button" className="btn-text logout-btn" onClick={handleLogout}>
          {t.nav.signOut}
        </button>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
