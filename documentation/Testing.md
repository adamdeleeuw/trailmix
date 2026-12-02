# Testing

## 1. Change History

| **Change Date**   | **Modified Sections** | **Rationale** |
| ----------------- | --------------------- | ------------- |
| 2026-10-15        | 2.1, 2.2, 2.3, 2.4, 2.5, 2.6 | Added the sign-in, sign-out and "get my account" API tests (issue #9) |
| 2026-10-16        | 2.1.2, 2.2, 2.3, 2.4, 2.5, 2.6, 4.1 | Added the CI run and coverage screenshots, the coverage upload to Codacy, the error-handler branch API tests can't reach, and the real front-end test location (issue #9) |
| 2026-10-16        | 2.1.1, 2.1.3, 2.6 | Added the vehicle list and "save my profile" API tests, and labelled each HTML coverage report with its run (issue #10) |
| 2026-10-16        | 2.1.2, 2.2, 2.3, 2.4, 2.5 | Updated the CI run and coverage screenshots and the commit the tests run on for issue #10 |
| 2026-10-19        | 2.1.1, 2.6 | Added the chained route API tests (issue #7) |
| 2026-10-19        | 2.1.1, 2.6 | Added the "save my gas price" and "delete my account" API tests (issue #11) |
| 2026-10-19        | 2.1.1 | The "delete my account" tests now check that the user's trips are deleted, and mock a Trip DB failure |
| 2026-10-19        | 2.1.1, 2.5, 2.6 | Added the "get my trips" API tests for the trip history feature (PR #20), and listed the trip total checks API tests can't reach |
| 2026-10-20        | 2.1.1, 2.1.2, 2.1.3, 2.2, 2.3, 2.4, 2.5, 2.6, 3.1, 3.2, 4.2 | Added the demo trips API tests (PR #24), updated the commit the tests run on and the CI run and coverage screenshots for CP1, switched the install step to `npm ci`, and marked the non-functional and front-end test specifications as coming in a later checkpoint |
| 2026-11-01        | 2.1.1, 2.6, 4.1 | Added the parking spot API tests (issue #71). The "delete my account" tests now check that the user's parking spots are deleted. Added the Map tab's unit tests |
| 2026-11-01        | 2.1.1, 2.6 | Removed the `POST /api/users/me/trips/seed` API tests along with the endpoint and the Map tab's "Load demo trips" button, and updated the `trip.model.ts` coverage note, since no API saves trips now |
| 2026-11-01        | 4.1 | `ParkingSpotsViewModelTest` now also covers tapping a place or a P marker on the map, including the address lookup and its fallback (issue #71) |
| 2026-11-02        | 2.1.1, 2.6, 3.1, 3.2 | Added the Planner endpoint, pure algorithm tests, saved planning preferences, and the response-time NFR test (issue #72) |
| 2026-11-04        | 2.1.1, 2.6, 4.1 | Added the save, status change and delete trip API tests (issue #74), and removed the `trip.model.ts` coverage note, since saving a trip now reaches the total checks. A trip's total time may now be more than its legs (it includes waiting, as the Planner sends it). Added the trip lifecycle, History totals and Navigation unit tests. Routes and saved trips now carry turn-by-turn steps for in-app navigation and a transit line's short name, with planner, save and `normalizeRouteLegs` tests for them |
| 2026-11-04        | 2.1.1, 2.1.2, 2.1.3, 2.5, 2.6, 3, 4 | CP2 write-up after the Planner (#72), Planning and Trip Preview (#73) and the trip lifecycle (#74) merged into `main`. Removed the `POST /api/routes/chained` row with the endpoint and its tests, added line anchors to the Planner rows, updated the commit the tests run on, and explained the skipped live Google test. Updated the coverage gaps from the new combined run, and listed the Planner lines that aren't covered yet instead of calling them unreachable. Rewrote the NFR section from a new run on Node 22, and added the Plan Multimodal Trip and Preview Route end-to-end test (`PlanTripTest`), with each use-case step mapped to the test's steps |
| 2026-11-04        | 2.1.1, 2.1.2, 2.5, 2.6, 3.1, 3.2 | Added API tests for the Planner lines that weren't covered (#82), so every Planner line and function is covered except two the API can't reach, now listed in 2.6 with the Planner branches still not exercised. Updated the coverage, the commit the tests run on, the NFR log, and the line links that moved |
| 2026-11-15        | 2.1.1, 2.6, 3.1, 3.2 | The Planner now prunes parking spots that can't win before pricing their transit, and picks among Google's alternative transit routes (#86). Added API tests that a pruned spot is never priced, that a transit alternative is chosen when the first route walks too far, and that spots without a route are skipped, plus unit tests for the lower bound, pruning and route choice. The Google stubs now answer each matrix by its origins. Updated the coverage gaps and moved line links, and the NFR test now waits on three Google rounds; added its new log and the measured tradeoff between fewer matrix elements and the extra round trip. The coverage screenshots and the commit in 2.1.2 still show the CP2 run until this is merged |
| 2026-11-17        | 2.1.2, 2.5, 3.2 | Reran the back-end tests on branch `planner-pruning-86` (#86) on Node 24.11.1: 174 API tests pass with 1 skipped, plus 34 unit tests and the NFR test. Updated the combined coverage and the NFR log and pruning tradeoff from this run, and noted in 2.1.2 that the commit and the coverage screenshots move to the merge commit after #86 merges. The 2.6 gaps and line links were rechecked and haven't changed. Fixed a repeated phrase in the NFR verification |
| 2026-11-18        | 2.1.1, 2.1.3, 3.1, 3.2, 4.1, 4.2 | Brought the spec up to the code on `dep3`. Added the `GET /api/users/me/trips/:id/live` API tests from live updates (#87), the bicycle Planner tests (#88), every unit test file and the TransLink quota test, and fixed the two describe-group links that had moved. Added the NFR 3 (Live Update Latency) test, which replaces the Security test planned for CP3, and said how NFR 2 is checked. Added `BicyclePlanTest` and the automated Plan Multimodal Trip 2a (location off) and 5b (no car) tests, listed the instrumented tests outside `e2e/`, and listed the new front-end unit tests |
| 2026-11-18        | 2.1.1, 3.1, 3.2 | Server robustness (issue #89): API tests for the per-user, per-address and all-users rate limits (including the fault report's burst of 100 concurrent requests), the Google call cap and retry rule, `503` when MongoDB is unreachable, and session expiry. `GET /health` now reports MongoDB, so its unmocked test connects to the test database. Added the planner load test. The NFR 3 test now gives each simulated client its own app, since its fake clock squeezes minutes of polling into seconds of real time, which the per-address limit would count |
| 2026-11-18        | 3.2 | Added the local restore drill for the encrypted nightly database backups (issue #89) |
| 2026-11-19        | 3.2 | Recorded the production backup restore drill (issue #89): the VM's first backup restored with matching counts in every collection |
| 2026-11-19        | 2.1.1 | Encryption of user data at rest (issue #89): API tests that no personal data appears in the stored documents, that the app reads its data back unchanged, that the hashed Google ID and place ID still find the account and refuse a duplicate spot, and that a value copied to another account won't open; tests of the one-time migration (dry run, sealing, a second run, and data saved before encryption); and unit tests of the encryption helpers. The test helpers now store sealed users, spots and trips, and the mocked database failures fake the collection writes the services now use |
| 2026-11-30        | 2.1.1, 3.1, 3.2, 4.1 | Live updates are now pushed over Server-Sent Events (CP3 TA feedback). The `GET /api/users/me/trips/:id/live` API tests became `GET /api/users/me/trips/:id/live/stream` tests, with new mocked tests that the first update comes at once, a change is pushed, only heartbeats are sent while nothing changes, the stream cleans up when the app disconnects, and it ends when the trip stops being active. The NFR 3 test keeps one stream open instead of polling. `LiveUpdatesViewModelTest` now tests reconnecting with a back-off, and `SseReaderTest` the event reader |
| 2026-11-30        | 2.1.1 | Added the unit tests from #107: `planner.google.service.test.ts`, `planner.replacements.test.ts` and `bike-on-transit.test.ts` |
| 2026-11-30        | 2.1.2 | Removed the claim that later commits only change documentation, which is no longer true |
| 2026-11-30        | 2.1.3, 2.3, 4.1, 4.2 | The interface test scripts now print each run's per-file coverage table on its own, for the screenshots. Added end-to-end tests for the remaining failure scenarios of the three features: Save Parking Spot 4a, 4b and 4c (`SaveParkingSpotTest`), Search Places (`SearchPlacesTest`), Edit Vehicle, and Navigate Trip 2b and arriving at the destination (mock GPS). Navigate Trip 3a is skipped, with the reason, and Complete Questionnaire's missing test is explained |
| 2026-11-30        | 4.1, 4.2 | CP3 TA feedback: the test designs now cover every use case of three features (the Planner, Parking Spots and Place Search, and Commute Profile), success and failure. Added end-to-end tests for the use cases that had none: `PlanningPreferencesTest`, `TripLifecycleTest`, `ParkingSpotTest` and `CommuteProfileTest`. The Plan Multimodal Trip and Preview Route rows follow the use cases' failure scenarios, which moved expected states into the main flow |
| 2026-12-01        | 4.1, 4.2 | The front-end end-to-end tests run against a local backend started with `npm run dev` and `RATE_LIMITS_DISABLED=true`, not the deployed one, and the run steps now start it first; the test account only needs to have finished the questionnaire. Feature 4 is named Multimodal Trip Planning, as in Requirements_and_Design.md. |
| 2026-12-01        | 4.1 | The e2e tests need a dedicated test account, since before each test most classes delete all of its parking spots, cancel any active trip, reset its planning preferences and add a car if it has none, so they no longer say they leave the account as they found it. |

---

## 2. Back-end Test Specification: APIs

### 2.1. Locations of Back-end Tests and Instructions to Run Them

#### 2.1.1. Tests

Unit tests for the back end's own logic are in `backend/tests/unit/`. Run them with `cd backend; npm test -- tests/unit/`.

| **File** | **What it tests** |
| -------- | ----------------- |
| `planner.core.test.ts` | The Planner's candidate selection, lower bounds and pruning, scheduling, pricing, ranking and choice between alternative transit routes |
| `planner.google.service.test.ts` | Taking a transit route's departure and arrival from its timetable plus the walks around it, and the fallback without a timetable (#107) |
| `planner.replacements.test.ts` | Choosing at most three on-time replacements for a picked route that fails its detailed check, best for its label first (#107) |
| `bike-on-transit.test.ts` | Whether a bike may ride aboard a train: TransLink's Expo and Millennium Line rush-hour ban, read from the headsign (#107) |
| `planning-modes.test.ts` | Bicycle as a planning mode and trip leg mode, and in a new user's default modes (#88) |
| `bike-station.service.test.ts` | Ranking stations for Bike → Transit and Transit → Bike by cycling distance and detour, and finding them in the seeded TransLink station list (#88) |
| `transit-zones.test.ts` | Counting the fare zones a transit route crosses |
| `route-legs.test.ts` | Merging a route's walking legs and joining their polylines |
| `bc-time.test.ts` | B.C.'s calendar day at a fixed UTC-7, independent of the runtime's time zone data (#87) |
| `gtfs-rt-decoder.test.ts` | Decoding TransLink's GTFS-Realtime trip updates and alerts, including saved real feeds in `tests/fixtures/translink/` (#87) |
| `live-feeds.test.ts` | The TransLink poller: polling every 30 s only while a trip asks, and backing off after `429` or `403` (#87) |
| `live-match.test.ts` | Matching a trip's transit legs to TransLink's live runs and stops, using the committed GTFS files in `src/data/` (#87) |
| `live-updates.test.ts` | Building the live update for a trip's legs and alerts, and the scheduled fallback (#87) |
| `field-crypto.test.ts` | Encrypting and decrypting individual fields with authenticated encryption (issue #89) |

`backend/tests/no-mock/translink-quota.test.ts` tests the daily TransLink request cap (`pacificDay` and `reserveTranslinkRequest`) against the real test database, so it runs with the unmocked API tests. It tests an internal function rather than an endpoint, so it isn't in the table below.

| **Interface** | **Describe Group Location, No Mocks** | **Describe Group Location, With Mocks** | **Mocked Components** |
| ------------- | ------------------------------------- | --------------------------------------- | --------------------- |
| **POST /api/auth/google** | [`backend/tests/no-mock/auth.google.test.ts#L10`](../backend/tests/no-mock/auth.google.test.ts#L10) | [`backend/tests/mock/auth.google.test.ts#L49`](../backend/tests/mock/auth.google.test.ts#L49) | Google ID token verification (`OAuth2Client.verifyIdToken`), User DB, Session DB |
| **POST /api/auth/sign-out** | [`backend/tests/no-mock/auth.sign-out.test.ts#L12`](../backend/tests/no-mock/auth.sign-out.test.ts#L12) | [`backend/tests/mock/auth.sign-out.test.ts#L19`](../backend/tests/mock/auth.sign-out.test.ts#L19) | Session DB |
| **GET /api/users/me** | [`backend/tests/no-mock/users.me.test.ts#L11`](../backend/tests/no-mock/users.me.test.ts#L11) | [`backend/tests/mock/users.me.test.ts#L20`](../backend/tests/mock/users.me.test.ts#L20) | Session DB, User DB |
| **GET /api/users/me/trips** | [`backend/tests/no-mock/users.trips.test.ts#L14`](../backend/tests/no-mock/users.trips.test.ts#L14) | [`backend/tests/mock/users.trips.test.ts#L19`](../backend/tests/mock/users.trips.test.ts#L19) | Trip DB |
| **POST /api/users/me/trips** | [`backend/tests/no-mock/users.trips-save.test.ts#L39`](../backend/tests/no-mock/users.trips-save.test.ts#L39) | [`backend/tests/mock/users.trips-save.test.ts#L20`](../backend/tests/mock/users.trips-save.test.ts#L20) | Trip DB |
| **PATCH /api/users/me/trips/:id** | [`backend/tests/no-mock/users.trips-update.test.ts#L22`](../backend/tests/no-mock/users.trips-update.test.ts#L22) | [`backend/tests/mock/users.trips-update.test.ts#L29`](../backend/tests/mock/users.trips-update.test.ts#L29) | Trip DB |
| **DELETE /api/users/me/trips/:id** | [`backend/tests/no-mock/users.trips-delete.test.ts#L15`](../backend/tests/no-mock/users.trips-delete.test.ts#L15) | [`backend/tests/mock/users.trips-delete.test.ts#L29`](../backend/tests/mock/users.trips-delete.test.ts#L29) | Trip DB |
| **PUT /api/users/me/profile** | [`backend/tests/no-mock/users.profile.test.ts#L31`](../backend/tests/no-mock/users.profile.test.ts#L31) | [`backend/tests/mock/users.profile.test.ts#L21`](../backend/tests/mock/users.profile.test.ts#L21) | User DB |
| **PUT /api/users/me/gas-price** | [`backend/tests/no-mock/users.gas-price.test.ts#L11`](../backend/tests/no-mock/users.gas-price.test.ts#L11) | [`backend/tests/mock/users.gas-price.test.ts#L19`](../backend/tests/mock/users.gas-price.test.ts#L19) | User DB |
| **DELETE /api/users/me** | [`backend/tests/no-mock/users.delete.test.ts#L17`](../backend/tests/no-mock/users.delete.test.ts#L17) | [`backend/tests/mock/users.delete.test.ts#L23`](../backend/tests/mock/users.delete.test.ts#L23) | User DB, Trip DB, Session DB, Google ID token verification (`OAuth2Client.verifyIdToken`, to sign in again after deleting) |
| **GET /api/users/me/trips/:id/live/stream** | [`backend/tests/no-mock/users.trips-live-stream.test.ts#L28`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L28) | [`backend/tests/mock/users.trips-live-stream.test.ts#L64`](../backend/tests/mock/users.trips-live-stream.test.ts#L64) (the first event), [`#L310`](../backend/tests/mock/users.trips-live-stream.test.ts#L310) (pushing updates) | TransLink GTFS-Realtime feeds (`fetch`), TransLink quota DB, Trip DB, the poller's clock |
| **GET /api/users/me/parking-spots** | [`backend/tests/no-mock/users.parking-spots.test.ts#L16`](../backend/tests/no-mock/users.parking-spots.test.ts#L16) | [`backend/tests/mock/users.parking-spots.test.ts#L39`](../backend/tests/mock/users.parking-spots.test.ts#L39) | User DB |
| **POST /api/users/me/parking-spots** | [`backend/tests/no-mock/users.parking-spots.test.ts#L62`](../backend/tests/no-mock/users.parking-spots.test.ts#L62) | [`backend/tests/mock/users.parking-spots.test.ts#L74`](../backend/tests/mock/users.parking-spots.test.ts#L74) | User DB |
| **PUT /api/users/me/parking-spots/:id** | [`backend/tests/no-mock/users.parking-spots.test.ts#L275`](../backend/tests/no-mock/users.parking-spots.test.ts#L275) | [`backend/tests/mock/users.parking-spots.test.ts#L110`](../backend/tests/mock/users.parking-spots.test.ts#L110) | User DB |
| **DELETE /api/users/me/parking-spots/:id** | [`backend/tests/no-mock/users.parking-spots.test.ts#L364`](../backend/tests/no-mock/users.parking-spots.test.ts#L364) | [`backend/tests/mock/users.parking-spots.test.ts#L166`](../backend/tests/mock/users.parking-spots.test.ts#L166) | User DB |
| **GET /api/vehicles/makes** | [`backend/tests/no-mock/vehicles.test.ts#L14`](../backend/tests/no-mock/vehicles.test.ts#L14) | _None: nothing external can fail_ | _None_ |
| **GET /api/vehicles/makes/:make/models** | [`backend/tests/no-mock/vehicles.test.ts#L43`](../backend/tests/no-mock/vehicles.test.ts#L43) | _None: nothing external can fail_ | _None_ |
| **GET /health** | [`backend/tests/no-mock/health.test.ts#L10`](../backend/tests/no-mock/health.test.ts#L10), [`backend/tests/no-mock/database-down.test.ts#L31`](../backend/tests/no-mock/database-down.test.ts#L31) | _None: the outage is real, see the next rows_ | _None_ |
| **Rate limits, every `/api` endpoint** (issue #89) | [`backend/tests/no-mock/rate-limits.test.ts#L23`](../backend/tests/no-mock/rate-limits.test.ts#L23) (per user, sign-in, per address) | [`backend/tests/mock/routes.plan-limits.test.ts#L65`](../backend/tests/mock/routes.plan-limits.test.ts#L65) (plan limits and caps) | Google Routes API (`fetch`), the clock (`Date` only) |
| **Google calls from `POST /api/routes/plan`** (issue #89) | _None: Google must be faked to control its speed and errors_ | [`backend/tests/mock/routes.plan-google.test.ts#L43`](../backend/tests/mock/routes.plan-google.test.ts#L43) | Google Routes API (`fetch`) |
| **MongoDB unreachable, every signed-in endpoint** (issue #89) | [`backend/tests/no-mock/database-down.test.ts#L31`](../backend/tests/no-mock/database-down.test.ts#L31) (a real disconnect and reconnect) | [`backend/tests/mock/database-down.test.ts#L37`](../backend/tests/mock/database-down.test.ts#L37) | Session DB, User DB (network and server-selection errors) |
| **Session expiry, every signed-in endpoint** (issue #89) | [`backend/tests/no-mock/sessions.expiry-indexes.test.ts#L10`](../backend/tests/no-mock/sessions.expiry-indexes.test.ts#L10) (expiry indexes) | [`backend/tests/mock/auth.session-expiry.test.ts#L45`](../backend/tests/mock/auth.session-expiry.test.ts#L45) | Google ID token verification (`OAuth2Client.verifyIdToken`), the clock (`Date` only) |
| **User data at rest, every endpoint that saves user data** (issue #89) | [`backend/tests/no-mock/encryption-migration.test.ts#L75`](../backend/tests/no-mock/encryption-migration.test.ts#L75) (data saved before encryption, and the migration) | [`backend/tests/mock/encryption-at-rest.test.ts#L64`](../backend/tests/mock/encryption-at-rest.test.ts#L64) | Google ID token verification (`OAuth2Client.verifyIdToken`) |
| **POST /api/routes/plan** | [`backend/tests/no-mock/routes.plan.test.ts#L28`](../backend/tests/no-mock/routes.plan.test.ts#L28) | [`backend/tests/mock/routes.plan.test.ts#L221`](../backend/tests/mock/routes.plan.test.ts#L221) | Google Routes API (`fetch`), User DB for saved parking spots |
| **PUT /api/users/me/planning-preferences** | [`backend/tests/no-mock/users.planning-preferences.test.ts#L12`](../backend/tests/no-mock/users.planning-preferences.test.ts#L12) | [`backend/tests/mock/users.planning-preferences.test.ts#L19`](../backend/tests/mock/users.planning-preferences.test.ts#L19) | User DB |

"No mocks" tests run against a real MongoDB (the same `mongo:7.0` image deployed on the VM). The sign-in tests that need Google to accept a token are in the mocked group, because automated tests can't get a real Google ID token. Every other test signs users in by adding a user and session straight to the test database (`backend/tests/helpers/auth.ts`), so it doesn't need Google.

The stream tests start the app on a local port and read the stream with Node's `http` client (`backend/tests/helpers/live-stream.ts`), since supertest waits for a response to end and a stream doesn't. The unmocked `GET /api/users/me/trips/:id/live/stream` tests run with no TransLink API key (`tests/setup/env.ts` clears it, so no test can use a real key from `backend/.env`), so every first event is the scheduled fallback with `live: false`. They also check that the update lists no legs once the transit is done, that a bad `fromLeg` gets `400`, a planned or completed trip `409`, another user's or an unknown trip `404`, and that a session is required. The mocked tests fake TransLink's feeds by mocking `fetch`. The first group checks the first event: live times and alerts, a run TransLink cancelled, sharing one poll between connections, polling only alerts once no transit leg is left, TransLink refusing a feed (`429`, `403`) or failing (`500`, a network error), the daily request cap, no API key, database failures while counting a request or loading the trip, and that the API key is never logged or returned. The second group runs the poller and the stream's checks on a fake clock: the first update comes as soon as the stream opens, a new delay is pushed without the app asking, nothing but a heartbeat every 20 s is sent while the update is unchanged, the stream's timer is cleared when the app disconnects (and the poller stops polling TransLink within its 2-minute window), and the stream ends when the trip is completed elsewhere or a check fails.

The bicycle Planner tests (#88) are the five tests from [`backend/tests/mock/routes.plan.test.ts#L217`](../backend/tests/mock/routes.plan.test.ts#L217), above the mocked describe group: bicycle only (its time doesn't count toward the longest walk), a bicycle route over the distance limit, Bike → Transit (including a farther station winning on total time and a station route over the limit), and Transit → Bike with its retrieval buffer and zero bicycle cost.

The vehicle list endpoints have no mocked group. Their data is `backend/src/data/vehicles.json`, a file in the repo loaded once at startup, so beyond the session check (already covered by the mocked `GET /api/users/me` tests) there is nothing external that can fail.

#### 2.1.2. Commit Hash Where Tests Run

<!-- TODO (CP3): rerun the back-end tests on the final main commit, then replace the commit and paragraph below, the screenshots in 2.2 to 2.5, the percentages in 2.5, the gaps in 2.6 (the new LiveUpdates and bicycle files aren't listed yet), and the NFR logs in 3.2 -->

`4af7b0632009b09bca8502b04ef34cc77fee5e7a`

This is the last commit on `main` that changes code, with the Planner (#72), Planning and Trip Preview (#73), the trip lifecycle (#74), and the Codacy fixes and Planner tests (#82). The Planner pruning and transit alternatives (#86) were tested on branch `planner-pruning-86`, and the coverage numbers in 2.5 and the NFR log in 3.2 come from that run; this commit and the coverage screenshots will move to the merge commit once #86 merges.

#### 2.1.3. Explanation on How to Run the Tests

1. **Install the prerequisites:** Node.js 22 and Docker (running).

2. **Clone the repository and install dependencies:**
   ```
   git clone https://github.com/adamdeleeuw/trailmix.git
   cd trailmix/backend
   npm ci
   ```

3. **Run the tests:** from the repository root, run one of these:
   ```
   ./scripts/run-backend-interface-tests.sh        # macOS / Linux
   .\scripts\run-backend-interface-tests.ps1       # Windows
   ```
   The script starts the docker compose `mongo` container (bound to `127.0.0.1:27017`), then runs the mocked tests, the unmocked tests, and both together. Each run writes its coverage report to `backend/coverage/mock`, `backend/coverage/no-mock`, and `backend/coverage/interface`. After each run, the script also prints that run's per-file coverage table under a heading such as "Mocked tests: coverage by file", away from the test output, and saves it as `coverage-table.txt` in the run's folder. That table, one row per file and one per folder, is what the screenshots in 2.3 to 2.5 show. Open `index.html` in any of those folders to browse the report. Every page's title and heading starts with the run it belongs to ("Mocked tests", "No-mock tests" or "All tests (mock + no-mock)"), so the reports and their screenshots can't be mixed up.

   To use another MongoDB, set `MONGODB_TEST_URI` (e.g. `mongodb://localhost:27017`) and the script won't start the container. Each Jest worker uses its own `trailmix-test-<worker>` database and drops it when it finishes.

   One unmocked `POST /api/routes/plan` test checks the geometry of a real Google route, so it only runs with `RUN_LIVE_ROUTE_GEOMETRY_TESTS=true` and a real `GOOGLE_ROUTES_API_KEY`, and the runs report it as 1 skipped test otherwise. Every other test needs no API keys: Google and TransLink are stubbed where a test needs them, and the test setup clears `TRANSLINK_API_KEY`.

### 2.2. GitHub Actions Configuration Location

`~/.github/workflows/backend.yml` (the `test` job runs the same script, with a `mongo:7.0` service container)

Each run posts a coverage table for all three runs on its summary page and uploads the three HTML reports as the `backend-coverage` artifact. The combined report is also uploaded to Codacy.

![Passing Backend workflow run with the coverage summary](images/backend-ci-run.png)

### 2.3. Jest Coverage Report Screenshots With Mocks

Each screenshot in 2.3 to 2.5 is the per-file table the run script prints after that run (see 2.1.3).

![Jest coverage report for tests/mock/](images/backend-coverage-mock.png)

### 2.4. Jest Coverage Report Screenshots Without Mocks

![Jest coverage report for tests/no-mock/](images/backend-coverage-no-mock.png)

### 2.5. Jest Coverage Report Screenshots, Both Combined

![Jest coverage report for tests/mock/ and tests/no-mock/ together](images/backend-coverage-combined.png)

The combined run covers 97.05% of statements, 90.13% of branches, 96.65% of functions and 97.74% of lines. Every file below 100% is listed in 2.6, with the reason API tests can't reach its lines, or the Planner branches they don't exercise yet.

### 2.6. Lines API Tests Can't Reach

The combined run covers 100% of the statements, branches, functions, and lines in every file issues #7, #9, #10, #11, #71 and #74, and the trip history feature (PR #20) add or change, except for the lines below. Issue #71's files (`parking-spot.service.ts`, `parking-spots.controller.ts`, `parking-spot.validation.ts`, and its changes to `users.route.ts`) and issue #74's files (`trip.model.ts`, `trip.service.ts`, `trips.controller.ts`, `trip.validation.ts` and `common.validation.ts`) have no gaps. API tests build the app with `createApp()` and never start the server process.

| **File** | **Lines** | **Reason** |
| -------- | --------- | ---------- |
| `backend/src/index.ts` | 1–31 | The process entry point: it checks the environment, connects to MongoDB, calls `listen`, and handles SIGINT/SIGTERM. Tests import `createApp()` instead of starting the server, and the test helper connects to the database itself. |
| `backend/src/config/env.ts` | 20 | Rejecting an invalid `PORT`. This runs once when the module is first loaded, and tests can't change the environment before that. |
| `backend/src/config/env.ts` | 26 | Throwing when a required variable is missing. The test setup always provides `GOOGLE_BACKEND_CLIENT_ID` and `GOOGLE_ROUTES_API_KEY`, and `MONGODB_URI` is only read at startup. |
| `backend/src/config/env.ts` | 37, 50–51 | The `mongodbUri` getter and `assertEnv()`, which only `index.ts` calls. |
| `backend/src/middleware/error-handler.middleware.ts` | 18–19 | Handing the error to Express when the response has already started. Every route sends its response in a single call after all of its work succeeds, so no request can fail after headers have gone out. |
| `backend/src/services/planner.core.ts` | 301 | The schedule estimate used when a transit route has no departure or arrival time. Every route details request the Planner sends includes a time, so `computeRouteDetails` always returns both. |
| `backend/src/services/route-legs.ts` | 181 | The last `else` when a short walk is merged into a leg next to it. Back-to-back walks are grouped into one first, so a short walk always has a non-walking leg on at least one side. |

#### 2.6.1. Planner Branches Not Covered (issue #72)

The API tests run every line and function of the Planner's files except the two lines above. The branches below are the only parts the tests don't exercise:

| **File** | **Branches** | **What isn't exercised** |
| -------- | ------------ | ------------------------ |
| `backend/src/services/route-legs.ts` | 39 | Errors for a malformed encoded polyline, choosing a leg's start and end labels when its step has no useful label, and joining two polylines that don't meet at the same point. |
| `backend/src/services/planner.google.service.ts` | 33 | A matrix response that isn't a list or has malformed elements, invalid timestamps, and the fallbacks for optional fields Google always sends in the tests (line names, colours, stop details, distances and step times). |
| `backend/src/services/planner.service.ts` | 15 | Tie-breakers in the ranking comparators (two routes with the same cost, time or score), and checks that can't fail through the API, like an empty departure time or a chain without a spot. |
| `backend/src/services/planner.core.ts` | 11 | A chain through a spot with no cost or a daily rate, a chain that would leave in the past or walk too far, an origin equal to the destination, and the same comparator tie-breakers. The two added for issue #86, a tie between two alternative routes and a later spot with a better lower bound than the first, are covered by the unit tests in `planner.core.test.ts`. |
| `backend/src/services/planner.constants.ts` | 1 | An adult monthly pass with no zones saved. The questionnaire rejects that fare type without zones, so the API can't reach it. |

---

## 3. Tests of Non-Functional Requirements

### 3.1. Test Locations in Git

| **Non-Functional Requirement** | **Location in Git** |
| ------------------------------ | ------------------- |
| **NFR 1: Planning Response Time** (95% of plans within 4 s) | [`backend/tests/nfr/planner.response-time.test.ts#L95`](../backend/tests/nfr/planner.response-time.test.ts#L95) |
| **Planner under load** (issue #89: no `500`s with the limits on) | [`backend/tests/nfr/planner.load.test.ts#L36`](../backend/tests/nfr/planner.load.test.ts#L36) |
| **NFR 3: Live Update Latency** (a TransLink change reaches the app within 60 s) | [`backend/tests/nfr/live-updates.latency.test.ts#L94`](../backend/tests/nfr/live-updates.latency.test.ts#L94) |

Run both from the repository root with `./scripts/run-backend-nfr-tests.sh` (macOS / Linux) or `.\scripts\run-backend-nfr-tests.ps1` (Windows), with Docker running for the test MongoDB as in 2.1.3.

NFR 3 is the second automated NFR test, in place of the Security test planned at CP2. NFR 2 (Security) is checked by the API tests instead: the unmocked group of every endpoint that needs a session sends a request without a valid one and expects `401`, and the trip and parking spot groups expect `404` for another user's trip or spot. Its HTTPS part is the Caddy deployment, which tests that build the app with `createApp()` don't reach.

### 3.2. Test Verification and Logs

- **Planning Response Time**

  - **Verification:** The test signs in a user with a car, a gas price, a transit fare and three saved parking spots between UBC and Waterfront Station, then sends 20 authenticated `POST /api/routes/plan` requests from UBC to Waterfront with Drive and Transit allowed. It replaces Google Routes with a stub that waits the latencies in [`backend/tests/fixtures/planner-google-latencies.json`](../backend/tests/fixtures/planner-google-latencies.json) (35 ms for the driving matrix, 50 ms for each transit matrix and 40 ms for each route's details) before answering, and answers each matrix for the origins and destinations it was sent. Each plan therefore waits on three Google rounds in a row: the driving and direct transit matrices together, the transit matrix from the spots that survive pruning, and the route details. The timing covers the whole request through Express, the session check, MongoDB, and the Planner's candidate selection, scheduling, pricing and ranking, without depending on Google's speed or charging the API key. It measures each request with `performance.now()`, checks that every response is `200` with three routes, and passes only if the 95th percentile is at most 4,000 ms. The fixture latencies are far below real Google calls, so this measures the time the Planner itself adds, not Google's.
  - **Log Output** (2026-11-17, Node 24.11.1, branch `planner-pruning-86`)
    ```
    Planner response times ms: 299.9, 200.5, 214.6, 199.7, 185.2, 186.0, 187.3, 186.2, 186.5, 186.9, 186.9, 186.3, 188.3, 182.4, 184.4, 186.5, 186.7, 186.5, 187.9, 185.4
    Planner p95: 214.6 ms. Last plan's screening: Planner screening: 7 matrix elements for 3 spots, 1 pruned, wave 1 64 ms, wave 2 62 ms
    Test Suites: 1 passed, 1 total
    Tests:       1 passed, 1 total
    ```
  - **Pruning tradeoff (issue #86):** The Planner logs one `Planner screening` line per plan, with the Route Matrix elements it priced, the spots it pruned and how long each round took. Before #86 a plan priced every candidate spot's transit, so with `n` spots it priced `2(n + 1)` elements in one round; now it prices `n + 2` in the first round and one more per surviving spot in the second, so it saves exactly one element per pruned spot. In the run above, pruning saved 1 of 8 elements per plan (12.5%). The cost is a second round trip: on the same stub, the code before #86 had a p95 of 135.9 ms, so pruning added about 79 ms in this run (57 ms in the 2026-11-15 run), roughly one extra transit matrix call plus run-to-run variation. With real Google latencies the extra round trip costs more, and the saving is only as large as the number of spots pruned, which is zero when every spot could still win. For a user with few saved spots the latency cost outweighs the saving in elements; the saving grows with the number of saved spots near the route, and planning stays well within the 4 s target either way. Asking for alternative transit routes adds no request and stays in the Essentials SKU, so it costs nothing extra.

- **Live Update Latency**

  - **Verification:** The test runs the real app, `GET /api/users/me/trips/:id/live/stream` endpoint, TransLink poller, request quota and test MongoDB, with only TransLink faked (by mocking `fetch`) and the poller and the stream's checks on a fake clock, so minutes of polling run in about a second. For each case it signs in a user, creates an active trip that rides the 99 and then walks, and opens the trip's stream once, as Navigation does. The fake TransLink then publishes a change: a new 300 s delay on the trip's run in one test, and a new alert on its line in the other. To measure the worst case rather than one lucky timing, each test publishes the change at 10 points in the poller's 30 s cycle (every 3 s), with the stream's 5 s checks 0, 1, 2.5 and 4 s out of step with the poller (another rider's trip started the polling earlier), which is 40 runs per test. Each run measures the time from TransLink publishing the change to the event that pushes it, and checks every event is `live: true`. The test prints the worst and mean latency over the 40 runs, and passes only if the worst is at most 60 s. The expected worst case is a change published just after a poll, fetched by the next poll and pushed at the stream's next check, about 30 + 5 s.
  - **Log Output**
    <!-- TODO: paste the output of ./scripts/run-backend-nfr-tests.sh (or .ps1) from the CP3 run here, with its date and commit -->
    ```
    NFR 3 delay: worst … s, mean … s over 40 phases
    NFR 3 alert: worst … s, mean … s over 40 phases
    ```

- **Planner under load (issue #89)**

  - **Verification:** One app instance serves 200 `POST /api/routes/plan` requests from 50 signed-in users on 50 client addresses, 4 each, with 20 in flight at a time. Google is stubbed at the fixture latencies above, and the all-users caps are raised in the environment, as an operator would for a load test, so the test measures the limits and the Google call cap under load rather than the caps. It logs requests per second, the median and 95th-percentile latency and the count of each status, and passes only if no request gets a `500`.
  - **Log Output** (2026-11-18, branch `server-db-robust`)
    ```
    Planner load: 200 plans in 2.8 s (70.9 per second); median 263.5 ms, p95 430.7 ms; statuses {"200":200}
    ```

- **Backup restore drill (issue #89)**

  - **Verification:** `scripts/backup-mongo.sh` dumped the local `trailmix` database, encrypted it to a throwaway gpg key and wrote it to a file instead of the bucket. The encrypted file didn't contain the stored user's email. `scripts/restore-mongo.sh` decrypted it into `trailmix_restore_drill`, and the document counts matched the source per collection. The drill database and the throwaway key were then deleted.
  - **Result** (2026-11-18): `sessions` 6 and 6, `trips` 4 and 4, `users` 1 and 1 (source and restored).
  - **Production drill:** The VM's first backup (`trailmix-2026-11-19T0408Z.archive.gz.gpg`, 14 KB) was restored from the bucket into `trailmix_restore_drill` on a key holder's laptop, then compared with production's counts taken right after, with the read-only backup user. The drill database was then deleted.
  - **Result** (2026-11-19, production and restored): `sessions` 6 and 6, `translink_quota` 0 and 0, `trips` 18 and 18, `usages` 0 and 0, `users` 5 and 5.

---

## 4. Front-end Test Specification

### 4.1. Location in Git of Front-end Test Suite:

`frontend/app/src/androidTest/java/com/example/cpen321application/e2e/` (run on the Pixel 9 API 36 emulator against a local backend started with `npm run dev`, with `RATE_LIMITS_DISABLED=true`)

The end-to-end tests are [`PlanTripTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/PlanTripTest.kt) (4 tests), [`BicyclePlanTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/BicyclePlanTest.kt) (6 tests, #88), [`PlanningPreferencesTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/PlanningPreferencesTest.kt) (2 tests), [`TripLifecycleTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/TripLifecycleTest.kt) (6 tests), [`ParkingSpotTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/ParkingSpotTest.kt) (4 tests) and [`CommuteProfileTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/CommuteProfileTest.kt) (8 tests). The last four, [`SaveParkingSpotTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/SaveParkingSpotTest.kt) (3 tests) and [`SearchPlacesTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/SearchPlacesTest.kt) (2 tests) share `support/E2eSupport.kt`, which is outside `e2e/` because the run script treats the first class in every file there as a test class. They drive the app through Compose testing against the real backend, Google Places and Google Routes, with nothing mocked. The other files in `e2e/` (`BackButtonTest`, `NavBarTest` and `QuestionnaireBackTest`) are UI integration tests that use stand-in screens and a fake backend, so they don't count as end-to-end tests and will move out of `e2e/`.

The instrumented tests outside `e2e/` aren't end-to-end tests either: `data/LiveUpdateParsingTest` parses the live update response, `data/PlanningBicycleApiTest` checks that Bike is sent in plan requests and read from saved preferences, and `ui/planning/` (`BicycleJourneyVisualsTest`, `BicyclePlanningIntegrationTest` and `ModesMenuTest`) checks the Planning and Trip Preview screens with fixed data.

**How to run them:**

1. Start MongoDB (`docker compose up -d mongo`) and, in `backend/`, the backend with `npm run dev`. Set `RATE_LIMITS_DISABLED=true` and, if needed, a raised `PLAN_DAILY_CAP` in `backend/.env` first. The Docker backend doesn't work here: it runs in production mode, which ignores `RATE_LIMITS_DISABLED`.
2. Start the Pixel 9 API 36 emulator, and install and open the debug app (`./scripts/run-frontend.sh` or `.\scripts\run-frontend.ps1`).
3. Sign in with a dedicated test account that has finished the questionnaire, not a personal one: before each test, every class except `BackButtonTest`, `NavBarTest` and `QuestionnaireBackTest` deletes all of the account's parking spots, cancels any active trip, resets its planning preferences and adds a car if it has none. The emulator must run API 30 or later, since the no-connection tests turn airplane mode on (and off again afterwards).
4. From the repository root, run `./scripts/run-frontend-e2e-tests.sh` (macOS / Linux) or `.\scripts\run-frontend-e2e-tests.ps1` (Windows), and press Enter when it asks whether you're signed in.

The tests grant location permission themselves, and after each test they clean up after it: `PlanTripTest` saves its own parking spot through the app and deletes it afterwards, puts back the car `noCarShowsTheProfileBanner` removes, and turns device location back on after `locationOffShowsChooseStartPoint`. `BicyclePlanTest` sets the account's default modes for each test and restores the saved planning preferences afterwards. `PlanningPreferencesTest` restores the saved preferences, `ParkingSpotTest` removes its spots, `CommuteProfileTest` puts back the profile and saves the old gas price again (with a new date), and `TripLifecycleTest` deletes the planned trips it saves and cancels any trip it leaves active. The trips it cancels stay in History, as every cancelled trip does, and don't count in the totals; the one trip `arrivingAtTheDestinationCompletesTheTrip` completes stays and does count. That test moves the emulator to the destination with mock GPS fixes and gives the real location back afterwards. `SaveParkingSpotTest` fills the account to 20 spots with dropped pins for one test and removes every spot it saved.

Unit tests for the app's logic are in `frontend/app/src/test/java/com/example/cpen321application/`. Sign-in routing and sign-out are covered by `AuthViewModelTest`, and the questionnaire and Profile by `QuestionnaireViewModelTest`, `ProfileViewModelTest` and `DecimalDigitsFieldTest`. The Map tab's search, parking spots, tapped places and location prompts are covered by `MapSearchViewModelTest`, `ParkingSpotsViewModelTest`, `LocationStateTest` and `ParkingSpotFormatTest`. Planning and Trip Preview are covered by `PlanningViewModelTest`, `PlanningFormatTest`, `PreviewFormatTest`, `PreviewGeometryTest` and `FakePlannerApiTest`. The trip lifecycle (issue #74) is covered by `TripHistoryViewModelTest` (save, start, the "End your current trip?" flow, end and delete), `TripTotalsTest`, `TripHistoryListTest` and `CommuteInsightsTest` (History's totals, list and insights), and `NavigationFormatTest` (the current leg, arriving, ending early and the Navigation text). Live updates (#87) are covered by `LiveUpdatesViewModelTest` (showing each pushed update, reconnecting with a back-off, falling back to scheduled times, and stopping), `SseReaderTest` (reading the stream's events) and `LiveFormatTest` (the live times, delays and alerts Navigation shows).

### 4.2. Tests

The test designs cover every use case of three features from Requirements_and_Design.md 3.4: **Multimodal Trip Planning** (use cases 9 to 13), **Parking Spots and Place Search** (14 to 17) and **Commute Profile** (4 to 8). Each lists the success scenario and the failure scenarios, and says why any step isn't automated.

**Feature: Multimodal Trip Planning**

- **Use Case: Plan Multimodal Trip** ([Requirements_and_Design.md, Use Case 1](Requirements_and_Design.md#uc1))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user searches for a destination on the Map tab and taps **Directions** on its place sheet. | Every test: type "Waterfront Station" into the search box, tap the first suggestion that contains it, wait for **Directions** on its sheet and tap it. |
    | 2. The app opens Planning with the user's location as the start, the default modes and longest walk, and **Leave now**. | Location permission is granted before the app opens, so the start is "Your location" (or "Choose start point" if the emulator has no location fix yet). The modes and longest walk keep the account's defaults. |
    | 3. The user changes the start, the modes, the longest walk, or sets **Arrive by**. | Every test except `locationOffShowsChooseStartPoint`: tap the start field and search for "University of British Columbia". In `plansUpToThreeRoutesAndPreviewsOne`, also tap **Leave now ▾**, **Tomorrow** and **Set**, and check the chip says "Arrive by … tomorrow". |
    | 4. The app sends the trip to the Planner. | Wait up to 30 s until the loading indicator is gone and either routes or "Couldn't reach the route service." show. |
    | 5. The Planner considers driving, transit, and Drive → Transit through nearby saved spots, then schedules, prices and ranks them. | `plansUpToThreeRoutesAndPreviewsOne` first saves "Metropolis at Metrotown" as a parking spot through its place sheet, so the Planner has a spot to switch at, and checks the no-spots banner doesn't show. |
    | 6. The app shows up to three routes labelled Cheapest, Fastest and Balanced. | Check there are 1 to 3 route rows labelled Cheapest, Fastest or Balanced, and that "Couldn't reach the route service." isn't shown. |
    | 2a. Location is off or unknown. | `locationOffShowsChooseStartPoint`: turn device location off with `cmd location set-location-enabled false` (keeping the permission, since revoking it would kill the test's process), relaunch the app, open Planning to Waterfront Station, check the start shows "Choose start point" and not "Your location", and turn location back on afterwards. |
    | 6 (no saved spots). Drive is on, but the user has no saved parking spots, so the app shows the banner with **Back to map**. | `driveWithNoParkingSpotsShowsTheBanner`: check the account has no saved spots, plan UBC to Waterfront Station, check "Save a parking spot to plan driving trips" shows, tap **Back to map**, and check **Directions** (the destination's place sheet) shows again. |
    | 6 (no car or gas price). Drive is on, but the gas price or car isn't set, so a banner asks to set it in Profile. | `noCarShowsTheProfileBanner`: on the Profile tab, tap the Vehicle section's **Edit**, answer **No** to "Do you drive?" and **Save**, then plan UBC to Waterfront Station and check "Add your car in Profile for accurate fuel costs" shows. The account's car is put back afterwards. A missing gas price isn't automated: the app can't clear one once it's set. |
    | 5a. No route exists for any allowed mode. | Not automated yet: Google finds a route between any two places the search offers in Metro Vancouver. |
    | 5b. Google Routes can't be reached, even after one retry. | Not automated yet: causing it needs a mocked backend, and these tests use the real one. Any run where it happens fails in the wait in step 4. The mocked backend tests of `POST /api/routes/plan` check the `503` itself. |

  <!-- TODO (CP3): replace this log with a run that includes locationOffShowsChooseStartPoint, noCarShowsTheProfileBanner and BicyclePlanTest -->
  - **Test Logs:** The run of `scripts/run-frontend-e2e-tests.sh` on 2026-11-04, at commit `4af7b06`, on the Pixel 9 emulator (API 36). The Docker and Gradle build output is trimmed. Gradle's console only prints totals, so each test's result below comes from the run's JUnit report in `frontend/app/build/outputs/androidTest-results/connected/debug/`.
    ```
    $ bash scripts/run-frontend-e2e-tests.sh
    ==> Starting backend (scripts/run-backend.sh) ...
     ✔ Image cpen321-project-backend       Built
     ✔ Container cpen321-project-mongo-1   Healthy
     ✔ Container cpen321-project-backend-1 Started
    ==> Backend is up. Stop with: docker compose down
    ==> Starting emulator 'Pixel_9' ...
    ==> Emulator ready.
    ==> Building and installing app...
    Installed on 1 device.
    BUILD SUCCESSFUL in 15s
    ==> Launching app...
    ==> Done. Sign in on the emulator to verify.
    ==> Running frontend E2E tests (com.example.cpen321application.e2e.BackButtonTest,com.example.cpen321application.e2e.NavBarTest,com.example.cpen321application.e2e.PlanTripTest,com.example.cpen321application.e2e.QuestionnaireBackTest) ...

    > Task :app:connectedDebugAndroidTest
    Starting 12 tests on Pixel_9(AVD) - 16
    Pixel_9(AVD) - 16 Tests 12/12 completed. (0 skipped) (0 failed)
    Finished 12 tests on Pixel_9(AVD) - 16

    BUILD SUCCESSFUL in 1m 26s
    ==> Frontend E2E tests finished.

    Results (JUnit report, 12 tests, 0 failures, 0 errors, 0 skipped):
    PASSED  PlanTripTest.driveWithNoParkingSpotsShowsTheBanner          14.79 s
    PASSED  PlanTripTest.plansUpToThreeRoutesAndPreviewsOne             18.14 s
    PASSED  BackButtonTest.backOnSignInExitsApp                          3.17 s
    PASSED  BackButtonTest.backOnMainExitsApp                            2.38 s
    PASSED  NavBarTest.barIsHiddenOnTheEditScreenAndBackReturnsToProfile 3.92 s
    PASSED  NavBarTest.tabKeepsItsPlaceWhenSwitchingAwayAndBack          4.12 s
    PASSED  NavBarTest.backFromHistoryOrProfileGoesToMap                 4.45 s
    PASSED  NavBarTest.opensOnMapWithMapSelected                         1.96 s
    PASSED  NavBarTest.historyTabShowsTheHistoryScreen                   2.35 s
    PASSED  QuestionnaireBackTest.keepGoingClosesTheDialog               2.26 s
    PASSED  QuestionnaireBackTest.signOutSignsOut                        2.45 s
    PASSED  QuestionnaireBackTest.backAgainClosesTheDialog               2.66 s
    ```

- **Use Case: Plan Multimodal Trip, with Bike** ([Requirements_and_Design.md, Use Case 1](Requirements_and_Design.md#uc1), #88)

  - **Expected Behaviors:** `BicyclePlanTest` runs the same success scenario with Bike among the modes. Each test first sets the account's default modes to Transit only, and restores its saved preferences afterwards.

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user searches for a destination on the Map tab and taps **Directions** on its place sheet. | Search for the test's destination (Waterfront Station, University of British Columbia or Vancouver Convention Centre), tap the first matching suggestion, and tap **Directions**. |
    | 2. The app opens Planning with the user's location as the start, the default modes and longest walk, and **Leave now**. | Location permission is granted before the app opens, so the start is "Your location" or "Choose start point". |
    | 3. The user changes the start, the modes, the longest walk, or sets **Arrive by**. | Tap the start field and search for the test's start. Open the modes menu and turn on **Bike** with Transit (`bikeAndTransit…`, `bikeToTransit…`, `transitToBike…`), turn on Bike and turn off Transit (`bicycleOnlyJourneyCanBePlannedAndDisplayed`), or switch between Drive only and Transit only (`driveOnlyAndTransitOnlyPlanningRemainAvailable`). |
    | 4. The app sends the trip to the Planner. | Wait up to 30 s until the loading indicator is gone and routes show, failing if "Couldn't reach the route service." shows. |
    | 5. The Planner considers the allowed modes, then schedules, prices and ranks the routes. | With Bike and Transit on, find a route whose row includes Bike and whose timeline has both a bicycle and a transit leg. |
    | 6. The app shows up to three routes labelled Cheapest, Fastest and Balanced. | Tap a route that includes Bike, and check Trip Preview: **Bike to …** and the green bicycle icon and leg on the timeline. For Bike → Transit, **Lock bike at …** comes before **Board at …**; for Transit → Bike, **Get off at …** comes before **Pick up bike at …**; for bicycle only, there is no **Get off at**. With Drive only and then Transit only, a Drive route and then a Transit route show. |
    | Saved Bike preference | `savedBikeAndTransitPreferencesAreRestoredAfterRelaunch`: save Bike and Transit as the default modes, relaunch the app, plan again without opening the modes menu, and check a Bike and Transit route still shows. |

  <!-- TODO (CP3): add the BicyclePlanTest results from the CP3 run -->
  - **Test Logs:** _see the CP3 run above_

- **Use Case: Preview Route** ([Requirements_and_Design.md, Use Case 2](Requirements_and_Design.md#uc2))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. In Planning, the user taps a route. | `plansUpToThreeRoutesAndPreviewsOne`: after planning (Use Case 1, steps 1–6), tap the first route row. |
    | 2. The app opens Trip Preview with the legs, the timeline from **Leave** to **Arrive at**, the costs, **Start** and **Save for later**. | Check **Start**, **Save for later** and a "Leave …" row show, then scroll the timeline to its last row and check "Arrive at …" shows. |
    | 3. The user taps a timeline row, and the map pans to that point. | Not automated yet: the map's camera isn't visible to Compose's test APIs. |
    | 4. The user taps Back, and the app returns to Planning with the same routes and arrive-by time, without planning again. | Tap **Back**, check the same number of route rows show, the chip still says "Arrive by … tomorrow", and no loading indicator shows (so no new plan was made). |
    | 2 (no line colour). A transit line has no colour from Google, so it's drawn in grey-blue. | Not automated yet: Google's colours can't be controlled without mocking. |
    | 2 (unknown parking cost). A parking spot's cost isn't known, so the timeline says "Parking cost unknown". | Not automated yet: the test's spot is saved without a cost, but whether the picked route uses it depends on Google's times. |
    | Failure scenarios | None: Trip Preview shows the routes Planning already has, so it makes no request that could fail. |

  - **Test Logs:** the same run as Plan Multimodal Trip above, since `plansUpToThreeRoutesAndPreviewsOne` covers both use cases.


- **Use Case: Set Planning Preferences** ([Requirements_and_Design.md 3.4, use case 10](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. In Planning, the user opens **Walk ≤ N min ▾** and picks a longest walk. | `aChosenMaxWalkBecomesTheDefault`: plan from UBC to Waterfront Station and wait for the plan, so the saved preferences have loaded, then open the chip and pick a walk that isn't the saved one. |
    | 2. The app plans again with it and saves it as the user's default. | Wait until the backend's saved `maxWalkMinutes` is the new walk. |
    | 3. The next Planning starts from the saved default. | Close and relaunch the app, plan again, and check the chip shows the new walk. The saved preferences are put back afterwards. |
    | Default modes | Not automated through the app: no screen saves the default modes. `BicyclePlanTest.savedBikeAndTransitPreferencesAreRestoredAfterRelaunch` saves them through the backend and checks that Planning uses them. |
    | Failure: there is no connection when the walk is chosen, so the trip uses it but it isn't saved. | `aMaxWalkChosenWithNoConnectionIsNotSaved`: plan, turn airplane mode on, pick a new walk and check the chip shows it, turn airplane mode off, check the backend still has the old walk, then relaunch and check Planning starts from the old walk. |

  <!-- TODO (CP3): add the PlanningPreferencesTest results from the CP3 run -->
  - **Test Logs:** _see the CP3 run_

- **Use Case: Save Trip for Later** ([Requirements_and_Design.md 3.4, use case 12](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. In Trip Preview, the user taps **Save for later**. | `saveForLaterAddsAPlannedTripToHistory`: plan from UBC to Waterfront Station, open the first route, and tap **Save for later**. |
    | 2. The app saves the route as a planned trip and shows "Saved to History". | Wait for "Saved to History", and check the backend has exactly one new trip, `PLANNED`. |
    | 3. The trip shows in History with **Start** and **Delete**. | Open the History tab and check a trip to Waterfront Station shows with **Start** and **Delete**. The trip is deleted afterwards. |
    | Failure: there is no connection, so the app shows "Couldn't update the trip. Check your connection and try again." and stays in Trip Preview. | `saveForLaterWithNoConnectionShowsTheMessage`: open a route, turn airplane mode on, tap **Save for later**, check the message shows and **Save for later** is still on screen, then turn airplane mode off and check the backend has no new trip. |

  <!-- TODO (CP3): add the TripLifecycleTest results from the CP3 run -->
  - **Test Logs:** _see the CP3 run_

- **Use Case: Navigate Trip** ([Requirements_and_Design.md, Use Case 3](Requirements_and_Design.md#uc3))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user taps **Start** in Trip Preview, or on a planned trip in History. | `startNavigatesTheTripAndEndingEarlyCancelsIt`: plan from UBC to Waterfront Station, open the first route, and tap **Start**. Starting from History isn't automated. |
    | 2. The app saves the trip as active and opens Navigation, which it also reopens if the app is closed during the trip. | Wait for Navigation's **End** button and "Trip started", and check the backend has one new `ACTIVE` trip. Reopening after the app is closed isn't automated. |
    | 3. The top card shows the next turn, or what to board and where to get off. | Not automated: the text depends on Google's route and the emulator's location. |
    | 4. At the end of a leg, the app moves to the next one. | Tap **Next leg** until it's gone, on the last leg. Moving on by GPS along every leg isn't automated: it would need a mock fix at each leg's end, and the arrival test below already checks that GPS fixes drive Navigation. |
    | 5. At the destination, the app completes the trip and shows "You've arrived". | `arrivingAtTheDestinationCompletesTheTrip`: start the trip, tap **Next leg** to the last leg, send mock GPS fixes about 44 m and 22 m south of the destination and then on it, wait for "You've arrived", tap **Done**, and check the Map tab returns and the backend has the trip `COMPLETED`. |
    | 6. TransLink's delays and alerts update the trip. | Not automated: TransLink's live data can't be controlled end to end. The backend's stream tests and the NFR 3 test cover it. |
    | 2a. The user already has an active trip, so the app asks "End your current trip?", and **Keep current trip** changes nothing. | `startWhileAnotherTripIsActiveAsksToEndIt`: save the route for later, make that trip active through the backend (as another device would), tap **Start**, check "End your current trip?" shows, tap **Keep current trip**, and check the app stays in Trip Preview and the backend still has only that trip active. **End and start** isn't automated. |
    | 2b. There is no connection, so the app shows "Couldn't update the trip. Check your connection and try again." | `startWithNoConnectionShowsTheMessage`: open a route, turn airplane mode on, tap **Start**, check the message shows, **Start** is still on screen and Navigation didn't open, then turn airplane mode off and check the backend has no new trip. |
    | 3a. Location permission is off, so each leg shows without turns, with **Next leg**. | Skipped: instrumented tests run in the app's own process, and Android kills that process when its location permission is revoked, so the test would end itself. |
    | 4a. GPS puts the user in the wrong place, so they tap **Next leg**. | Step 4's **Next leg** taps. |
    | 5a. The user taps **End** away from the destination, and the app asks "End trip early?". | `startNavigatesTheTripAndEndingEarlyCancelsIt`: tap **End**, check "End trip early?" shows, tap **Keep going** and check Navigation is still open, then tap **End** and **End trip**, wait for "Trip cancelled" and the Map tab, and check the backend has the trip `CANCELLED`. |
    | 6a. TransLink's live data isn't available, so the app shows "Scheduled times, not live". | Not automated, as in step 6. |

  - **Test Logs:** _see the CP3 run_

**Feature: Parking Spots and Place Search**

- **Use Case: Search Places** ([Requirements_and_Design.md 3.4, use case 14](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user types in the Map tab's search box, and the app suggests places. | Every end-to-end test above and below: type the place's name and wait for a suggestion that contains it. |
    | 2. The user picks a suggestion, or taps a place on the map, and the app opens its sheet. | Tap the first matching suggestion and wait for **Directions** on its sheet. Tapping a place on the map isn't automated: the map's labels aren't visible to Compose's test APIs. |
    | Failure: Google Places finds nothing, so the app shows "No places found". | `SearchPlacesTest.aSearchWithNoMatchesSaysSo`: type letters no place is called, check "No places found" shows and no suggestion does. |
    | Failure: Google Places can't be reached, so the app shows "Couldn't search. Check your connection." with **Retry**. | `SearchPlacesTest.aSearchWithNoConnectionOffersRetry`: turn airplane mode on, search for Waterfront Station, check the message shows, turn airplane mode off, tap **Retry**, and check Waterfront Station is suggested. |

  - **Test Logs:** _see the CP3 run_

- **Use Case: Save Parking Spot** ([Requirements_and_Design.md, Use Case 4](Requirements_and_Design.md#uc4))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user searches for a place, taps a place on the map, or long-presses the map. | Every `ParkingSpotTest` test, and `PlanTripTest.plansUpToThreeRoutesAndPreviewsOne`: search for "Metropolis at Metrotown" and pick it. Tapping or long-pressing the map isn't automated: the map isn't visible to Compose's test APIs. |
    | 2. The app opens the place's sheet, and the user taps **Save as parking spot**. | Tap **Save as parking spot**. |
    | 3. The user enters a name, an optional cost and the overnight rule, and taps **Save**. | Enter the test spot's name and tap **Save**, with no cost and overnight allowed. |
    | 4. The app saves the spot, shows "Parking spot saved", and draws a P marker. | Wait for **Remove parking spot** on the sheet, which only a saved spot has. The P marker isn't checked: map markers aren't visible to Compose's test APIs. |
    | 3a. The name is blank or the cost is invalid. | Not automated when saving. `ParkingSpotTest.aBlankNameCantBeSaved` checks the same rule in the edit dialog. |
    | 4a. The user already has 20 parking spots. | `SaveParkingSpotTest.aTwentyFirstSpotIsRefused`: fill the account to 20 spots with dropped pins through the backend, launch the app, open Metropolis at Metrotown and tap **Save as parking spot**, check "You can save up to 20 parking spots. Remove one first." shows and no dialog opens, and check the backend still has 20 spots. |
    | 4b. The place is already one of the user's spots. | `SaveParkingSpotTest.aPlaceAlreadySavedIsRefused`: learn the place's Google ID by saving it once through the app and removing it, relaunch, open the place's sheet, save the same place through the backend (as another device would), then tap **Save as parking spot** and **Save**, check "This place is already one of your parking spots." shows with the dialog still open, and check the backend has only the other device's spot. (The app hides **Save as parking spot** for a place it already knows is saved, so only a save from another device reaches this.) |
    | 4c. There is no connection. | `SaveParkingSpotTest.savingWithNoConnectionKeepsTheDialogOpen`: open the save dialog and enter a name, turn airplane mode on, tap **Save**, check "Couldn't save. Check your connection and try again." shows with the dialog still open, then turn airplane mode off and check the backend saved nothing. |

  - **Test Logs:** _see the CP3 run_

- **Use Case: Edit Parking Spot** ([Requirements_and_Design.md 3.4, use case 16](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On a saved spot's sheet, the user taps **Edit**. | `editingASpotSavesItsNewDetails`: save the test spot (Save Parking Spot, steps 1 to 4), tap **Edit** on its sheet, and wait for "Edit parking spot". |
    | 2. The user changes the name, cost or overnight rule and taps **Save**. | Replace the name, enter a cost of 3, pick **per hour**, and tap **Save**. |
    | 3. The app saves the spot and its sheet shows the new details. | Wait for the new name on the sheet, check the dialog closed and "$3.00 per hour" shows, and check the backend has the new name, 300 cents and `HOUR`. The spot is removed afterwards. |
    | Failure: the name is blank or the cost is invalid, so the field is marked and **Save** stays disabled. | `aBlankNameCantBeSaved`: clear the name, check "Enter a name" shows and **Save** is disabled, tap **Cancel**, and check the backend still has the old name. An invalid cost isn't automated. |

  <!-- TODO (CP3): add the ParkingSpotTest results from the CP3 run -->
  - **Test Logs:** _see the CP3 run_

- **Use Case: Remove Parking Spot** ([Requirements_and_Design.md 3.4, use case 17](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On a saved spot's sheet, the user taps **Remove parking spot**, or **Remove** on a P marker's sheet. | `removingASpotDeletesIt`: save the test spot, then tap **Remove parking spot**. Opening a P marker's sheet isn't automated. |
    | 2. The app asks "Remove this parking spot?", and the user taps **Remove**. | Check the dialog shows and tap **Remove**. |
    | 3. The app removes the spot, shows "Parking spot removed", and the sheet offers **Save as parking spot** again. | Wait for "Parking spot removed" and **Save as parking spot**, and check the backend no longer has the spot. |
    | Failure: there is no connection, so the app shows "Couldn't remove. Check your connection and try again." and the spot stays. | `removingWithNoConnectionKeepsTheSpot`: turn airplane mode on, remove the spot, check the message shows and **Remove parking spot** is still on the sheet, then turn airplane mode off and check the backend still has the spot. |

  - **Test Logs:** _see the CP3 run_

**Feature: Commute Profile**

- **Use Case: Complete Questionnaire** ([Requirements_and_Design.md 3.4, use case 4](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:** No end-to-end test, deliberately. The app opens the questionnaire only right after the first sign-in of an account that has never finished it (`profileComplete` is false), and finishing it can't be undone: the backend sets `profileComplete` for good, and only deleting the account starts over. So each run would need a brand-new Google account signed in by hand, which is neither repeatable nor automatic, and the shared test account has finished it already. The questionnaire's screens are shared with Edit vehicle and Edit transit, whose end-to-end tests above cover the same fields, rules and save. `QuestionnaireBackTest` checks its Back button with a stand-in backend, and `QuestionnaireViewModelTest` unit-tests its answers and errors.

- **Use Case: View Profile** ([Requirements_and_Design.md 3.4, use case 5](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user opens the Profile tab. | `profileShowsTheSavedCommuteDetails`: tap **Profile**. |
    | 2. The app shows the user's name and email, car, transit fare and last gas price. | Check the backend's name, email, car make and model, fuel use, fare, and last gas price (or "Not set") each show, formatted as the app formats them. |
    | Failure: the profile can't load, so the app shows "Couldn't load your profile." with **Retry**. | `profileWithNoConnectionOffersRetry`: turn airplane mode on before Profile first opens, tap **Profile**, check the message shows, turn airplane mode off, tap **Retry**, and check the profile loads. |

  <!-- TODO (CP3): add the CommuteProfileTest results from the CP3 run -->
  - **Test Logs:** _see the CP3 run_

- **Use Case: Edit Vehicle** ([Requirements_and_Design.md 3.4, use case 6](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps the Vehicle section's **Edit**. | `PlanTripTest.noCarShowsTheProfileBanner`: tap **Profile**, then the Vehicle section's **Edit**. |
    | 2. The user answers "Do you drive?" and, for Yes, the car's make, model, colour and fuel use, and taps **Save**. | Answer **No** and tap **Save**. Choosing another car isn't automated. |
    | 3. The app saves it, and Profile shows the new answer. | Wait for "You don't drive" on Profile. The car is put back afterwards. |
    | Failure: a required answer is missing or invalid, so it's marked and nothing is saved. | `CommuteProfileTest.aBlankFuelConsumptionCantBeSaved`: open Edit vehicle, delete the fuel consumption, tap **Save**, check "Required" shows and the screen stays open, check the backend's car hasn't changed, then go Back and **Discard**. |
    | Failure: there is no connection, so the app shows "Couldn't save. Check your connection and try again." | `CommuteProfileTest.savingTheVehicleWithNoConnectionShowsTheMessage`: open Edit vehicle, turn airplane mode on, tap **Save**, check the message shows and the screen stays open, then turn airplane mode off and check the backend's car hasn't changed. |

  - **Test Logs:** the same run as Plan Multimodal Trip above, and the CommuteProfileTest results from the CP3 run.

- **Use Case: Edit Transit** ([Requirements_and_Design.md 3.4, use case 7](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps the Transit section's **Edit**. | `editingTransitSavesTheNewFare`: tap **Profile**, then the Transit section's **Edit**, and wait for "How do you usually pay for transit?". |
    | 2. The user picks how they pay (and the zones of an adult monthly pass) and taps **Save**. | Pick **U-Pass BC** (or **Tap a credit/debit card or phone** if the account already has U-Pass) and tap **Save**. |
    | 3. The app saves it, and Profile shows the new fare. | Wait for the edit screen to close, check the new fare shows on Profile, and check the backend has the new fare type. The profile is put back afterwards. |
    | Failure: an adult monthly pass has no zones, so the app shows "Please choose an option" and saves nothing. | `aMonthlyPassWithoutZonesCantBeSaved`: set the account's fare to contactless through the backend, open Edit transit, pick **Adult monthly pass** without zones, tap **Save**, check "Please choose an option" shows and the screen stays open, check the backend still has contactless, then go Back and **Discard**. |

  - **Test Logs:** _see the CP3 run_

- **Use Case: Update Gas Price** ([Requirements_and_Design.md 3.4, use case 8](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps **Update** next to Last gas price, which drivers have. | `updatingTheGasPriceSavesIt`: tap **Profile**, then **Update**, and wait for the "Price (¢/L)" field. |
    | 2. The user types a price from 50.0 to 400.0 ¢/L and taps **Save**. | Delete the saved price digit by digit, type 1, 8, 9 and 9 (189.9 ¢/L), and tap **Save**. |
    | 3. The app saves it with today's date, and Profile shows it. | Wait for "189.9 ¢/L, updated …", check the dialog closed, and check the backend has 189.9. The old price is saved again afterwards. |
    | Failure: the price is outside 50.0 to 400.0 ¢/L, so the app shows "Enter a price between 50.0 and 400.0" and the dialog stays open. | `aGasPriceOutOfRangeIsRejected`: type 30.0, tap **Save**, check the message shows and the dialog stays open, and check the backend's price hasn't changed. |

  - **Test Logs:** _see the CP3 run_
