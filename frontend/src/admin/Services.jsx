import { useState } from 'react';
import { api, useApi } from '../api.js';
import { duration, money, parseMoney } from '../format.js';
import Field from '../Field.jsx';
import Dialog from './Dialog.jsx';

export default function Services() {
  const { data: services, error, reload } = useApi('/api/admin/services');
  const [editing, setEditing] = useState(null);
  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!services) return null;

  return (
    <>
      <div className="toolbar">
        <h1>Servizi</h1>
        <button type="button" className="primary" onClick={() => setEditing({ active: true, durationMinutes: 30 })}>Nuovo servizio</button>
      </div>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Servizio</th><th className="num">Durata</th><th className="num">Prezzo</th><th>Online</th><th /></tr></thead>
          <tbody>
            {services.map((s) => (
              <tr key={s.id} className={s.active ? '' : 'muted'}>
                <td><b>{s.name}</b><br /><small>{s.description}</small></td>
                <td className="num">{duration(s.durationMinutes)}</td>
                <td className="num">{money(s.priceCents)}</td>
                <td>{s.active ? 'Prenotabile' : 'Nascosto'}</td>
                <td><button type="button" className="quiet" aria-label={`Modifica ${s.name}`} onClick={() => setEditing(s)}>Modifica</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {editing && <ServiceDialog service={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); reload(); }} />}
    </>
  );
}

function ServiceDialog({ service, onClose, onSaved }) {
  const [error, setError] = useState(null);

  async function submit(event) {
    event.preventDefault();
    const form = Object.fromEntries(new FormData(event.target));
    const priceCents = parseMoney(form.price);
    if (priceCents === null) {
      setError({ message: 'Controlla i campi evidenziati.', fields: { priceCents: 'Scrivi un prezzo, per esempio 22 o 22,50' } });
      return;
    }
    const body = {
      name: form.name, description: form.description, durationMinutes: Number(form.durationMinutes), priceCents,
      active: form.active === 'on',
    };
    try {
      await (service.id ? api.put(`/api/admin/services/${service.id}`, body) : api.post('/api/admin/services', body));
      onSaved();
    } catch (e) {
      setError(e);
    }
  }

  return (
    <Dialog title={service.id ? service.name : 'Nuovo servizio'} onClose={onClose}>
      <form className="form-grid" onSubmit={submit}>
        <Field label="Nome" error={error?.fields?.name}><input name="name" maxLength="80" defaultValue={service.name} /></Field>
        <Field label="Descrizione" error={error?.fields?.description}><input name="description" maxLength="300" defaultValue={service.description} /></Field>
        <Field label="Durata in minuti" error={error?.fields?.durationMinutes}><input name="durationMinutes" type="number" min="5" max="480" step="5" defaultValue={service.durationMinutes} required /></Field>
        <Field label="Prezzo in euro" hint="Vale per le nuove prenotazioni" error={error?.fields?.priceCents}>
          <input name="price" inputMode="decimal" defaultValue={service.id ? (service.priceCents / 100).toFixed(2).replace('.', ',') : ''} />
        </Field>
        <label className="check"><input type="checkbox" name="active" defaultChecked={service.active} /> I clienti possono prenotarlo online</label>
        {error && <p className="alert" role="alert">{error.message}</p>}
        <div className="actions"><button className="primary">Salva servizio</button></div>
      </form>
    </Dialog>
  );
}
