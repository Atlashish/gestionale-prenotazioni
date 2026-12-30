import { expect, test } from 'vitest';
import {
  addDays, byPartOfDay, duration, fromMinutes, longDate, minutes, money, parseMoney, wallClock, weekOf,
} from './format.js';

test('adds days across months and the change to summer time', () => {
  expect(addDays('2026-02-27', 2)).toBe('2026-03-01');
  expect(addDays('2026-03-28', 2)).toBe('2026-03-30');
});

test('writes dates in Italian, whatever the time zone of the visitor', () => {
  expect(longDate('2026-03-05T23:30:00')).toBe('giovedì 5 marzo');
});

test('converts times to minutes and back', () => {
  expect(minutes('2026-03-05T09:45:00')).toBe(585);
  expect(fromMinutes(585)).toBe('09:45');
});

test('reads prices the way people type them', () => {
  expect(parseMoney('12,50')).toBe(1250);
  expect(parseMoney('12.5')).toBe(1250);
  expect(parseMoney(' 40 ')).toBe(4000);
  expect(parseMoney('-3')).toBeNull();
  expect(parseMoney('gratis')).toBeNull();
});

test('writes prices and durations', () => {
  expect(money(2200)).toMatch(/^22\s€$/);
  expect(money(1250)).toMatch(/^12,50\s€$/);
  expect(duration(45)).toBe('45 min');
  expect(duration(90)).toBe('1 ora e 30 min');
});

test('splits slots into morning, afternoon and evening', () => {
  const parts = byPartOfDay([{ time: '09:00:00' }, { time: '12:45:00' }, { time: '18:00:00' }]);
  expect(parts.map((p) => [p.name, p.slots.length])).toEqual([['Mattina', 2], ['Sera', 1]]);
});

test('finds the week from Monday to Sunday, also across years', () => {
  const week = weekOf('2027-01-03');
  expect([week[0], week[6]]).toEqual(['2026-12-28', '2027-01-03']);
});

test("reads the salon's clock from another time zone", () => {
  expect(wallClock('Europe/Rome', new Date('2026-07-01T22:30:00Z'))).toBe('2026-07-02T00:30');
});
