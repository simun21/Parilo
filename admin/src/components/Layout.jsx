import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { api } from '../api';

export default function Layout() {
  const navigate = useNavigate();

  async function handleLogout() {
    await api.logout();
    navigate('/login');
  }

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">P</span>
          <div>
            <strong>Parilo</strong>
            <small>Admin Panel</small>
          </div>
        </div>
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
