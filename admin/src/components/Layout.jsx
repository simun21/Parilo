import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { api } from '../api';
import BrandLogo from './BrandLogo';

export default function Layout() {
  const navigate = useNavigate();

  async function handleLogout() {
    await api.logout();
    navigate('/login');
  }

  return (
    <div className="layout">
      <aside className="sidebar">
        <BrandLogo />
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/workers">Workers</NavLink>
          <NavLink to="/entries">Work Entries</NavLink>
          <NavLink to="/evidence">Evidencija</NavLink>
        </nav>
        <button type="button" className="btn-text logout-btn" onClick={handleLogout}>
          Sign out
        </button>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
