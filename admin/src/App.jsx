import { useEffect, useState } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { getSession, onAuthChange } from './supabase';
import Layout from './components/Layout';
import Dashboard from './pages/Dashboard';
import Entries from './pages/Entries';
import Evidence from './pages/Evidence';
import Download from './pages/Download';
import Login from './pages/Login';
import Workers from './pages/Workers';

function PrivateRoute({ session, children }) {
  if (session === undefined) return <p className="muted page-loading">Loading…</p>;
  return session ? children : <Navigate to="/login" replace />;
}

export default function App() {
  const [session, setSession] = useState(undefined);

  useEffect(() => {
    getSession().then((s) => setSession(s));
    const { data: { subscription } } = onAuthChange(setSession);
    return () => subscription.unsubscribe();
  }, []);

  return (
    <Routes>
      <Route path="/login" element={session ? <Navigate to="/" replace /> : <Login />} />
      <Route path="/download" element={<Download />} />
      <Route
        path="/"
        element={
          <PrivateRoute session={session}>
            <Layout />
          </PrivateRoute>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="workers" element={<Workers />} />
        <Route path="entries" element={<Entries />} />
        <Route path="evidence" element={<Evidence />} />
      </Route>
    </Routes>
  );
}
