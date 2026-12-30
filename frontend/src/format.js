// Dates travel as plain "2026-03-05" and "2026-03-05T10:00:00" strings in the salon's own time.
// They are only turned into Date objects in UTC, so the visitor's time zone never shifts them.
const asDate = (iso) => new Date(`${iso.slice(0, 10)}T00:00:00Z`);
const format = (options) => new Intl.DateTimeFormat('it-IT', { timeZone: 'UTC', ...options });

const LONG = format({ weekday: 'long', day: 'numeric', month: 'long' });
const SHORT = format({ day: 'numeric', month: 'short' });
const WEEKDAY = format({ weekday: 'short' });
const MONTH = format({ month: 'long' });

export const longDate = (iso) => LONG.format(asDate(iso));
export const shortDate = (iso) => SHORT.format(asDate(iso));
export const weekday = (iso) => WEEKDAY.format(asDate(iso));
export const month = (iso) => MONTH.format(asDate(iso));
export const dayNumber = (iso) => Number(iso.slice(8, 10));
export const time = (iso) => (iso.includes('T') ? iso.slice(11, 16) : iso.slice(0, 5));

export function addDays(iso, days) {
  const date = asDate(iso);
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
}

/** Minutes since midnight, from "10:15" or a full timestamp. */
export function minutes(iso) {
  const [h, m] = time(iso).split(':').map(Number);
  return h * 60 + m;
}

export const fromMinutes = (total) =>
  `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`;

export function duration(total) {
  if (total < 60) return `${total} min`;
  const rest = total % 60;
  const hours = Math.floor(total / 60);
  return `${hours} ${hours === 1 ? 'ora' : 'ore'}${rest ? ` e ${rest} min` : ''}`;
}

export function money(cents) {
  return new Intl.NumberFormat('it-IT', {
    style: 'currency', currency: 'EUR', minimumFractionDigits: cents % 100 ? 2 : 0, useGrouping: 'always',
  }).format(cents / 100);
}

/** "12,50" as typed by a person → 1250; null when it is not a price. */
export function parseMoney(text) {
  const match = String(text).trim().match(/^(\d{1,6})(?:[.,](\d{1,2}))?$/);
  return match ? Number(match[1]) * 100 + Number((match[2] ?? '').padEnd(2, '0')) : null;
}

/** Slots of one day split the way people think of it; empty parts are left out. */
export function byPartOfDay(slots) {
  const parts = [
    { name: 'Mattina', until: 13 * 60 },
    { name: 'Pomeriggio', until: 18 * 60 },
    { name: 'Sera', until: 24 * 60 },
  ].map((part) => ({ ...part, slots: [] }));
  for (const slot of slots) parts.find((part) => minutes(slot.time) < part.until).slots.push(slot);
  return parts.filter((part) => part.slots.length);
}

/** ISO weekday, 1 = Monday. */
export const isoWeekday = (iso) => ((asDate(iso).getUTCDay() + 6) % 7) + 1;

/** The seven days, Monday first, of the week a day belongs to. */
export function weekOf(iso) {
  const monday = addDays(iso, 1 - isoWeekday(iso));
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i));
}

/** Date and time on the salon's wall clock, wherever the browser is: "2026-03-05T10:15". */
export function wallClock(timeZone, instant = new Date()) {
  return new Intl.DateTimeFormat('sv-SE', { timeZone, dateStyle: 'short', timeStyle: 'short' }).format(instant).replace(' ', 'T');
}

export const CATEGORIES = { CAPELLI: 'Capelli', BARBA: 'Barba', STYLING: 'Styling' };
