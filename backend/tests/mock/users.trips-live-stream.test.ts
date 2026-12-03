import { createApp } from '../../src/app';
import { TranslinkQuotaModel } from '../../src/models/translink-quota.model';
import { TripModel } from '../../src/models/trip.model';
import { liveFeeds } from '../../src/services/live-feeds';
import { DAILY_REQUEST_CAP } from '../../src/services/translink-quota';
import { bcDay } from '../../src/services/bc-time';
import { createSignedInUser } from '../helpers/auth';
import { useTestDatabase, failingQuery } from '../helpers/db';
import { FakeClock } from '../helpers/fake-clock';
import { feedBytes } from '../helpers/gtfs-rt';
import {
  bus99Feed, busThenWalkLegs, createLiveTrip, detourFeed, fakeTranslink, FAKE_TRANSLINK_KEY, type FakeAnswer,
} from '../helpers/live';
import { firstLiveUpdate, listen, openLiveStream, type TestServer } from '../helpers/live-stream';
import { STREAM_CHECK_MS, STREAM_HEARTBEAT_CHECKS } from '../../src/controllers/trips.controller';
import { fetchTranslinkFeed } from '../../src/services/translink-api';

// Interface: GET /api/users/me/trips/:id/live/stream, with TransLink faked by mocking fetch
useTestDatabase();

const DELAY = 180;

let logged: string[];
let server: TestServer;

beforeEach(async () => {
  server = await listen(createApp());
  process.env.TRANSLINK_API_KEY = FAKE_TRANSLINK_KEY;
  logged = [];
  for (const level of ['log', 'warn', 'error'] as const) {
    jest.spyOn(console, level).mockImplementation((...args: unknown[]) => {
      logged.push(args.map((arg) => arg instanceof Error ? `${arg.message} ${arg.stack ?? ''}` : String(arg)).join(' '));
    });
  }
});

afterEach(async () => {
  await server.close();
  liveFeeds.useDeps(); // back to the real clock, and stops any polling
  jest.restoreAllMocks();
  process.env.TRANSLINK_API_KEY = '';
});

/** A signed-in user with an active trip that boards the 99 in 10 minutes, then walks. */
async function activeBusTrip() {
  const { user, token } = await createSignedInUser();
  const departAt = new Date(Date.now() + 10 * 60_000);
  const trip = await createLiveTrip(user._id, busThenWalkLegs(departAt));
  return { token, departAt, tripId: trip._id.toHexString() };
}

/** Fake TransLink answering with the 99 running late and a detour, unless a feed's answer is overridden. */
function translink(departAt: Date, overrides: { tripUpdates?: () => FakeAnswer; alerts?: () => FakeAnswer } = {}) {
  const now = () => Math.floor(Date.now() / 1000);
  return fakeTranslink((kind) => {
    const override = kind === 'tripUpdates' ? overrides.tripUpdates : overrides.alerts;
    if (override !== undefined) return override();
    return kind === 'tripUpdates' ? bus99Feed(now(), departAt, DELAY) : detourFeed(now(), now() + 7200);
  });
}

// the first event of a stream, as the app's first connection gets it, or the error response
const getLive = (tripId: string, token: string, query = '') => firstLiveUpdate(server, tripId, token, query);

