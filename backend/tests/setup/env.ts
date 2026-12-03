// tests never use real secrets so a placeholder client id is enough because the
// mocked tests fake Google's check and the unmocked ones only send bad tokens
process.env.GOOGLE_BACKEND_CLIENT_ID ??= 'test-client-id.apps.googleusercontent.com';
// placeholder Routes API key: the mocked tests fake Google, and the unmocked ones never reach it
process.env.GOOGLE_ROUTES_API_KEY ??= 'test-routes-api-key';
// never the real TransLink key from backend/.env (dotenv doesn't override a variable that's set, even to ''), so no
// test can reach TransLink or spend its daily quota; tests that need a key set a fake one and mock fetch
process.env.TRANSLINK_API_KEY = '';
// a fixed test-only data key, so tests seal and open user data the way production does, without KMS (#89)
process.env.DATA_KEY ??= Buffer.alloc(32, 7).toString('base64');
// the bike planner's settings as the code's defaults, whatever backend/.env sets, so plan tests are the same everywhere
process.env.BIKE_STATION_CANDIDATE_COUNT = '5';
process.env.MAX_BIKE_TO_TRANSIT_DISTANCE_METERS = '5000';
process.env.MAX_BICYCLE_ONLY_DISTANCE_METERS = '50000';
// the request limits and plan caps as the code's defaults, whatever a local backend/.env sets for e2e runs
// (RATE_LIMITS_DISABLED, PLAN_DAILY_CAP); '' because dotenv doesn't override a variable that's set. Tests set their own
process.env.RATE_LIMITS_DISABLED = '';
process.env.PLAN_DAILY_CAP = '';
process.env.PLAN_MONTHLY_CAP = '';
process.env.PLAN_HOURLY_LIMIT_PER_ADDRESS = '';
process.env.PLAN_DAILY_LIMIT_PER_USER = '';
