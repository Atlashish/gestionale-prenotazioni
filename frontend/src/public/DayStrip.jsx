import { addDays, dayNumber, longDate, month, weekday } from '../format.js';

const status = (day) => {
  if (!day.slots.length) return 'chiuso';
  return day.slots.some((slot) => slot.free) ? '' : 'pieno';
};

export default function DayStrip({ days, value, onChange, from, pageSize, today, lastDay, onPage }) {
  const months = [...new Set(days.map((day) => month(day.date)))].join(' e ');
  return (
    <div className="day-strip">
      <div className="day-strip-head">
        <p className="month">{months}</p>
        <button type="button" className="quiet" disabled={from <= today} onClick={() => onPage(-pageSize)}>Prima</button>
        <button type="button" className="quiet" disabled={addDays(from, pageSize) > lastDay} onClick={() => onPage(pageSize)}>Dopo</button>
      </div>
      <div className="days" role="radiogroup" aria-label="Giorno">
        {days.map((day) => {
          const note = status(day);
          return (
            <label className="day" key={day.date}>
              <input type="radio" name="day" value={day.date} checked={value === day.date} disabled={Boolean(note)}
                onChange={() => onChange(day.date)} aria-label={`${longDate(day.date)}${note && `, ${note}`}`} />
              <span aria-hidden="true">
                <small>{weekday(day.date)}</small>
                <b>{dayNumber(day.date)}</b>
                <small className="day-note">{note}</small>
              </span>
            </label>
          );
        })}
      </div>
    </div>
  );
}
