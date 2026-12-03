/**
 * Loads environment variables (`.env.dev`, then `.env`) and exposes validated config.
 *
 * @remarks
 * Secrets are getters so importing the app (e.g. in tests) doesn't throw. Startup
 * calls {@link assertEnv} instead, to fail fast.
 */
import dotenv from 'dotenv';

// first file wins per variable, and real env vars (e.g. from docker compose) win over both
dotenv.config({ path: ['.env.dev', '.env'], quiet: true });

const rawPort = process.env.PORT;
const port =
  rawPort === undefined || rawPort === ''
    ? 3000
    : Number.parseInt(rawPort, 10);

if (Number.isNaN(port) || port < 1 || port > 65535) {
  throw new Error(`Invalid PORT: ${rawPort}`);
}

function requireEnv(name: string): string {
  const value = process.env[name];
  if (!value) {
    throw new Error(`${name} is not defined`);
  }
  return value;
}

function positiveIntegerEnv(name: string, defaultValue: number): number {
  const rawValue = process.env[name];
  if (rawValue === undefined || rawValue === '') return defaultValue;
  const value = Number(rawValue);
  if (!Number.isSafeInteger(value) || value < 1) {
    throw new Error(`Invalid ${name}: ${rawValue}`);
  }
  return value;
}

export const env = {
  port,
  // a bike leg that reaches or leaves transit; the old setting names still work so existing .env files keep their value
  maxBikeToTransitDistanceMeters: positiveIntegerEnv(
    'MAX_BIKE_TO_TRANSIT_DISTANCE_METERS',
    positiveIntegerEnv('MAX_BICYCLE_LEG_DISTANCE_METERS', positiveIntegerEnv('BIKE_STATION_MAX_CYCLING_DISTANCE_METERS', 5000)),
  ),
  // a trip ridden by bike the whole way
  maxBicycleOnlyDistanceMeters: positiveIntegerEnv('MAX_BICYCLE_ONLY_DISTANCE_METERS', 50_000),
  // transfer points tried at each end of a bike/transit trip; plan-quota.service.ts's cost estimate assumes 5
  bikeStationCandidateCount: positiveIntegerEnv('BIKE_STATION_CANDIDATE_COUNT', 5),
  bikeToTransitBufferSeconds: positiveIntegerEnv('BIKE_TO_TRANSIT_BUFFER_SECONDS', 120),
  transitToBikeBufferSeconds: positiveIntegerEnv('TRANSIT_TO_BIKE_BUFFER_SECONDS', 120),
  get googleClientId(): string { // must match the server client ID the Android app requests tokens for
    return requireEnv('GOOGLE_BACKEND_CLIENT_ID');
  },
  get mongodbUri(): string { // MongoDB connection string, including the database name
    return requireEnv('MONGODB_URI');
  },
  get googleRoutesApiKey(): string { // server-only key restricted to the Routes API
    return requireEnv('GOOGLE_ROUTES_API_KEY');
  },

  get googlePlacesApiKey(): string | undefined { // optional server-only key restricted to the Places API
    const value = process.env.GOOGLE_PLACES_API_KEY;
    return value === undefined || value.trim() === '' ? undefined : value;
  },
  
  // local testing only: RATE_LIMITS_DISABLED=true turns off the per-address and per-user request limits
  // (rate-limit.middleware.ts), never in production. The shared Google plan caps (plan-quota.service.ts) still apply.
  get rateLimitsDisabled(): boolean {
    return process.env.RATE_LIMITS_DISABLED === 'true' && process.env.NODE_ENV !== 'production';
  },

  // plan limits an operator can raise in backend/.env for a testing or grading day, read each time an app is built
  get planHourlyLimitPerAddress(): number {
    return positiveIntegerEnv('PLAN_HOURLY_LIMIT_PER_ADDRESS', 30);
  },
  get planDailyLimitPerUser(): number {
    return positiveIntegerEnv('PLAN_DAILY_LIMIT_PER_USER', 20);
  },

  // TransLink Open API key for live trip updates and alerts (#87). Optional: without it, live updates say live: false
  get translinkApiKey(): string | null {
    const value = process.env.TRANSLINK_API_KEY?.trim();
    return value === undefined || value === '' ? null : value;
  },
};

/**
 * Checks that every required environment variable is set.
 *
 * @throws If any required variable is missing or empty.
 */
export function assertEnv(): void {
  for (const name of ['GOOGLE_BACKEND_CLIENT_ID', 'MONGODB_URI']) {
    requireEnv(name);
  }
}
