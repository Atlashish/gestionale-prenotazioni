import { useEffect } from 'react';
import { Link } from 'react-router';

/** The blue panel shaped like a comb, with the salon on it, beside the page's content. */
export default function Shell({ salon, title, aside, children }) {
  useEffect(() => {
    if (salon) document.title = `${title} | ${salon.name}`;
  }, [salon, title]);

  return (
    <div className="shell">
      <header className="panel">
        <div className="panel-inner">
          <Link to="/" className="wordmark">{salon?.name ?? ' '}</Link>
          <p className="tagline">{salon?.tagline}</p>
          {aside}
          <address>
            {salon?.address}<br />
            {salon && <a href={`tel:${salon.phone.replaceAll(' ', '')}`}>{salon.phone}</a>}
          </address>
        </div>
      </header>
      <main className="content">{children}</main>
    </div>
  );
}
