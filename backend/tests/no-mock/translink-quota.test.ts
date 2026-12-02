import { TranslinkQuotaModel } from '../../src/models/translink-quota.model';
import { bcDay } from '../../src/services/bc-time';
import { DAILY_REQUEST_CAP, reserveTranslinkRequest } from '../../src/services/translink-quota';
import { useTestDatabase } from '../helpers/db';

// The daily TransLink request cap, against the real test database
useTestDatabase();

// how many requests are counted against the B.C. day `at` falls on
async function requestsCountedOn(at: Date): Promise<number> {
  return (await TranslinkQuotaModel.findById(bcDay(at)).lean())?.count ?? 0;
}

beforeEach(() => {
  jest.spyOn(console, 'log').mockImplementation(() => undefined);
  jest.spyOn(console, 'warn').mockImplementation(() => undefined);
});

afterEach(() => {
  jest.restoreAllMocks();
});

describe('reserveTranslinkRequest', () => {
  const NOON = new Date('2026-11-18T20:00:00Z');

  // Input: the cap's worth of requests on one day, then one more, racing in parallel
  // Expected status code: N/A (the quota every live update request goes through, not an endpoint)
  // Expected behavior: exactly DAILY_REQUEST_CAP are allowed, and the count stops there
  // Expected output: 10 of the 15 requests allowed, and a count of DAILY_REQUEST_CAP
  test('allows exactly the cap, even when requests race', async () => {
    await TranslinkQuotaModel.create({ _id: bcDay(NOON), count: DAILY_REQUEST_CAP - 10 });

    const allowed = await Promise.all(Array.from({ length: 15 }, () => reserveTranslinkRequest(NOON)));

    expect(allowed.filter(Boolean)).toHaveLength(10);
    expect(await requestsCountedOn(NOON)).toBe(DAILY_REQUEST_CAP);
  });

  // Input: the first requests of a day, racing, so their upserts collide
  // Expected status code: N/A (the quota every live update request goes through, not an endpoint)
  // Expected behavior: every one is allowed and counted
  // Expected output: all 5 allowed, and a count of 5
  test('counts racing first requests of a day', async () => {
    const allowed = await Promise.all(Array.from({ length: 5 }, () => reserveTranslinkRequest(NOON)));

    expect(allowed).toStrictEqual([true, true, true, true, true]);
    expect(await requestsCountedOn(NOON)).toBe(5);
  });

  // Input: a capped day, then the first moment of the next Pacific day
  // Expected status code: N/A (the quota every live update request goes through, not an endpoint)
  // Expected behavior: the new day starts its own count at 1
  // Expected output: refused just before midnight, allowed at midnight, and a count of 1 for the new day
  test('resets at midnight Pacific', async () => {
    await TranslinkQuotaModel.create({ _id: '2026-11-18', count: DAILY_REQUEST_CAP });

    expect(await reserveTranslinkRequest(new Date('2026-11-19T06:59:00Z'))).toBe(false);
    expect(await reserveTranslinkRequest(new Date('2026-11-19T07:00:00Z'))).toBe(true);
    expect(await requestsCountedOn(new Date('2026-11-19T07:00:00Z'))).toBe(1);
  });
});
