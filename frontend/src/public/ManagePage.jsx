import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router';
import { api, useApi } from '../api.js';
import { longDate, money, time } from '../format.js';
import Shell from './Shell.jsx';

const HEADINGS = {
  CONFIRMED: 'La tua prenotazione',
  CANCELLED: 'Prenotazione annullata',
  COMPLETED: 'Grazie della visita',
  NO_SHOW: 'Appuntamento mancato',
};

export default function ManagePage() {
  const { token } = useParams();
  const { state } = useLocation();
  const { data: salon } = useApi('/api/public/salon');
  const { data: loaded, error: loadError } = useApi(`/api/public/bookings/${token}`);
  const [updated, setUpdated] = useState(null);
  const [asking, setAsking] = useState(false);
  const [error, setError] = useState(null);
  const booking = updated ?? loaded;

  async function cancel() {
    try {
      setUpdated(await api.post(`/api/public/bookings/${token}/cancel`));
      setAsking(false);
    } catch (e) {
      setError(e.message);
    }
  }

  const justBooked = state?.justBooked && booking?.status === 'CONFIRMED';

  return (
    <Shell salon={salon} title="La tua prenotazione">
      {loadError && (
        <section>
          <h1>Non troviamo questa prenotazione</h1>
          <p>Controlla di aver copiato tutto il link ricevuto via email.</p>
          <Link className="primary" to="/prenota">Prenota un appuntamento</Link>
        </section>
      )}
      {booking && (
        <section className="receipt">
          <h1>{justBooked ? 'Prenotazione confermata' : HEADINGS[booking.status]}</h1>
          <p className={`receipt-when ${booking.status === 'CANCELLED' ? 'struck' : ''}`}>
            {longDate(booking.startsAt)}<br />dalle {time(booking.startsAt)} alle {time(booking.endsAt)}
          </p>
          <p>{booking.serviceName} con {booking.staffName}, {money(booking.priceCents)} da pagare in salone.</p>
          {justBooked && <p>Ti abbiamo scritto un’email con il link a questa pagina: da qui puoi anche annullare.</p>}

          {booking.cancellable && !asking && (
            <button type="button" className="secondary" onClick={() => setAsking(true)}>Annulla la prenotazione</button>
          )}
          {asking && (
            <div className="confirm">
              <p>Vuoi davvero annullare? L’orario tornerà libero per gli altri.</p>
              <button type="button" className="danger" onClick={cancel}>Sì, annulla</button>
              <button type="button" className="secondary" onClick={() => setAsking(false)}>No, la tengo</button>
            </div>
          )}
          {booking.status === 'CONFIRMED' && !booking.cancellable && salon && (
            <p>Mancano meno di {salon.cancelNoticeHours} ore: per cambiare o annullare chiama il {salon.phone}.</p>
          )}
          {booking.status === 'CANCELLED' && <Link className="primary" to="/prenota">Prenota di nuovo</Link>}
          {error && <p className="alert" role="alert">{error}</p>}
        </section>
      )}
    </Shell>
  );
}
