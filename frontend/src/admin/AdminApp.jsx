import { useCallback, useEffect, useState } from 'react';
import { Navigate, NavLink, Route, Routes } from 'react-router';
import { api, useApi } from '../api.js';
import './admin.css';
import Agenda from './Agenda.jsx';
import Login from './Login.jsx';
import Services from './Services.jsx';
import Stats from './Stats.jsx';
import Team from './Team.jsx';

export default function AdminApp() {
  const { data: salon } = useApi('/api/public/salon');
  const [user, setUser] = useState(undefined);

  // undefined = still asking, null = signed out
  const refresh = useCallback(() => api.get('/api/auth/me').then(setUser, () => setUser(null)), []);
  useEffect(() => { refresh(); }, [refresh]);
  useEffect(() => { if (salon) document.title = `Gestione | ${salon.name}`; }, [salon]);

  if (user === undefined || !salon) return null;
  if (!user) return <Login salon={salon} onSignedIn={refresh} />;

  const isAdmin = user.role === 'ADMIN';
  const signOut = () => api.post('/api/auth/logout').finally(() => setUser(null));

  return (
    <div className="admin">
      <header className="admin-bar">
        <span className="wordmark">{salon.name}</span>
        <nav aria-label="Sezioni">
          <NavLink to="/admin" end>Agenda</NavLink>
          {isAdmin && <NavLink to="/admin/servizi">Servizi</NavLink>}
          {isAdmin && <NavLink to="/admin/team">Team e ferie</NavLink>}
          {isAdmin && <NavLink to="/admin/incassi">Incassi</NavLink>}
        </nav>
        <span className="who">{user.email}</span>
        <button type="button" onClick={signOut}>Esci</button>
      </header>
      <main className="admin-main">
        <Routes>
          <Route index element={<Agenda salon={salon} user={user} />} />
          {isAdmin && <Route path="servizi" element={<Services />} />}
          {isAdmin && <Route path="team" element={<Team salon={salon} />} />}
          {isAdmin && <Route path="incassi" element={<Stats salon={salon} />} />}
          <Route path="*" element={<Navigate to="/admin" replace />} />
        </Routes>
      </main>
    </div>
  );
}
