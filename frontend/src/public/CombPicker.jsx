import { byHour, time } from '../format.js';

/** One comb per hour, one tooth per quarter: long teeth are free, broken ones are taken.
    Hours with nothing left are skipped. */
export default function CombPicker({ slots, value, onChange }) {
  return (
    <div className="combs" role="radiogroup" aria-label="Orario">
      {byHour(slots).filter((hour) => hour.slots.some((slot) => slot.free)).map(({ hour, slots: quarters }) => (
        <div className="comb" key={hour}>
          <div className="spine" aria-hidden="true">{Number(hour)}</div>
          <div className="teeth">
            {quarters.map((slot) => (slot.free ? (
              <label className="tooth" key={slot.time}>
                <input type="radio" name="slot" value={slot.time} checked={value === slot.time}
                  onChange={() => onChange(slot.time)} aria-label={time(slot.time)} />
                <span aria-hidden="true">{slot.time.slice(3, 5)}</span>
              </label>
            ) : (
              <span className="tooth broken" key={slot.time} title={`${time(slot.time)} non disponibile`} />
            )))}
          </div>
        </div>
      ))}
    </div>
  );
}
