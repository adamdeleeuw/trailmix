import type { Server } from 'node:http';
import request from 'supertest';
import type { Express } from 'express';

import { createApp } from '../../src/app';
import { bearer, createSignedInUser } from '../helpers/auth';
import { setClock } from '../helpers/clock';
import { useTestDatabase } from '../helpers/db';
import { fakeGoogleRoutes, TRANSIT_PLAN } from '../helpers/google';

useTestDatabase();

// Wednesday 2037-11-18 at noon in B.C. (fixed UTC-7), so every request falls in the same minute
const NOON_BC = '2037-11-18T19:00:00Z';
const ADDRESS_LIMIT = 300; // the per-address /api limit
const USER_LIMIT = 60; // the per-user signed-in limit
const PLANS_PER_MINUTE = 10; // the per-user plan limit
const ORIGINAL_NODE_ENV = process.env.NODE_ENV;

jest.setTimeout(120_000);

beforeEach(() => {
  setClock(NOON_BC);
  process.env.RATE_LIMITS_DISABLED = 'true';
});

afterEach(() => {
  jest.useRealTimers();
  jest.restoreAllMocks();
  delete process.env.RATE_LIMITS_DISABLED;
  process.env.NODE_ENV = ORIGINAL_NODE_ENV;
});

// sends [count] requests one after another and returns their status codes
async function statuses(count: number, send: () => request.Test): Promise<number[]> {
  const codes: number[] = [];
  for (let index = 0; index < count; index += 1) codes.push((await send()).status);
  return codes;
}

// an unknown /api path: only the per-address limit runs before the 404, so no session or database work
function unknownApiPath(server: Server): request.Test {
  return request(server).get('/api/no-such-endpoint').set('X-Forwarded-For', '203.0.113.9');
}

// runs [use] against one listening server, since a fresh server per request (supertest's default) drops the odd
// socket over hundreds of requests (an arrow function, because Codacy's ESLint crashes on a try without a catch in an
// async function declaration)
const withServer = async (app: Express, use: (server: Server) => Promise<void>): Promise<void> => {
  const server = app.listen(0);
  try {
    await use(server);
  } finally {
    await new Promise((resolve) => server.close(resolve));
  }
};

// Interface: every /api endpoint, with RATE_LIMITS_DISABLED=true for local e2e runs
describe('Mocked: RATE_LIMITS_DISABLED', () => {
  // Mocked behavior: none
  // Input: RATE_LIMITS_DISABLED=true, 301 requests from one address in one minute
  // Expected status code: 404 for every one (the path doesn't exist), never 429
  // Expected behavior: the per-address /api limit is off
  // Expected output: { error: 'Not Found' }
  test('Turns off the per-address /api limit', async () => {
    await withServer(createApp(), async (server) => {
      const codes = await statuses(ADDRESS_LIMIT + 1, () => unknownApiPath(server));

      expect(codes).not.toContain(429);
    });
  });

  // Mocked behavior: none
  // Input: RATE_LIMITS_DISABLED=true, 61 signed-in requests from one user in one minute
  // Expected status code: 200 for every one
  // Expected behavior: the per-user signed-in limit is off
  // Expected output: the user's parking spots
  test('Turns off the per-user signed-in limit', async () => {
    const { token } = await createSignedInUser();

    await withServer(createApp(), async (server) => {
      const codes = await statuses(USER_LIMIT + 1, () =>
        request(server).get('/api/users/me/parking-spots').set('Authorization', bearer(token)));

      expect(codes).not.toContain(429);
    });
  });

  // Mocked behavior: Google answers every call
  // Input: RATE_LIMITS_DISABLED=true, 11 plans from one user in one minute
  // Expected status code: 200 for every one
  // Expected behavior: the per-user plan limit is off
  // Expected output: planned options
  test('Turns off the per-user plan limit', async () => {
    fakeGoogleRoutes();
    const app = createApp();
    const { token } = await createSignedInUser();

    const codes = await statuses(PLANS_PER_MINUTE + 1, () =>
      request(app).post('/api/routes/plan').set('Authorization', bearer(token)).send(TRANSIT_PLAN));

    expect(codes).toEqual(Array(PLANS_PER_MINUTE + 1).fill(200));
  });

  // Mocked behavior: none
  // Input: RATE_LIMITS_DISABLED=true with NODE_ENV=production, 301 requests from one address in one minute
  // Expected status code: 429 for the 301st
  // Expected behavior: production ignores the flag
  // Expected output: { error } with Retry-After
  test('Is ignored in production', async () => {
    process.env.NODE_ENV = 'production';

    await withServer(createApp(), async (server) => {
      const codes = await statuses(ADDRESS_LIMIT + 1, () => unknownApiPath(server));

      expect(codes.slice(0, ADDRESS_LIMIT)).not.toContain(429);
      expect(codes.at(ADDRESS_LIMIT)).toBe(429);
    });
  });
});