describe('Mocked: GET /api/users/me/trips/:id/live/stream, the first event', () => {
  // Mocked behavior: TransLink sends a trip updates feed with the planned 99 run 3 minutes late (by trip_id only)
  //                  and an alerts feed with a detour on the 99 and one on another route
  // Input: the active trip, on its first leg
  // Expected status code: 200
  // Expected behavior: both feeds are fetched once, with the key; the leg's times are the run's
  // Expected output: live, the bus leg matched 180 s late, and only the 99's detour with its text tidied and end
  //                  time: not the other route's, nor the network-wide notice for all buses
  test('returns live times and alerts for the active trip', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token);

    expect(res.status).toBe(200);
    expect(fetchSpy).toHaveBeenCalledTimes(2);
    expect(fetchSpy.mock.calls.map(([url]) => String(url))).toEqual(expect.arrayContaining([
      `https://gtfsapi.translink.ca/v3/gtfsrealtime?apikey=${FAKE_TRANSLINK_KEY}`,
      `https://gtfsapi.translink.ca/v3/gtfsalerts?apikey=${FAKE_TRANSLINK_KEY}`,
    ]));
    const body = res.body as { live: boolean; updatedAt: string; legs: unknown[]; alerts: { activeUntil: string }[] };
    expect(body.live).toBe(true);
    expect(Math.abs(Date.parse(body.updatedAt) - Date.now())).toBeLessThan(5000);
    expect(body.legs).toStrictEqual([{
      legIndex: 0,
      matched: true,
      departAt: new Date(Math.floor(departAt.getTime() / 1000) * 1000 + DELAY * 1000).toISOString(),
      arriveAt: new Date(Math.floor(departAt.getTime() / 1000) * 1000 + (2100 + DELAY) * 1000).toISOString(),
      delaySeconds: DELAY,
      cancelled: false,
    }]);
    expect(body.alerts).toStrictEqual([{
      id: 'detour-99',
      header: '99 detour at Main St',
      description: 'Regular route, then Main St.\n\nNo stops missed.',
      effect: 'DETOUR',
      legIndexes: [0],
      activeUntil: expect.any(String) as unknown,
    }]);
    expect(Date.parse(body.alerts[0]?.activeUntil ?? '') - Date.now()).toBeGreaterThan(7000_000);
  });

  // Mocked behavior: TransLink's trip updates feed has the planned 99 run cancelled
  // Input: the active trip
  // Expected status code: 200
  // Expected behavior: the run is found by trip_id, and its cancellation is passed on
  // Expected output: live, the bus leg matched and cancelled at its scheduled times with no delay, the detour shown
  test('marks a leg whose run TransLink cancelled', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    translink(departAt, { tripUpdates: () => bus99Feed(Math.floor(Date.now() / 1000), departAt, DELAY, true) });

    const res = await getLive(tripId, token);

    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      live: true,
      legs: [{ legIndex: 0, matched: true, cancelled: true, departAt: departAt.toISOString(), delaySeconds: null }],
      alerts: [{ id: 'detour-99' }],
    });
  });

  // Mocked behavior: TransLink as above
  // Input: the same trip's stream opened twice in a row
  // Expected status code: 200 both times
  // Expected behavior: the second stream is answered from the poller's copy, with no new TransLink request
  // Expected output: the same live times
  test('answers a reconnect from the poller without asking TransLink again', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    const fetchSpy = translink(departAt);

    const first = await getLive(tripId, token);
    const second = await getLive(tripId, token);

    expect(second.status).toBe(200);
    expect(fetchSpy).toHaveBeenCalledTimes(2);
    expect(second.body).toStrictEqual(first.body);
  });

  // Mocked behavior: TransLink as above
  // Input: the trip on leg 1, the walk after the bus
  // Expected status code: 200
  // Expected behavior: only the alerts feed is fetched, since no transit leg is left
  // Expected output: live, with no legs and no alerts
  test('polls only alerts once no transit leg is left', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token, '?fromLeg=1');

    expect(res.status).toBe(200);
    expect(fetchSpy).toHaveBeenCalledTimes(1);
    expect(String(fetchSpy.mock.calls[0]?.[0])).toContain('/v3/gtfsalerts?');
    expect(res.body).toMatchObject({ live: true, legs: [], alerts: [] });
  });

  // Mocked behavior: TransLink refuses the trip updates feed with 429, then 403; alerts work
  // Input: the active trip, then the same trip again, for each refusal
  // Expected status code: 200
  // Expected behavior: the refused feed isn't asked for again during the back-off
  // Expected output: not live, the leg at its scheduled times, the detour still shown
  test.each([429, 403])('falls back to scheduled times when TransLink refuses with %i', async (status) => {
    const { token, departAt, tripId } = await activeBusTrip();
    const fetchSpy = translink(departAt, { tripUpdates: () => status });

    const res = await getLive(tripId, token);
    await getLive(tripId, token);

    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      live: false,
      updatedAt: null,
      legs: [{ legIndex: 0, matched: false, departAt: departAt.toISOString(), delaySeconds: null, cancelled: false }],
      alerts: [{ id: 'detour-99' }],
    });
    expect(fetchSpy.mock.calls.filter(([url]) => String(url).includes('gtfsrealtime'))).toHaveLength(1);
    expect(logged.join('\n')).toContain(`HTTP ${status}`);
  });

  // Mocked behavior: TransLink's trip updates fail with HTTP 500, a network error whose message holds the URL with
  //                  the key, an HTML page sent as 200, and a feed made 5 minutes ago
  // Input: the active trip, once per failure
  // Expected status code: 200
  // Expected behavior: each is logged with the key removed
  // Expected output: not live, the leg at its scheduled times
  test.each([
    ['an HTTP error', () => 500],
    ['a network error', () => new TypeError(`fetch failed for https://gtfsapi.translink.ca/v3/gtfsrealtime?apikey=${FAKE_TRANSLINK_KEY}`, { cause: new Error(`connect ECONNREFUSED (${FAKE_TRANSLINK_KEY})`) })],
    ['an undecodable body', () => new Uint8Array(Buffer.from('<html><body>Service unavailable</body></html>'))],
    ['a stale feed', () => feedBytes(Math.floor(Date.now() / 1000) - 300, [])],
  ] as [string, () => FakeAnswer][])('says not live for %s', async (_name, answer) => {
    const { token, departAt, tripId } = await activeBusTrip();
    translink(departAt, { tripUpdates: answer });

    const res = await getLive(tripId, token);

    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({ live: false, updatedAt: null, legs: [{ legIndex: 0, matched: false }] });
  });

  // Mocked behavior: TransLink works, but today's count is already at the daily cap
  // Input: the active trip
  // Expected status code: 200
  // Expected behavior: TransLink isn't asked, and the count stays at the cap
  // Expected output: not live, no alerts
  test('stops at the daily cap', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    await TranslinkQuotaModel.create({ _id: bcDay(new Date()), count: DAILY_REQUEST_CAP });
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token);

    expect(res.body).toMatchObject({ live: false, legs: [{ matched: false }], alerts: [] });
    expect(fetchSpy).not.toHaveBeenCalled();
    expect((await TranslinkQuotaModel.findById(bcDay(new Date())).lean())?.count).toBe(DAILY_REQUEST_CAP);
  });

  // Mocked behavior: TransLink works; the request count is one under the cap
  // Input: the active trip, which needs both feeds
  // Expected status code: 200
  // Expected behavior: only one feed is fetched, the count reaches the cap, and the cap is logged
  // Expected output: not live
  test('spends the last request and logs the cap', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    await TranslinkQuotaModel.create({ _id: bcDay(new Date()), count: DAILY_REQUEST_CAP - 1 });
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token);

    expect(res.body).toMatchObject({ live: false });
    expect(fetchSpy).toHaveBeenCalledTimes(1);
    expect((await TranslinkQuotaModel.findById(bcDay(new Date())).lean())?.count).toBe(DAILY_REQUEST_CAP);
    expect(logged.join('\n')).toContain(`${DAILY_REQUEST_CAP}/${DAILY_REQUEST_CAP}, the cap`);
  });

  // Mocked behavior: counting the request in the database fails
  // Input: the active trip
  // Expected status code: 200
  // Expected behavior: TransLink isn't asked, since the cap can't be checked, and the error is logged
  // Expected output: not live
  test('does not ask TransLink when the quota cannot be checked', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    jest.spyOn(TranslinkQuotaModel, 'findOneAndUpdate').mockRejectedValue(new Error('Simulated database error'));
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token);

    expect(res.body).toMatchObject({ live: false });
    expect(fetchSpy).not.toHaveBeenCalled();
    expect(logged.join('\n')).toContain('Simulated database error');
  });

  // Mocked behavior: no TRANSLINK_API_KEY is set
  // Input: the active trip
  // Expected status code: 200
  // Expected behavior: TransLink isn't asked
  // Expected output: not live, with scheduled times
  test('says not live without an API key', async () => {
    const { token, departAt, tripId } = await activeBusTrip();
    process.env.TRANSLINK_API_KEY = '  ';
    const fetchSpy = translink(departAt);

    const res = await getLive(tripId, token);

    expect(res.body).toMatchObject({ live: false, legs: [{ matched: false }] });
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  // Mocked behavior: loading the trip fails
  // Input: the active trip
  // Expected status code: 500
  // Expected behavior: the error handler answers
  // Expected output: { error: 'Internal Server Error' }
  test('returns 500 when the trip cannot be loaded', async () => {
    const { token, tripId } = await activeBusTrip();
    jest.spyOn(TripModel, 'findOne').mockReturnValueOnce(failingQuery());

    const res = await getLive(tripId, token);

    expect(res.status).toBe(500);
    expect(res.body).toStrictEqual({ error: 'Internal Server Error' });
  });

  // Mocked behavior: every failure above, one after another, each logged
  // Input: the active trip, once per failure
  // Expected status code: 200
  // Expected behavior: the key appears in no log line and no response, and logged URLs say apikey=REDACTED
  // Expected output: n/a
  test('never logs or returns the API key', async () => {
    const answers: FakeAnswer[] = [
      429, 500, new TypeError(`fetch failed: ${FAKE_TRANSLINK_KEY}`), new Uint8Array([0x0a, 0xff]),
    ];
    const bodies: string[] = [];
    for (const answer of answers) {
      const { token, departAt, tripId } = await activeBusTrip();
      liveFeeds.reset();
      jest.spyOn(globalThis, 'fetch').mockRestore();
      translink(departAt, { tripUpdates: () => answer, alerts: () => answer });
      bodies.push(JSON.stringify((await getLive(tripId, token)).body));
    }

    expect(logged.length).toBeGreaterThan(4);
    expect(logged.some((line) => line.includes('apikey=REDACTED'))).toBe(true);
    for (const text of [...logged, ...bodies]) expect(text).not.toContain(FAKE_TRANSLINK_KEY);
  });
});

