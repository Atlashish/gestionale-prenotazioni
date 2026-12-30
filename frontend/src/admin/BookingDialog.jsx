import { useState } from 'react';
import { api } from '../api.js';
import { duration, longDate, minutes, money, time } from '../format.js';
import Field from '../Field.jsx';
import Dialog from './Dialog.jsx';

const STATUS = { CONFIRMED: 'Confermata', COMPLETED: 'Completata', NO_SHOW: 'Non si è presentato' };

export default function BookingDialog({ booking: b, staff, onClose, onChanged }) {
  const [mode, setMode] = useState(null);
  const [error, setError] = useState(null);

  const run = (action) => async () => {
    setError(null);
    try {
      await action();
      onChanged();
    } catch (e) {
      setError(e.message);
    }
  };
  const setStatus = (status) => run(() => api.put(`/api/admin/bookings/${b.id}/status`, { status }));

  function move(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    run(() => api.put(`/api/admin/bookings/${b.id}/time`, {
      staffId: Number(form.get('staffId')), startsAt: `${form.get('date')}T${form.get('time')}`,
    }))();
  }

  return (
    <Dialog title={b.customerName} onClose={onClose}>
      <dl className="facts">
        <div><dt>Quando</dt><dd>{longDate(b.startsAt)}, {time(b.startsAt)}–{time(b.endsAt)}</dd></div>
        <div><dt>Servizio</dt><dd>{b.serviceName} con {b.staffName}, {money(b.priceCents)}</dd></div>
        <div><dt>Telefono</dt><dd><a href={`tel:${b.customerPhone.replaceAll(' ', '')}`}>{b.customerPhone}</a></dd></div>
        {b.customerEmail && <div><dt>Email</dt><dd><a href={`mailto:${b.customerEmail}`}>{b.customerEmail}</a></dd></div>}
        {b.notes && <div><dt>Note</dt><dd>{b.notes}</dd></div>}
        <div><dt>Stato</dt><dd>{STATUS[b.status]}</dd></div>
      </dl>
      {error && <p className="alert" role="alert">{error}</p>}

      {!mode && (
        <div className="actions">
          {b.status !== 'COMPLETED' && <button type="button" className="primary" onClick={setStatus('COMPLETED')}>Segna completata</button>}
          {b.status !== 'NO_SHOW' && <button type="button" className="secondary" onClick={setStatus('NO_SHOW')}>Non si è presentato</button>}
          {b.status !== 'CONFIRMED' && <button type="button" className="secondary" onClick={setStatus('CONFIRMED')}>Riporta a confermata</button>}
          {b.status === 'CONFIRMED' && <button type="button" className="secondary" onClick={() => setMode('move')}>Sposta</button>}
          {b.status === 'CONFIRMED' && <button type="button" className="secondary" onClick={() => setMode('cancel')}>Annulla prenotazione</button>}
        </div>
      )}
      {mode === 'cancel' && (
        <div className="confirm">
          <p>Annullare la prenotazione? {b.customerEmail ? 'Il cliente riceverà un’email.' : 'Il cliente non ha lasciato un’email: avvisalo per telefono.'}</p>
          <button type="button" className="danger" onClick={setStatus('CANCELLED')}>Sì, annulla</button>
          <button type="button" className="secondary" onClick={() => setMode(null)}>Indietro</button>
        </div>
      )}
      {mode === 'move' && (
        <form className="form-grid" onSubmit={move}>
          <Field label="Giorno"><input type="date" name="date" defaultValue={b.startsAt.slice(0, 10)} required /></Field>
          <Field label="Ora" hint={`Dura ${duration(minutes(b.endsAt) - minutes(b.startsAt))}`}><input type="time" name="time" step="300" defaultValue={time(b.startsAt)} required /></Field>
          <Field label="Con">
            <select name="staffId" defaultValue={b.staffId}>{staff.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select>
          </Field>
          <div className="actions">
            <button className="primary">Sposta</button>
            <button type="button" className="secondary" onClick={() => setMode(null)}>Indietro</button>
          </div>
        </form>
      )}
    </Dialog>
  );
}
