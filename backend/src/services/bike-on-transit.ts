import { BC_UTC_OFFSET_HOURS } from './bc-time';

/*
 * TransLink's rules for bringing a bike aboard, from its rider guide
 * (https://www.translink.ca/rider-guide/bike-and-ride-on-transit/bikes-on-transit, checked 2026-11-29; the page has no
 * "last updated" date):
 * - Buses: front racks take two bikes; "you may have to wait for the next bus if the bike rack is already full."
 * - Expo and Millennium Lines: "Bicycles are allowed at all times ... except westbound trains during weekday rush
 *   hours of 7 a.m. to 9 a.m. and eastbound trains from 4 p.m. to 6 p.m." Two bikes per car.
 * - Canada Line: allowed at all times, one bike per car. SeaBus: at all times, six per sailing at peak times.
 * Only the Expo/Millennium rush-hour rule forbids a bike outright, so it's the only one the Planner enforces; the
 * others limit space, which the app's note about rack space covers. Statutory holidays aren't known here, so a
 * holiday weekday is treated like any other weekday.
 */

const MS_PER_MINUTE = 60_000;
const MINUTES_PER_HOUR = 60;
const MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR;
const MS_PER_DAY = MINUTES_PER_DAY * MS_PER_MINUTE;

export type LineDirection = 'WESTBOUND' | 'EASTBOUND';

/** What a ride says about taking a bike: allowed, banned (and why), or unknown (direction unclear). */
export type BikeAboard = { kind: 'ALLOWED' } | { kind: 'BANNED'; reason: string } | { kind: 'UNSURE' };

/** The parts of a transit ride the rule needs. */
export interface BikeRide {
  name: string; // the line's name, e.g. "Expo Line"
  headsign: string; // where the train is going, e.g. "Waterfront"
  departAt: string | null;
  arriveAt: string | null;
}

// the terminus names a train shows. Toward Waterfront or VCC-Clark is westbound (TransLink's own direction names);
// toward King George, Production Way-University or Lafarge Lake-Douglas is eastbound. A short-turn headsign like
// "Edmonds" matches neither, so its direction is unknown and nothing is filtered.
const WESTBOUND_HEADSIGNS = ['waterfront', 'vcc-clark', 'vcc clark'];
const EASTBOUND_HEADSIGNS = ['king george', 'production way', 'lafarge lake'];

// each window is [start, end) in minutes after midnight, B.C. time, on weekdays
const WESTBOUND_BAN = { window: [7 * MINUTES_PER_HOUR, 9 * MINUTES_PER_HOUR], hours: '7–9 a.m.' } as const;
const EASTBOUND_BAN = { window: [16 * MINUTES_PER_HOUR, 18 * MINUTES_PER_HOUR], hours: '4–6 p.m.' } as const;

/** Whether [lineName] is one of the two SkyTrain lines with rush-hour bike rules. */
export function hasRushHourBikeRule(lineName: string): boolean {
  const name = lineName.toLowerCase();
  return name.includes('expo line') || name.includes('millennium line');
}

/** Which way a train with [headsign] runs, or null when the headsign doesn't say confidently. */
export function headsignDirection(headsign: string): LineDirection | null {
  const sign = headsign.toLowerCase().replace(/^toward\s+/, '').trim();
  const west = WESTBOUND_HEADSIGNS.some((name) => sign.includes(name));
  const east = EASTBOUND_HEADSIGNS.some((name) => sign.includes(name));
  if (west === east) return null; // neither, or (oddly) both
  return west ? 'WESTBOUND' : 'EASTBOUND';
}

// B.C. clock time as minutes since the Unix epoch's local midnight, so day arithmetic is plain integer division
function bcMinutes(ms: number): number {
  return Math.floor((ms + BC_UTC_OFFSET_HOURS * MINUTES_PER_HOUR * MS_PER_MINUTE) / MS_PER_MINUTE);
}

// whether a ride from [startMs] to [endMs] is on board at any point of [window] on a weekday, B.C. time
function overlapsWeekdayWindow(startMs: number, endMs: number, window: readonly [number, number]): boolean {
  const start = bcMinutes(startMs);
  const end = bcMinutes(endMs);
  for (let day = Math.floor(start / MINUTES_PER_DAY); day <= Math.floor(end / MINUTES_PER_DAY); day += 1) {
    // 1970-01-01 was a Thursday, so day 0 is weekday 4 (0 = Sunday)
    const weekday = (day + 4) % 7;
    if (weekday === 0 || weekday === 6) continue;
    const windowStart = day * MINUTES_PER_DAY + window[0];
    const windowEnd = day * MINUTES_PER_DAY + window[1];
    if (start < windowEnd && end > windowStart) return true;
  }
  return false;
}

/**
 * Whether TransLink lets a bike aboard [ride]. Only Expo and Millennium Line trains in their rush-hour direction are
 * banned; when the direction or the times aren't known the answer is UNSURE, and the Planner keeps the route.
 */
export function bikeAboard(ride: BikeRide): BikeAboard {
  if (!hasRushHourBikeRule(ride.name)) return { kind: 'ALLOWED' };
  const direction = headsignDirection(ride.headsign);
  const start = ride.departAt === null ? Number.NaN : Date.parse(ride.departAt);
  const end = ride.arriveAt === null ? start : Date.parse(ride.arriveAt);
  if (direction === null || Number.isNaN(start) || Number.isNaN(end) || end - start > MS_PER_DAY) return { kind: 'UNSURE' };
  const ban = direction === 'WESTBOUND' ? WESTBOUND_BAN : EASTBOUND_BAN;
  if (!overlapsWeekdayWindow(start, end, ban.window)) return { kind: 'ALLOWED' };
  return { kind: 'BANNED', reason: `no bikes on ${ride.name} ${direction.toLowerCase()} trains weekdays ${ban.hours}` };
}

/** The first reason any of [rides] bans a bike, or null when none does. */
export function bikeBanReason(rides: readonly BikeRide[]): string | null {
  for (const ride of rides) {
    const verdict = bikeAboard(ride);
    if (verdict.kind === 'BANNED') return verdict.reason;
  }
  return null;
}
