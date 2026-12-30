import { useState } from 'react';
import { useApi } from '../api.js';
import { addDays, longDate, money, shortDate } from '../format.js';

const PERIODS = [7, 30, 90];

export default function Stats({ salon }) {
  const [period, setPeriod] = useState(30);
  const { data: stats, error } = useApi('/api/admin/stats', { from: addDays(salon.today, 1 - period), to: salon.today });
  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!stats) return null;

  const attended = stats.completed + stats.noShows;
  return (
    <>
      <div className="toolbar">
        <h1>Incassi</h1>
        <div className="segmented" role="group" aria-label="Periodo">
          {PERIODS.map((p) => (
            <button type="button" key={p} aria-pressed={p === period} onClick={() => setPeriod(p)}>{p} giorni</button>
          ))}
        </div>
      </div>
      {stats.completed === 0 ? (
        <p className="empty">Ancora nessun incasso in questo periodo. Contano gli appuntamenti segnati come completati in agenda.</p>
      ) : (
        <>
          <dl className="figures">
            <div className="figure-main"><dt>Incassato</dt><dd>{money(stats.revenueCents)}</dd></div>
            <div><dt>Appuntamenti completati</dt><dd>{stats.completed}</dd></div>
            <div><dt>Spesa media</dt><dd>{money(Math.round(stats.revenueCents / stats.completed / 100) * 100)}</dd></div>
            <div><dt>Clienti non presentati</dt><dd>{stats.noShows} <small>{Math.round((stats.noShows / attended) * 100)}%</small></dd></div>
            <div><dt>Annullamenti</dt><dd>{stats.cancelled}</dd></div>
          </dl>
          <DailyRevenue key={period} days={stats.days} />
          <div className="stats-columns">
            <Ranking title="Per servizio" rows={stats.services} />
            <Ranking title="Per persona" rows={stats.staff} />
          </div>
        </>
      )}
    </>
  );
}

function DailyRevenue({ days }) {
  const [hover, setHover] = useState(null);
  const best = Math.max(...days.map((d) => d.revenueCents));
  // Round the axis up to a tidy number: 1, 2 or 5 times a power of ten.
  const power = 10 ** Math.floor(Math.log10(best / 100));
  const top = [1, 2, 5, 10].map((n) => n * power * 100).find((n) => n >= best);
  const shown = hover === null ? null : days[hover];

  return (
    <section className="chart">
      <h2>Incasso al giorno</h2>
      <p className="chart-readout" aria-live="polite">
        {shown ? <><b>{money(shown.revenueCents)}</b> {longDate(shown.date)}</> : 'Passa sulle barre per vedere il giorno'}
      </p>
      <div className="plot" onMouseLeave={() => setHover(null)}>
        <div className="gridline" style={{ bottom: '100%' }}><span>{money(top)}</span></div>
        <div className="gridline" style={{ bottom: '50%' }}><span>{money(top / 2)}</span></div>
        <div className="bars">
          {days.map((d, i) => (
            <div className={`bar ${hover === i ? 'on' : ''}`} key={d.date} onMouseEnter={() => setHover(i)}>
              <span style={{ height: `${(d.revenueCents / top) * 100}%` }} />
            </div>
          ))}
        </div>
      </div>
      <div className="plot-dates"><span>{shortDate(days[0].date)}</span><span>{shortDate(days.at(-1).date)}</span></div>
      <details>
        <summary>Vedi i numeri in tabella</summary>
        <table>
          <thead><tr><th>Giorno</th><th className="num">Incasso</th></tr></thead>
          <tbody>{days.filter((d) => d.revenueCents).map((d) => <tr key={d.date}><td>{longDate(d.date)}</td><td className="num">{money(d.revenueCents)}</td></tr>)}</tbody>
        </table>
      </details>
    </section>
  );
}

function Ranking({ title, rows }) {
  const best = Math.max(...rows.map((r) => r.revenueCents), 1);
  return (
    <section className="chart">
      <h2>{title}</h2>
      <table className="ranking">
        <thead><tr><th>Nome</th><th className="num">Visite</th><th className="num">Incasso</th></tr></thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.name}>
              <td>{r.name}<span className="hbar" style={{ width: `${(r.revenueCents / best) * 100}%` }} /></td>
              <td className="num">{r.count}</td>
              <td className="num">{money(r.revenueCents)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
