import { byPartOfDay, time } from '../format.js';

export default function SlotPicker({ slots, value, onChange }) {
  return (
    <div className="slot-groups" role="radiogroup" aria-label="Orario">
      {byPartOfDay(slots.filter((slot) => slot.free)).map((part) => (
        <div className="slot-group" key={part.name}>
          <h3>{part.name}</h3>
          <div className="slots">
            {part.slots.map((slot) => (
              <label className="slot" key={slot.time}>
                <input type="radio" name="slot" value={slot.time} checked={value === slot.time} onChange={() => onChange(slot.time)} />
                <span>{time(slot.time)}</span>
              </label>
            ))}
          </div>
        </div>
      ))}
    </div>
  );
}
