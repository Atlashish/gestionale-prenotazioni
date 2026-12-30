import { StrictMode, lazy, Suspense } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Route, Routes } from 'react-router';
import '@fontsource/shrikhand';
import '@fontsource-variable/hanken-grotesk';
import './styles.css';
import BookingPage from './public/BookingPage.jsx';
import ManagePage from './public/ManagePage.jsx';

const AdminApp = lazy(() => import('./admin/AdminApp.jsx'));

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <Suspense fallback={null}>
        <Routes>
          <Route path="/" element={<BookingPage />} />
          <Route path="/prenotazione/:token" element={<ManagePage />} />
          <Route path="/admin/*" element={<AdminApp />} />
          <Route path="*" element={<main className="lost"><h1>Questa pagina non esiste</h1><Link to="/">Prenota un appuntamento</Link></main>} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  </StrictMode>,
);
