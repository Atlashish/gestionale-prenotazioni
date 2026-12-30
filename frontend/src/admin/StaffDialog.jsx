import { useState } from 'react';
import { api } from '../api.js';
import { time } from '../format.js';
import Field from '../Field.jsx';
import Dialog from './Dialog.jsx';

export const WEEKDAYS = ['lunedì', 'martedì', 'mercoledì', 'giovedì', 'venerdì', 'sabato', 'domenica'];

let nextKey = 0;
const withKey = (shift) => ({ ...shift, key: nextKey++ });

export default function StaffDialog({ member, services, account, onClose, onSaved }) {
  const [shifts, setShifts] = useState(() => member.shifts.map((s) => withKey({ ...s, start: time(s.start), end: time(s.end) })));
  // A new person saved without a valid sign-in must be updated, not created twice, on the next try.
  const [savedId, setSavedId] = useState(member.id);
  const [error, setError] = useState(null);

  const change = (key, patch) => setShifts((all) => all.map((s) => (s.key === key ? { ...s, ...patch } : s)));
  const remove = (key) => setShifts((all) => all.filter((s) => s.key !== key));
  const add = (dayOfWeek) => setShifts((all) => {
    const hasMorning = all.some((s) => s.dayOfWeek === dayOfWeek);
    return [...all, withKey({ dayOfWeek, start: hasMorning ? '14:00' : '09:00', end: hasMorning ? '18:00' : '13:00' })];
  });

  async function submit(event) {
    event.preventDefault();
    setError(null);
    const form = new FormData(event.target);
    const body = {
      name: form.get('name'), jobTitle: form.get('jobTitle'), color: form.get('color'), active: form.has('active'),
      serviceIds: form.getAll('serviceIds').map(Number),
      shifts: shifts.map(({ dayOfWeek, start, end }) => ({ dayOfWeek, start: start || null, end: end || null })),
    };
    try {
      const saved = await (savedId ? api.put(`/api/admin/staff/${savedId}`, body) : api.post('/api/admin/staff', body));
      setSavedId(saved.id);
      if (form.get('password') || form.get('email') !== (account?.email ?? '')) {
        await api.put(`/api/admin/staff/${saved.id}/account`, { email: form.get('email'), password: form.get('password') });
      }
      onSaved();
    } catch (e) {
      setError(e);
    }
  }

  return (
    <Dialog title={member.name ?? 'Nuovo collaboratore'} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Nome" error={error?.fields?.name}><input name="name" maxLength="80" defaultValue={member.name} /></Field>
        <Field label="Di cosa si occupa" error={error?.fields?.jobTitle}><input name="jobTitle" maxLength="80" defaultValue={member.jobTitle} /></Field>
        <Field label="Colore in agenda"><input name="color" type="color" defaultValue={member.color} /></Field>
        <label className="check"><input type="checkbox" name="active" defaultChecked={member.active} /> Lavora in salone</label>

        <fieldset className="wide">
          <legend>Servizi</legend>
          <div className="checks">
            {services.map((s) => (
              <label className="check" key={s.id}><input type="checkbox" name="serviceIds" value={s.id} defaultChecked={member.serviceIds.includes(s.id)} /> {s.name}</label>
            ))}
          </div>
        </fieldset>

        <fieldset className="wide">
          <legend>Turni</legend>
          {WEEKDAYS.map((name, i) => (
            <div className="shift-row" key={name}>
              <span>{name}</span>
              <div>
                {shifts.filter((s) => s.dayOfWeek === i + 1).map((s) => (
                  <span className="shift-times" key={s.key}>
                    <input type="time" aria-label={`${name}, inizio`} value={s.start} onChange={(e) => change(s.key, { start: e.target.value })} />
                    <input type="time" aria-label={`${name}, fine`} value={s.end} onChange={(e) => change(s.key, { end: e.target.value })} />
                    <button type="button" className="quiet" aria-label={`Togli turno di ${name}`} onClick={() => remove(s.key)}>Togli</button>
                  </span>
                ))}
                <button type="button" className="quiet" aria-label={`Aggiungi turno di ${name}`} onClick={() => add(i + 1)}>Aggiungi turno</button>
              </div>
            </div>
          ))}
        </fieldset>

        <fieldset className="wide">
          <legend>Accesso alla propria agenda</legend>
          <div className="form-grid">
            <Field label="Email" error={error?.fields?.email}><input name="email" type="email" autoComplete="off" defaultValue={account?.email ?? ''} /></Field>
            <Field label="Nuova password" hint={account ? 'Lascia vuoto per non cambiarla' : 'Almeno 8 caratteri'} error={error?.fields?.password}>
              <input name="password" type="password" autoComplete="new-password" />
            </Field>
          </div>
        </fieldset>
        {error && <p className="alert" role="alert">{error.message}</p>}
        <div className="actions"><button className="primary">Salva collaboratore</button></div>
      </form>
    </Dialog>
  );
}
