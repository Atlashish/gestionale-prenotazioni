import { StrictMode, lazy, Suspense } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Route, Routes } from 'react-router';
import '@fontsource-variable/mona-sans/wdth.css';
import './styles.css';
import BookingPage from './public/BookingPage.jsx';
import HomePage from './public/HomePage.jsx';
import ManagePage from './public/ManagePage.jsx';
import ProductsPage from './public/ProductsPage.jsx';

const AdminApp = lazy(() => import('./admin/AdminApp.jsx'));

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <Suspense fallback={null}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/prenota" element={<BookingPage />} />
          <Route path="/prodotti" element={<ProductsPage />} />
          <Route path="/prenotazione/:token" element={<ManagePage />} />
          <Route path="/admin/*" element={<AdminApp />} />
          <Route path="*" element={<main className="lost"><h1>Questa pagina non esiste</h1><Link to="/">Torna alla pagina iniziale</Link></main>} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  </StrictMode>,
);
