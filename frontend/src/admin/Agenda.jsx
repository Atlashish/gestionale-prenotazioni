import { useEffect, useState } from 'react';
import { useApi } from '../api.js';
import {
  addDays, dayNumber, fromMinutes, isoWeekday, longDate, minutes, money, time, wallClock, weekday, weekOf,
} from '../format.js';
import BookingDialog from './BookingDialog.jsx';
import Icon from '../Icon.jsx';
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
  const [now, setNow] = useState(() => wallClock(salon.timeZone));
  const week = weekOf(date);
  const range = { from: week[0], to: week[6] };
  const { data: allStaff } = useApi('/api/admin/staff');
  const { data: weekBookings, error, reload } = useApi('/api/admin/bookings', range);
  const { data: weekTimeOff } = useApi('/api/admin/time-off', range);

  // Online bookings show up by themselves, and the line of the current time moves on.
  useEffect(() => {
    const timer = setInterval(() => {
      reload();
      setNow(wallClock(salon.timeZone));
    }, REFRESH_MS);
    return () => clearInterval(timer);
  }, [reload, salon.timeZone]);

  if (error) return <p className="alert" role="alert">{error.message}</p>;
  if (!allStaff || !weekBookings || !weekTimeOff) return null;

  const bookings = weekBookings.filter((b) => b.startsAt.startsWith(date));
  const timeOff = weekTimeOff.filter((t) => t.startsAt < `${addDays(date, 1)}T` && t.endsAt > `${date}T00:00:00`);
  const active = bookings.filter((b) => b.status !== 'CANCELLED');
  const cancelled = bookings.filter((b) => b.status === 'CANCELLED');
  const isoDay = isoWeekday(date);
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

  const today = now.slice(0, 10);
  const nowAt = minutes(now);
  const showNow = date === today && nowAt >= start && nowAt <= end;
  const next = date === today && active.find((b) => b.status === 'CONFIRMED' && b.startsAt.slice(0, 16) >= now);
  const attended = active.filter((b) => b.status !== 'NO_SHOW');

  const done = () => { setOpen(null); setCreating(null); reload(); };

  return (
    <>
      <div className="toolbar">
        <h1>{longDate(date)}</h1>
        <button type="button" className="secondary" onClick={() => setDate(today)} disabled={date === today}>Oggi</button>
        <input type="date" aria-label="Vai al giorno" value={date} onChange={(e) => e.target.value && setDate(e.target.value)} />
        <button type="button" className="primary" onClick={() => setCreating({ staffId: staff[0]?.id, date, time: fromMinutes(start) })}>
          Nuova prenotazione
        </button>
      </div>

      <div className="week">
        <button type="button" className="week-step" aria-label="Settimana prima" onClick={() => setDate(addDays(date, -7))}><Icon name="prima" /></button>
        {week.map((day) => {
          const count = weekBookings.filter((b) => b.startsAt.startsWith(day) && b.status !== 'CANCELLED').length;
          return (
            <button type="button" key={day} className={`week-day ${day === today ? 'today' : ''}`} aria-pressed={day === date}
              aria-label={`${longDate(day)}, ${count} appuntamenti`} onClick={() => setDate(day)}>
              <span>{weekday(day)}</span>
              <b>{dayNumber(day)}</b>
              <span className="week-count">{count || '–'}</span>
            </button>
          );
        })}
        <button type="button" className="week-step" aria-label="Settimana dopo" onClick={() => setDate(addDays(date, 7))}><Icon name="dopo" /></button>
      </div>

      {active.length > 0 && (
        <dl className="day-facts">
          <div><dt>Appuntamenti</dt><dd>{active.length}</dd></div>
          <div><dt>Valore della giornata</dt><dd>{money(attended.reduce((sum, b) => sum + b.priceCents, 0))}</dd></div>
          {next && <div><dt>Prossimo</dt><dd>{time(next.startsAt)} {next.customerName} <small>{next.serviceName} con {next.staffName}</small></dd></div>}
        </dl>
      )}

      {closed && active.length === 0 ? (
        <p className="empty">Nessuno è in turno questo giorno. Gli orari si cambiano in «Team e ferie».</p>
      ) : (
        <div className="agenda" style={{ '--columns': staff.length }}>
          <div className="agenda-corner" />
          {staff.map((s) => (
            <div className="agenda-name" key={s.id} style={{ '--staff': s.color }}>
              <span className="avatar" aria-hidden="true">{s.name[0]}</span>
              <b>{s.name}</b>
            </div>
          ))}
          <div className="agenda-hours" style={{ height: top(end) }}>
            {hours.map((h) => <span key={h} style={{ top: top(h) }}>{fromMinutes(h)}</span>)}
            {showNow && <span className="now-label" style={{ top: top(nowAt) }}>{fromMinutes(nowAt)}</span>}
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
              {showNow && <div className="now" style={{ top: top(nowAt) }} />}
              {active.filter((b) => b.staffId === s.id).map((b) => (
                <button type="button" className={`block ${b.status.toLowerCase()}`} key={b.id} onClick={() => setOpen(b)}
                  style={{ top: top(minutes(b.startsAt)), height: length(b) * PX_PER_MINUTE - 2 }}>
                  <span>
                    <span className="block-time">{time(b.startsAt)}</span> <b>{b.customerName}</b>
                    {length(b) > 15 && <span className="block-service">{b.serviceName}{STATUS_NOTE[b.status]}</span>}
                  </span>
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
