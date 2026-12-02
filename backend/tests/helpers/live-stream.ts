/**
 * A Server-Sent Events client for the live update stream tests (#87).
 *
 * @remarks
 * supertest waits for a response to end, and a stream doesn't, so these tests start the app on a free local port and
 * read the stream with Node's own `http` client, event by event.
 */
import http from 'node:http';
import type { AddressInfo } from 'node:net';
import type { Express } from 'express';
import { bearer } from './auth';

/** The app listening on a free local port. */
export interface TestServer {
  port: number;
  close: () => Promise<void>;
}

/** Starts `app` on a free port. Close it in `afterEach`/`afterAll`; that also drops any stream left open. */
export async function listen(app: Express): Promise<TestServer> {
  const server = await new Promise<http.Server>((resolve) => {
    const started = app.listen(0, '127.0.0.1', () => { resolve(started); });
  });
  return {
    port: (server.address() as AddressInfo).port,
    close: () => new Promise((resolve) => {
      server.closeAllConnections();
      server.close(() => { resolve(); });
    }),
  };
}

/** An open stream, or an error response that came back instead. */
export interface LiveStream {
  status: number;
  contentType: string;
  /** Every `data:` event so far, parsed as JSON. */
  events: unknown[];
  /** How many `: ping` heartbeats have arrived. */
  pings: number;
  /** Whether the server has ended the stream. */
  ended: () => boolean;
  /** The JSON body of a response that isn't a stream, e.g. `{ error }`. */
  body: () => Promise<unknown>;
  /** Waits up to `ms` of real time until there are at least `count` events; returns whether there are. */
  waitForEvents: (count: number, ms?: number) => Promise<boolean>;
  /** Waits up to `ms` of real time for the server to end the stream; returns whether it did. */
  waitForEnd: (ms?: number) => Promise<boolean>;
  /** Disconnects, as the app does when it leaves Navigation. */
  close: () => void;
}

/** Opens `GET /api/users/me/trips/:id/live/stream`, with `token` unless it's null. */
export async function openLiveStream(server: TestServer, tripId: string, token: string | null, query = ''): Promise<LiveStream> {
  const headers: Record<string, string> = { Accept: 'text/event-stream' };
  if (token !== null) headers.Authorization = bearer(token);
  const res = await new Promise<http.IncomingMessage>((resolve, reject) => {
    const req = http.get({ host: '127.0.0.1', port: server.port, path: `/api/users/me/trips/${tripId}/live/stream${query}`, headers }, resolve);
    req.on('error', reject);
  });

  const events: unknown[] = [];
  let pings = 0;
  let text = '';
  let ended = false;
  const waiters = new Set<() => void>();
  const wake = () => { for (const waiter of waiters) waiter(); };
  const isStream = (res.headers['content-type'] ?? '').startsWith('text/event-stream');

  res.setEncoding('utf8');
  res.on('data', (chunk: string) => {
    text += chunk;
    if (!isStream) return;
    // an event ends at a blank line; anything after the last one is still arriving
    let end = text.indexOf('\n\n');
    while (end >= 0) {
      const block = text.slice(0, end);
      text = text.slice(end + 2);
      const data = block.split('\n').filter((line) => line.startsWith('data:')).map((line) => line.slice(5).trimStart());
      if (data.length > 0) events.push(JSON.parse(data.join('\n')));
      else if (block.startsWith(':')) pings += 1;
      end = text.indexOf('\n\n');
    }
    wake();
  });
  res.on('end', () => { ended = true; wake(); });
  res.on('close', () => { ended = true; wake(); });

  const waitFor = (done: () => boolean, ms: number) => new Promise<boolean>((resolve) => {
    if (done()) {
      resolve(true);
      return;
    }
    const finish = () => {
      clearTimeout(timeout);
      waiters.delete(check);
      resolve(done());
    };
    const check = () => { if (done()) finish(); };
    const timeout = setTimeout(finish, ms);
    waiters.add(check);
  });

  return {
    status: res.statusCode ?? 0,
    contentType: res.headers['content-type'] ?? '',
    events,
    get pings() { return pings; },
    ended: () => ended,
    body: async () => {
      await waitFor(() => ended, 5000);
      return JSON.parse(text) as unknown;
    },
    waitForEvents: (count, ms = 5000) => waitFor(() => events.length >= count, ms),
    waitForEnd: (ms = 5000) => waitFor(() => ended, ms),
    close: () => { res.destroy(); },
  };
}

/**
 * Asks for a trip's live update the way the app's first connection does: the first event of a stream, or the error
 * response, then disconnects.
 *
 * @returns The status, and the first event or the error body.
 */
export async function firstLiveUpdate(server: TestServer, tripId: string, token: string | null, query = '') {
  const stream = await openLiveStream(server, tripId, token, query);
  if (stream.status !== 200) return { status: stream.status, body: await stream.body() };
  await stream.waitForEvents(1);
  stream.close();
  return { status: stream.status, body: stream.events[0] };
}
