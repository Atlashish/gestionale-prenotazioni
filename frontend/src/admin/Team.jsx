import { useState } from 'react';
import { api, useApi } from '../api.js';
import { addDays, longDate, time } from '../format.js';
import Field from '../Field.jsx';
import StaffDialog, { WEEKDAYS } from './StaffDialog.jsx';

/** "mar–sab 09:00–13:00, 14:00–18:00": days with the same hours read as one line. */
function summary(shifts) {
  const lines = [];
  WEEKDAYS.forEach((name, i) => {
    const hours = shifts.filter((s) => s.dayOfWeek === i + 1).map((s) => `${time(s.start)}–${time(s.end)}`).join(', ');
    if (!hours) return;
    const last = lines.at(-1);
    if (last && last.hours === hours && last.to === i - 1) last.to = i;
    else lines.push({ from: i, to: i, hours });
  });
  const short = (i) => WEEKDAYS[i].slice(0, 3);
  return lines.map((l) => `${l.from === l.to ? short(l.from) : `${short(l.from)}–${short(l.to)}`} ${l.hours}`);
}

export default function Team({ salon }) {
  const { data: staff, error, reload } = useApi('/api/admin/staff');
  const { data: services } = useApi('/api/admin/services');
  const { data: accounts, reload: reloadAccounts } = useApi('/api/admin/accounts');
  const [editing, setEditing] = useState(null);
  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!staff || !services || !accounts) return null;

  return (
    <>
      <div className="toolbar">
        <h1>Team</h1>
        <button type="button" className="primary" onClick={() => setEditing({ color: '#2E7D5B', active: true, serviceIds: [], shifts: [] })}>Nuovo collaboratore</button>
      </div>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Nome</th><th>Orari</th><th>Servizi</th><th>Accesso</th><th /></tr></thead>
          <tbody>
            {staff.map((s) => (
              <tr key={s.id} className={s.active ? '' : 'muted'}>
                <td><span className="swatch" style={{ background: s.color }} /> <b>{s.name}</b><br /><small>{s.active ? s.jobTitle : 'Non attivo'}</small></td>
                <td>{summary(s.shifts).map((line) => <div className="hours" key={line}>{line}</div>)}</td>
                <td>{services.filter((x) => s.serviceIds.includes(x.id)).map((x) => x.name).join(', ')}</td>
                <td>{accounts.find((a) => a.staffId === s.id)?.email ?? 'Nessuno'}</td>
                <td><button type="button" className="quiet" aria-label={`Modifica ${s.name}`} onClick={() => setEditing(s)}>Modifica</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Absences salon={salon} staff={staff.filter((s) => s.active)} />
      {editing && (
        <StaffDialog member={editing} services={services} account={accounts.find((a) => a.staffId === editing.id)}
          onClose={() => setEditing(null)} onSaved={() => { setEditing(null); reload(); reloadAccounts(); }} />
      )}
    </>
  );
}

function Absences({ salon, staff }) {
  const { data: absences, reload } = useApi('/api/admin/time-off', { from: salon.today, to: addDays(salon.today, 365) });
  const [error, setError] = useState(null);

  async function add(event) {
    event.preventDefault();
    setError(null);
    const form = event.target;
    const { staffId, startsAt, endsAt, reason } = Object.fromEntries(new FormData(form));
    try {
      await api.post('/api/admin/time-off', { staffId: Number(staffId) || null, startsAt, endsAt, reason });
      form.reset();
      reload();
    } catch (e) {
      setError(e);
    }
  }

  const remove = (id) => api.delete(`/api/admin/time-off/${id}`).then(reload, setError);

  return (
    <section className="absences">
      <h2>Ferie e chiusure</h2>
      <p>In questi periodi non si può prenotare online. Gli appuntamenti già presi restano in agenda.</p>
      {absences?.length > 0 && (
        <ul>
          {absences.map((t) => (
            <li key={t.id}>
              <span><b>{t.staffName ?? 'Tutto il salone'}</b> da {longDate(t.startsAt)} {time(t.startsAt)} a {longDate(t.endsAt)} {time(t.endsAt)}{t.reason && ` (${t.reason})`}</span>
              <button type="button" className="quiet" onClick={() => remove(t.id)}>Togli</button>
            </li>
          ))}
        </ul>
      )}
      <form className="inline-form" onSubmit={add}>
        <Field label="Chi">
          <select name="staffId"><option value="">Tutto il salone</option>{staff.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select>
        </Field>
        <Field label="Dal"><input type="datetime-local" name="startsAt" required /></Field>
        <Field label="Al"><input type="datetime-local" name="endsAt" required /></Field>
        <Field label="Motivo (facoltativo)"><input name="reason" maxLength="120" /></Field>
        <button className="secondary">Aggiungi</button>
      </form>
      {error && <p className="alert" role="alert">{error.message}</p>}
    </section>
  );
}
