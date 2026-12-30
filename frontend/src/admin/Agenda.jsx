import { useEffect, useState } from 'react';
import { useApi } from '../api.js';
import { addDays, fromMinutes, longDate, minutes, time } from '../format.js';
import BookingDialog from './BookingDialog.jsx';
import NewBookingDialog from './NewBookingDialog.jsx';

const PX_PER_MINUTE = 1.5;
const GRID = 15;
const REFRESH_MS = 30_000;

/** Opening span of the day, stretched to include bookings taken outside working hours. */
function daySpan(staff, bookings, isoDay) {
  const shifts = staff.flatMap((s) => s.shifts.filter((shift) => shift.dayOfWeek === isoDay));
  const starts = [...shifts.map((s) => minutes(s.start)), ...bookings.map((b) => minutes(b.startsAt))];
  const ends = [...shifts.map((s) => minutes(s.end)), ...bookings.map((b) => minutes(b.startsAt) + length(b))];
  if (!starts.length) return { start: 9 * 60, end: 19 * 60 };
  return {
    start: Math.floor(Math.min(...starts) / 60) * 60,
    end: Math.min(24 * 60, Math.ceil(Math.max(...ends) / 60) * 60),
  };
}

const length = (b) => (Date.parse(`${b.endsAt}Z`) - Date.parse(`${b.startsAt}Z`)) / 60_000;

export default function Agenda({ salon, user }) {
  const [date, setDate] = useState(salon.today);
  const [open, setOpen] = useState(null);
  const [creating, setCreating] = useState(null);
  const range = { from: date, to: date };
  const { data: allStaff } = useApi('/api/admin/staff');
  const { data: bookings, error, reload } = useApi('/api/admin/bookings', range);
  const { data: timeOff } = useApi('/api/admin/time-off', range);

  // Online bookings show up by themselves.
  useEffect(() => {
    const timer = setInterval(reload, REFRESH_MS);
    return () => clearInterval(timer);
  }, [reload]);

  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!allStaff || !bookings || !timeOff) return null;

  const active = bookings.filter((b) => b.status !== 'CANCELLED');
  const cancelled = bookings.filter((b) => b.status === 'CANCELLED');
  const isoDay = ((new Date(`${date}T00:00:00Z`).getUTCDay() + 6) % 7) + 1;
  const mine = allStaff.filter((s) => user.role === 'ADMIN' || s.id === user.staffId);
  const staff = mine.filter((s) => s.active || active.some((b) => b.staffId === s.id));
  const { start, end } = daySpan(staff, active, isoDay);
  const hours = Array.from({ length: (end - start) / 60 }, (_, i) => start + i * 60);
  const top = (m) => (Math.max(start, Math.min(end, m)) - start) * PX_PER_MINUTE;
  const closed = !staff.some((s) => s.shifts.some((shift) => shift.dayOfWeek === isoDay));

  function absences(member) {
    return timeOff.filter((t) => t.staffId === null || t.staffId === member.id).map((t) => ({
      ...t,
      from: t.startsAt.slice(0, 10) < date ? 0 : minutes(t.startsAt),
      to: t.endsAt.slice(0, 10) > date ? 24 * 60 : minutes(t.endsAt),
    }));
  }

  function clickColumn(event, member) {
    if (event.target !== event.currentTarget) return;
    const y = event.clientY - event.currentTarget.getBoundingClientRect().top;
    const at = start + Math.floor(y / PX_PER_MINUTE / GRID) * GRID;
    setCreating({ staffId: member.id, date, time: fromMinutes(at) });
  }

  const done = () => { setOpen(null); setCreating(null); reload(); };

  return (
    <>
      <div className="toolbar">
        <h1>{longDate(date)}</h1>
        <div className="toolbar-group">
          <button type="button" className="secondary" onClick={() => setDate(addDays(date, -1))}>Giorno prima</button>
          <button type="button" className="secondary" onClick={() => setDate(salon.today)} disabled={date === salon.today}>Oggi</button>
          <button type="button" className="secondary" onClick={() => setDate(addDays(date, 1))}>Giorno dopo</button>
          <input type="date" aria-label="Vai al giorno" value={date} onChange={(e) => e.target.value && setDate(e.target.value)} />
        </div>
        <button type="button" className="primary" onClick={() => setCreating({ staffId: staff[0]?.id, date, time: fromMinutes(start) })}>
          Nuova prenotazione
        </button>
      </div>

      {closed && active.length === 0 ? (
        <p className="empty">Nessuno è in turno questo giorno. Gli orari si cambiano in «Team e ferie».</p>
      ) : (
        <div className="agenda" style={{ '--columns': staff.length }}>
          <div className="agenda-corner" />
          {staff.map((s) => (
            <div className="agenda-name" key={s.id} style={{ '--staff': s.color }}>
              <b>{s.name}</b> {active.filter((b) => b.staffId === s.id).length || 'nessuno'} in agenda
            </div>
          ))}
          <div className="agenda-hours" style={{ height: top(end) }}>
            {hours.map((h) => <span key={h} style={{ top: top(h) }}>{fromMinutes(h)}</span>)}
          </div>
          {staff.map((s) => (
            <div className="agenda-column" key={s.id} style={{ height: top(end), '--staff': s.color, '--hour': `${60 * PX_PER_MINUTE}px` }}
              onClick={(e) => clickColumn(e, s)}>
              {s.shifts.filter((shift) => shift.dayOfWeek === isoDay).map((shift) => (
                <div className="shift" key={shift.start} style={{ top: top(minutes(shift.start)), height: top(minutes(shift.end)) - top(minutes(shift.start)) }} />
              ))}
              {absences(s).map((t) => (
                <div className="absence" key={t.id} style={{ top: top(t.from), height: top(t.to) - top(t.from) }}>
                  {t.reason || (t.staffId ? 'Assente' : 'Chiuso')}
                </div>
              ))}
              {active.filter((b) => b.staffId === s.id).map((b) => (
                <button type="button" className={`block ${b.status.toLowerCase()}`} key={b.id} onClick={() => setOpen(b)}
                  style={{ top: top(minutes(b.startsAt)), height: length(b) * PX_PER_MINUTE - 2 }}>
                  <span className="block-time">{time(b.startsAt)}</span> <b>{b.customerName}</b>
                  {length(b) > 15 && <span className="block-service">{b.serviceName}{STATUS_NOTE[b.status]}</span>}
                </button>
              ))}
            </div>
          ))}
        </div>
      )}

      {cancelled.length > 0 && (
        <p className="cancelled-list">
          Annullate: {cancelled.map((b) => `${b.customerName} (${time(b.startsAt)}, ${b.staffName})`).join('; ')}
        </p>
      )}

      {open && <BookingDialog booking={open} staff={mine.filter((s) => s.active)} onClose={() => setOpen(null)} onChanged={done} />}
      {creating && <NewBookingDialog initial={creating} staff={mine.filter((s) => s.active)} onClose={() => setCreating(null)} onCreated={done} />}
    </>
  );
}

const STATUS_NOTE = { CONFIRMED: '', COMPLETED: ' (fatto)', NO_SHOW: ' (assente)' };
