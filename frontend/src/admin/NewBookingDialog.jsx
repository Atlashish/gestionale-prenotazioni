import { useState } from 'react';
import { api, useApi } from '../api.js';
import { duration, money } from '../format.js';
import Field from '../Field.jsx';
import Dialog from './Dialog.jsx';

export default function NewBookingDialog({ initial, staff, onClose, onCreated }) {
  const { data: services } = useApi('/api/admin/services');
  const [staffId, setStaffId] = useState(String(initial.staffId ?? staff[0]?.id ?? ''));
  const [error, setError] = useState(null);
  const member = staff.find((s) => String(s.id) === staffId);
  const offered = services?.filter((s) => s.active && member?.serviceIds.includes(s.id)) ?? [];

  async function submit(event) {
    event.preventDefault();
    setError(null);
    const form = Object.fromEntries(new FormData(event.target));
    try {
      await api.post('/api/admin/bookings', {
        serviceId: Number(form.serviceId) || null,
        staffId: Number(form.staffId),
        startsAt: `${form.date}T${form.time}`,
        customerName: form.customerName,
        customerPhone: form.customerPhone,
        customerEmail: form.customerEmail || null,
        notes: form.notes,
      });
      onCreated();
    } catch (e) {
      setError(e);
    }
  }

  return (
    <Dialog title="Nuova prenotazione" onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Con">
          <select name="staffId" value={staffId} onChange={(e) => setStaffId(e.target.value)}>
            {staff.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
          </select>
        </Field>
        <Field label="Servizio" error={error?.fields?.serviceId}>
          <select name="serviceId">
            {offered.map((s) => <option key={s.id} value={s.id}>{s.name}, {duration(s.durationMinutes)}, {money(s.priceCents)}</option>)}
          </select>
        </Field>
        <Field label="Giorno"><input type="date" name="date" defaultValue={initial.date} required /></Field>
        <Field label="Ora"><input type="time" name="time" step="300" defaultValue={initial.time} required /></Field>
        <Field label="Nome del cliente" error={error?.fields?.customerName}><input name="customerName" autoComplete="off" /></Field>
        <Field label="Telefono" error={error?.fields?.customerPhone}><input name="customerPhone" type="tel" autoComplete="off" /></Field>
        <Field label="Email (facoltativa)" hint="Serve per conferma e promemoria" error={error?.fields?.customerEmail}><input name="customerEmail" type="email" autoComplete="off" /></Field>
        <Field label="Note (facoltative)"><input name="notes" maxLength="500" /></Field>
        {error && <p className="alert" role="alert">{error.message}</p>}
        <div className="actions"><button className="primary">Salva prenotazione</button></div>
      </form>
    </Dialog>
  );
}