describe('Mocked: GET /api/users/me/trips/:id/live/stream, pushing updates', () => {
  let clock: FakeClock;
  let delay: number;

  beforeEach(() => {
    clock = new FakeClock();
    liveFeeds.useDeps(clock.deps(fetchTranslinkFeed)); // the poller and the stream's checks run on the fake clock
    delay = DELAY;
  });

  /** An active 99 trip on the fake clock, TransLink answering with the current `delay`, and its stream open. */
  async function openBusStream() {
    const { user, token } = await createSignedInUser();
    const departAt = new Date(clock.time + 10 * 60_000);
    const trip = await createLiveTrip(user._id, busThenWalkLegs(departAt));
    const seconds = () => Math.floor(clock.time / 1000);
    const detourEnds = seconds() + 7200; // fixed, as a real alert's end is
    const fetchSpy = fakeTranslink((kind) => kind === 'tripUpdates' ? bus99Feed(seconds(), departAt, delay) : detourFeed(seconds(), detourEnds));
    const stream = await openLiveStream(server, trip._id.toHexString(), token);
    await stream.waitForEvents(1);
    return { stream, fetchSpy, tripId: trip._id };
  }

  const delayOf = (event: unknown) => (event as { legs: { delaySeconds: number | null }[] }).legs[0]?.delaySeconds;

  // Mocked behavior: TransLink sends the 99 running 180 s late and a detour
  // Input: the active trip's stream, on its first leg
  // Expected status code: 200
  // Expected behavior: the response is an event stream, not cached, and the first update comes at once
  // Expected output: one data event, live, with the 180 s delay
  test('sends the current update as soon as the stream opens', async () => {
    const { stream } = await openBusStream();

    expect(stream.status).toBe(200);
    expect(stream.contentType).toMatch(/^text\/event-stream/);
    expect(stream.events).toHaveLength(1);
    expect(stream.events[0]).toMatchObject({ live: true, legs: [{ delaySeconds: DELAY }], alerts: [{ id: 'detour-99' }] });
    stream.close();
  });

  // Mocked behavior: TransLink's 99 goes from 180 s to 300 s late after the stream opens
  // Input: the open stream, with 35 s passing (the poller's next fetch, then the stream's next check)
  // Expected status code: 200
  // Expected behavior: the backend polls TransLink, and the stream pushes the change without being asked
  // Expected output: a second event with the 300 s delay
  test('pushes a new event when the update changes', async () => {
    const { stream } = await openBusStream();
    delay = 300;

    await clock.advance(30_000 + STREAM_CHECK_MS);

    expect(await stream.waitForEvents(2)).toBe(true);
    expect(delayOf(stream.events[1])).toBe(300);
    stream.close();
  });

  // Mocked behavior: TransLink keeps sending the same feeds
  // Input: the open stream, with 60 s passing
  // Expected status code: 200
  // Expected behavior: every check finds the same update (only updatedAt moves, which the app doesn't show), so nothing
  //                    is sent but the heartbeat
  // Expected output: still one data event, and a `: ping` comment every 20 s (3)
  test('sends nothing but heartbeats while the update is unchanged', async () => {
    const { stream } = await openBusStream();

    await clock.advance(60_000);
    await stream.waitForEvents(2, 200); // gives any event time to arrive; none should

    expect(stream.events).toHaveLength(1);
    expect(stream.pings).toBe(60_000 / (STREAM_CHECK_MS * STREAM_HEARTBEAT_CHECKS));
    expect(stream.ended()).toBe(false);
    stream.close();
  });

  // Mocked behavior: TransLink as above
  // Input: the open stream, then the app disconnects (leaving Navigation)
  // Expected status code: 200
  // Expected behavior: the stream's timer is cleared at once, and with no stream asking, the poller stops polling
  //                    TransLink within its 2-minute demand window
  // Expected output: no timers left, and no TransLink request after the window
  test('cleans up when the app disconnects', async () => {
    const { stream, fetchSpy } = await openBusStream();
    expect(clock.pending).toBe(2); // the poller's and the stream's

    stream.close();
    const deadline = Date.now() + 5000;
    while (clock.pending > 1 && Date.now() < deadline) await new Promise((resolve) => setTimeout(resolve, 10));
    expect(clock.pending).toBe(1); // only the poller's

    await clock.advance(3 * 60_000);
    const fetches = fetchSpy.mock.calls.length;
    await clock.advance(5 * 60_000);
    expect(fetchSpy.mock.calls.length).toBe(fetches);
    expect(clock.pending).toBe(0);
  });

  // Mocked behavior: TransLink as above; the trip is completed on another device while the stream is open
  // Input: the open stream, with 20 s passing (the next heartbeat)
  // Expected status code: 200
  // Expected behavior: the heartbeat's check finds the trip isn't active and ends the stream
  // Expected output: the stream ends, with no more events
  test('ends the stream when the trip stops being active', async () => {
    const { stream, tripId } = await openBusStream();
    await TripModel.updateOne({ _id: tripId }, { $set: { status: 'COMPLETED', actualEnd: new Date() } });

    await clock.advance(STREAM_CHECK_MS * STREAM_HEARTBEAT_CHECKS);

    expect(await stream.waitForEnd()).toBe(true);
    expect(stream.events).toHaveLength(1);
  });

  // Mocked behavior: loading the trip fails at the next heartbeat
  // Input: the open stream, with 20 s passing
  // Expected status code: 200
  // Expected behavior: the error is logged by name only and the stream ends, so the app reconnects
  // Expected output: the stream ends
  test('ends the stream when a check fails', async () => {
    const { stream } = await openBusStream();
    jest.spyOn(TripModel, 'findOne').mockReturnValue(failingQuery());

    await clock.advance(STREAM_CHECK_MS * STREAM_HEARTBEAT_CHECKS);

    expect(await stream.waitForEnd()).toBe(true);
    expect(logged.join('\n')).toContain('Live update stream failed: Error');
    expect(logged.join('\n')).not.toContain('Simulated');
  });
});
