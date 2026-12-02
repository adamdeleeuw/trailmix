import { createApp } from '../../src/app';
import { STREAM_CHECK_MS } from '../../src/controllers/trips.controller';
import { liveFeeds } from '../../src/services/live-feeds';
import { fetchTranslinkFeed } from '../../src/services/translink-api';
import { createSignedInUser } from '../helpers/auth';
import { useTestDatabase } from '../helpers/db';
import { FakeClock } from '../helpers/fake-clock';
import { feedBytes } from '../helpers/gtfs-rt';
import { bus99Feed, busThenWalkLegs, createLiveTrip, detourFeed, fakeTranslink, FAKE_TRANSLINK_KEY } from '../helpers/live';
import { listen, openLiveStream } from '../helpers/live-stream';

// NFR 3 (Live Update Latency): a TransLink delay or alert on one of the active trip's lines reaches the app within
// 60 seconds of TransLink publishing it.
//
// The real app, stream endpoint, poller, quota and database, with TransLink faked by mocking fetch and the poller and
// the stream's checks on a fake clock, so minutes of polling run in about a second. The client opens the stream once,
// as Navigation does, and waits for the backend to push the change. The change is published at every 3 s of the
// poller's 30 s cycle, and the stream's checks are shifted 0 to 4 s from the poller's (another rider's trip started
// the polling earlier), so the worst case (a change just after a poll, found by the next poll and pushed at the
// stream's next check: about 30 + 5 s) is measured, not one lucky phase.
useTestDatabase();

const TARGET_MS = 60_000;
const NEW_DELAY = 300;
const CYCLE_MS = 30_000;
const ARRIVAL_WAIT_MS = 25; // real time for a pushed event to cross the local socket after each check
const TEST_TIMEOUT_MS = 120_000;

let clock: FakeClock;

beforeEach(() => {
  process.env.TRANSLINK_API_KEY = FAKE_TRANSLINK_KEY;
  jest.spyOn(console, 'log').mockImplementation(() => undefined);
  clock = new FakeClock();
  liveFeeds.useDeps({ ...clock.deps(fetchTranslinkFeed) });
});

afterEach(() => {
  liveFeeds.useDeps();
  jest.restoreAllMocks();
  process.env.TRANSLINK_API_KEY = '';
});

type Change = 'delay' | 'alert';

/**
 * Starts the poller for another rider, opens a trip's stream `streamPhaseMs` later, publishes a change
 * `changeAfterMs` after that, and moves the clock from check to check until the stream pushes it.
 *
 * @remarks
 * An arrow function, because Codacy's ESLint crashes on a `try` without a `catch` in an `async function` declaration.
 *
 * @returns How long after publishing the stream pushed it, in ms.
 */
const latency = async (change: Change, changeAfterMs: number, streamPhaseMs: number): Promise<number> => {
  const departAt = new Date(clock.time + 20 * 60_000);
  const { user, token } = await createSignedInUser();
  const trip = await createLiveTrip(user._id, busThenWalkLegs(departAt));
  const seconds = () => Math.floor(clock.time / 1000);
  let publishedAt = Infinity;
  const published = () => clock.time >= publishedAt;

  fakeTranslink((kind) => {
    if (kind === 'tripUpdates') return bus99Feed(seconds(), departAt, change === 'delay' && published() ? NEW_DELAY : 0);
    return change === 'alert' && published() ? detourFeed(seconds(), seconds() + 3600) : feedBytes(seconds(), []);
  });

  await liveFeeds.want('another-rider', true); // starts the poller's 30 s cycle now
  await clock.advance(streamPhaseMs);
  // a fresh app per run: the fake clock squeezes minutes into real seconds, which the real-time per-address rate
  // limit (#89) would otherwise count as one client flooding the API
  const server = await listen(createApp());
  try {
    const stream = await openLiveStream(server, trip._id.toHexString(), token);
    expect(stream.status).toBe(200);
    expect(await stream.waitForEvents(1)).toBe(true);
    publishedAt = clock.time + changeAfterMs;

    for (;;) {
      await clock.advance(STREAM_CHECK_MS); // to the stream's next check
      await stream.waitForEvents(stream.events.length + 1, ARRIVAL_WAIT_MS);
      const latest = stream.events[stream.events.length - 1] as { live: boolean; legs: { delaySeconds: number | null }[]; alerts: unknown[] };
      expect(latest.live).toBe(true);
      const seen = change === 'delay' ? latest.legs[0]?.delaySeconds === NEW_DELAY : latest.alerts.length > 0;
      if (seen) {
        expect(published()).toBe(true);
        stream.close();
        return clock.time - publishedAt;
      }
      if (clock.time - publishedAt > 2 * TARGET_MS) throw new Error(`The ${change} never reached the client`);
    }
  } finally {
    await server.close();
  }
};

describe('NFR 3: live update latency', () => {
  test.each(['delay', 'alert'] as Change[])('a new %s is pushed to an open stream within 60 s', async (change) => {
    const latencies: number[] = [];
    for (const streamPhase of [0, 1000, 2500, 4000]) {
      for (let offset = 0; offset < CYCLE_MS; offset += 3000) {
        liveFeeds.reset();
        clock.time += 10 * 60_000; // a fresh start, well clear of the last trip's polling
        latencies.push(await latency(change, offset + 1, streamPhase));
        jest.spyOn(globalThis, 'fetch').mockRestore();
      }
    }

    const worst = Math.max(...latencies);
    process.stdout.write(`NFR 3 ${change}: worst ${worst / 1000} s, mean ${(latencies.reduce((a, b) => a + b, 0) / latencies.length / 1000).toFixed(1)} s over ${latencies.length} phases\n`);
    expect(worst).toBeLessThanOrEqual(TARGET_MS);
  }, TEST_TIMEOUT_MS);
});
