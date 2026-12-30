import { expect, test } from 'vitest';
import { addDays, byHour, duration, fromMinutes, longDate, minutes, money, parseMoney } from './format.js';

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

test('groups slots by hour', () => {
  const groups = byHour([{ time: '09:00:00' }, { time: '09:15:00' }, { time: '10:00:00' }]);
  expect(groups.map((g) => [g.hour, g.slots.length])).toEqual([['09', 2], ['10', 1]]);
});
