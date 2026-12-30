import { useEffect } from 'react';
import { Link } from 'react-router';
import { useApi } from '../api.js';
import Icon from '../Icon.jsx';
import Strands from './Strands.jsx';

export default function HomePage() {
  const { data: salon } = useApi('/api/public/salon');
  useEffect(() => { if (salon) document.title = salon.name; }, [salon]);

  return (
    <div className="home">
      <Strands />
      <header>
        <h1 className="wordmark">{salon?.name ?? ' '}</h1>
        <p className="tagline">{salon?.tagline}</p>
      </header>
      <main className="doors">
        <Link className="door" to="/prenota">
          <Icon name="agenda" />
          <strong>Prenota</strong>
          <span>Scegli servizio, giorno e ora</span>
        </Link>
        <Link className="door" to="/prodotti">
          <Icon name="prodotti" />
          <strong>Prodotti</strong>
          <span>Quelli in vendita in salone</span>
        </Link>
      </main>
      <footer>
        <span>{salon?.address}</span>
        {salon && <a href={`tel:${salon.phone.replaceAll(' ', '')}`}>{salon.phone}</a>}
        <Link to="/admin">Area riservata</Link>
      </footer>
    </div>
  );
}
