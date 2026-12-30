import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { api, useApi } from '../api.js';
import { addDays, duration, longDate, money, time } from '../format.js';
import Field from '../Field.jsx';
import DayStrip from './DayStrip.jsx';
import Shell from './Shell.jsx';
import SlotPicker from './SlotPicker.jsx';

const PAGE_SIZE = 14;
const ANYONE = '';

/** Tells the stylesheet where the pointer is, for the soft light on the service under it. */
function followLight(event) {
  const row = event.target.closest('.service');
  if (!row) return;
  const box = row.getBoundingClientRect();
  row.style.setProperty('--x', `${event.clientX - box.left}px`);
  row.style.setProperty('--y', `${event.clientY - box.top}px`);
}

export default function BookingPage() {
  const navigate = useNavigate();
  const { data: salon, error: salonError } = useApi('/api/public/salon');
  const { data: services } = useApi('/api/public/services');
  const { data: staff } = useApi('/api/public/staff');

  const [serviceId, setServiceId] = useState(null);
  const [staffId, setStaffId] = useState(ANYONE);
  const [pageFrom, setPageFrom] = useState(null);
  const [chosenDate, setDate] = useState(null);
  const [slot, setSlot] = useState(null);
  const [customer, setCustomer] = useState({ customerName: '', customerEmail: '', customerPhone: '', notes: '', privacyAccepted: false });
  const [error, setError] = useState(null);
  const [sending, setSending] = useState(false);
  const whoRef = useRef(null);
  const detailsRef = useRef(null);

  const from = pageFrom ?? salon?.today;
  const availability = useApi(serviceId && from ? '/api/public/availability' : null,
    { serviceId, staffId, from, days: PAGE_SIZE });
  const days = availability.data;
  // Until a day is picked by hand, show the first one with room.
  const date = days?.some((day) => day.date === chosenDate) ? chosenDate
    : days?.find((day) => day.slots.some((s) => s.free))?.date;
  const slots = days?.find((day) => day.date === date)?.slots ?? [];
  const slotIsFree = slots.some((s) => s.time === slot && s.free);
  const chosenSlot = slotIsFree ? slot : null;

  const service = services?.find((s) => s.id === serviceId);
  const people = staff?.filter((s) => s.serviceIds.includes(serviceId)) ?? [];
  const person = people.find((s) => String(s.id) === staffId);

  const scrollTo = (ref) => requestAnimationFrame(() => ref.current?.scrollIntoView({ block: 'start' }));

  function chooseService(id) {
    const first = serviceId === null;
    setServiceId(id);
    if (person && !person.serviceIds.includes(id)) setStaffId(ANYONE);
    if (first) scrollTo(whoRef);
  }

  function chooseSlot(value) {
    setSlot(value);
    setError(null);
    if (!chosenSlot) scrollTo(detailsRef);
  }

  const setField = (name) => (event) => {
    const { type, checked, value } = event.target;
    setCustomer((c) => ({ ...c, [name]: type === 'checkbox' ? checked : value }));
    // The complaint about a field goes away as soon as it is touched; the summary with the last one.
    setError((e) => {
      if (!e?.fields?.[name]) return e;
      const { [name]: fixed, ...fields } = e.fields;
      return Object.keys(fields).length ? { ...e, message: e.message, fields } : null;
    });
  };

  async function submit(event) {
    event.preventDefault();
    setSending(true);
    setError(null);
    try {
      const booking = await api.post('/api/public/bookings', {
        serviceId, staffId: staffId ? Number(staffId) : null, startsAt: `${date}T${chosenSlot}`, ...customer,
      });
      navigate(`/prenotazione/${booking.token}`, { state: { justBooked: true } });
    } catch (e) {
      setError(e);
      setSending(false);
      if (e.status === 409) {
        setSlot(null);
        availability.reload();
      }
    }
  }

  // Another person may have taken the slot while the form was being filled in.
  useEffect(() => {
    if (error?.status === 409) document.getElementById('quando')?.scrollIntoView({ block: 'start' });
  }, [error]);

  const summary = (
    <aside className={`summary ${service ? 'started' : ''}`} aria-label="Riepilogo">
      <h2>Il tuo appuntamento</h2>
      <dl aria-live="polite">
        <Row label="Servizio" value={service?.name} />
        <Row label="Con" value={service && (person?.name ?? 'Primo disponibile')} />
        <Row label="Data" value={chosenSlot && longDate(date)} />
        <Row label="Ora" value={chosenSlot && time(chosenSlot)} />
      </dl>
      <p className="summary-total"><span>Da pagare in salone</span><b key={service?.priceCents}>{service ? money(service.priceCents) : '–'}</b></p>
    </aside>
  );

  if (salonError) {
    return <main className="lost"><h1>Prenotazioni non raggiungibili</h1><p>{salonError.message}</p></main>;
  }

  return (
    <Shell salon={salon} title="Prenota" aside={summary}>
      <section aria-labelledby="cosa">
        <h1 id="cosa">Scegli il servizio</h1>
        <div className="services" role="radiogroup" aria-labelledby="cosa" onPointerMove={followLight}>
          {services?.map((s) => (
            <label className="service" key={s.id}>
              <input type="radio" name="service" checked={serviceId === s.id} onChange={() => chooseService(s.id)} />
              <span className="service-name">{s.name}</span>
              <span className="service-price">{money(s.priceCents)}</span>
              <span className="service-text">{s.description}</span>
              <span className="service-time">{duration(s.durationMinutes)}</span>
            </label>
          ))}
        </div>
      </section>

      {service && (
        <section aria-labelledby="chi" ref={whoRef}>
          <h2 id="chi">Scegli il professionista</h2>
          <div className="people" role="radiogroup" aria-labelledby="chi">
            {[{ id: ANYONE, name: 'Primo disponibile', jobTitle: 'Più orari tra cui scegliere' }, ...people].map((p) => (
              <label className="person" key={p.id}>
                <input type="radio" name="staff" checked={staffId === String(p.id)} onChange={() => setStaffId(String(p.id))} />
                <b>{p.name}</b>
                <span>{p.jobTitle}</span>
              </label>
            ))}
          </div>
        </section>
      )}

      {service && (
        <section aria-labelledby="quando">
          <h2 id="quando">Scegli data e ora</h2>
          {error?.status === 409 && <p className="alert" role="alert">{error.message}</p>}
          {availability.error && <p className="alert" role="alert">{availability.error.message}</p>}
          {days && (
            <DayStrip days={days} value={date} onChange={setDate} from={from} pageSize={PAGE_SIZE} today={salon.today}
              lastDay={addDays(salon.today, salon.maxDaysAhead)} onPage={(n) => setPageFrom(addDays(from, n))} />
          )}
          {days && !date && <p className="empty">In questi giorni è tutto pieno. Prova «Dopo» o un’altra persona.</p>}
          {date && (
            <>
              <p className="slots-title">Orari liberi {longDate(date)}</p>
              <SlotPicker slots={slots} value={chosenSlot} onChange={chooseSlot} />
            </>
          )}
        </section>
      )}

      {chosenSlot && (
        <section aria-labelledby="dati" ref={detailsRef}>
          <h2 id="dati">I tuoi dati</h2>
          <form className="details" onSubmit={submit} noValidate>
            <Field label="Nome e cognome" error={error?.fields?.customerName}>
              <input value={customer.customerName} onChange={setField('customerName')} autoComplete="name" />
            </Field>
            <Field label="Email" hint="Ti mandiamo la conferma e un promemoria" error={error?.fields?.customerEmail}>
              <input type="email" value={customer.customerEmail} onChange={setField('customerEmail')} autoComplete="email" />
            </Field>
            <Field label="Telefono" error={error?.fields?.customerPhone}>
              <input type="tel" value={customer.customerPhone} onChange={setField('customerPhone')} autoComplete="tel" />
            </Field>
            <Field label="Note per il salone (facoltative)" error={error?.fields?.notes}>
              <textarea rows="2" maxLength="500" value={customer.notes} onChange={setField('notes')} />
            </Field>
            <div className="consent">
              <label>
                <input type="checkbox" checked={customer.privacyAccepted} onChange={setField('privacyAccepted')} />
                Acconsento all’uso dei miei dati per gestire questa prenotazione
              </label>
              {error?.fields?.privacyAccepted && <p className="field-error">{error.fields.privacyAccepted}</p>}
            </div>
            {error && error.status !== 409 && <p className="alert" role="alert">{error.message}</p>}
            <button className="primary" disabled={sending}>
              {sending ? 'Confermo…' : `Conferma ${longDate(date)} alle ${time(chosenSlot)}`}
            </button>
          </form>
        </section>
      )}
    </Shell>
  );
}

/** The key restarts the reveal whenever the value changes. */
function Row({ label, value }) {
  return (
    <div>
      <dt>{label}</dt>
      <dd key={value ?? ''} className={value ? '' : 'pending'}>{value || 'Da scegliere'}</dd>
    </div>
  );
}
