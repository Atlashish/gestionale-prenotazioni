import { useCallback, useEffect, useState } from 'react';
import { Link, Navigate, NavLink, Route, Routes } from 'react-router';
import { api, useApi } from '../api.js';
import Strands from '../public/Strands.jsx';
import './admin.css';
import Agenda from './Agenda.jsx';
import Icon from '../Icon.jsx';
import Login from './Login.jsx';
import Products from './Products.jsx';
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
      <header className="hero">
        <Strands />
        <div className="hero-inner">
          <Link to="/admin" className="wordmark">{salon.name}</Link>
          <p className="tagline">Area di gestione</p>
          <div className="account">
            <span>{user.email}</span>
            <Link to="/">Pagina dei clienti</Link>
            <button type="button" onClick={signOut}>Esci</button>
          </div>
        </div>
      </header>
      <nav className="menu" aria-label="Sezioni">
        <NavLink to="/admin" end><Icon name="agenda" />Agenda</NavLink>
        {isAdmin && <NavLink to="/admin/servizi"><Icon name="servizi" />Servizi</NavLink>}
        {isAdmin && <NavLink to="/admin/prodotti"><Icon name="prodotti" />Prodotti</NavLink>}
        {isAdmin && <NavLink to="/admin/team"><Icon name="team" />Team e ferie</NavLink>}
        {isAdmin && <NavLink to="/admin/incassi"><Icon name="incassi" />Incassi</NavLink>}
      </nav>
      <main className="admin-main">
        <Routes>
          <Route index element={<Agenda salon={salon} user={user} />} />
          {isAdmin && <Route path="servizi" element={<Services />} />}
          {isAdmin && <Route path="prodotti" element={<Products />} />}
          {isAdmin && <Route path="team" element={<Team salon={salon} />} />}
          {isAdmin && <Route path="incassi" element={<Stats salon={salon} />} />}
          <Route path="*" element={<Navigate to="/admin" replace />} />
        </Routes>
      </main>
    </div>
  );
}
