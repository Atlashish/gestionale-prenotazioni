import { useEffect } from 'react';
import { Link, NavLink } from 'react-router';
import Strands from './Strands.jsx';

/** The salon's header, the page's content and, when there is one, the summary that follows along. */
export default function Shell({ salon, title, aside, children }) {
  useEffect(() => {
    if (salon) document.title = `${title} | ${salon.name}`;
  }, [salon, title]);

  return (
    <div className="page">
      <header className="hero">
        <Strands />
        <nav className="hero-nav" aria-label="Pagine">
          <NavLink to="/prenota">Prenota</NavLink>
          <NavLink to="/prodotti">Prodotti</NavLink>
        </nav>
        <div className="hero-inner">
          <Link to="/" className="wordmark">{salon?.name ?? ' '}</Link>
          <p className="tagline">{salon?.tagline}</p>
          <address>
            <span>{salon?.address}</span>
            {salon && <a href={`tel:${salon.phone.replaceAll(' ', '')}`}>{salon.phone}</a>}
          </address>
        </div>
      </header>
      <div className={aside ? 'layout with-aside' : 'layout'}>
        <main className="content">{children}</main>
        {aside}
      </div>
      <footer className="footer"><Link to="/admin">Area riservata</Link></footer>
    </div>
  );
}
