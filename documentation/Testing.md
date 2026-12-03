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
| 2026-12-01        | 2.1.1, 2.1.4, 2.2, 3.1, 4.1, 4.2 | Test review (issue #90): every back-end test now traces to a use case step, a non-functional requirement or an interface rule (new 2.1.4, with the table, the counts before and after, and what was removed and why). Removed unit tests that repeated API tests, merged trip-save validation tests that checked the same rule, replaced assertions on internal database calls with checks of the stored data, and grouped and annotated the bicycle Planner tests. The unit and NFR tests now run in GitHub Actions. Fixed the line links that had moved and listed the three unit test files that were missing. Added the View Trip History end-to-end test, moved the three fake-backend UI tests out of `e2e/`, and said which scenarios are still checked by hand and why |
| 2026-12-01        | 2.1.4, 4.1, 4.2 | Rebased the test review (issue #90) onto PR #109. Where both changed the same test, #109's version was kept. The review's own Navigate Trip and Save Parking Spot end-to-end tests were dropped, since #109's `TripLifecycleTest`, `SaveParkingSpotTest` and `ParkingSpotTest` cover the same use cases, and `TripHistoryTest` now uses #109's shared `E2eApp`. 2.1.4 lists #109's new back-end tests and compares coverage with `main` at `295bb3f`; 4.2 adds View Trip History, mapped to the use case's current steps |
| 2026-12-02        | 2.1.1, 2.1.4, 4.1, 4.2 | Brought the spec up to the code on `main`: removed `planning-modes.test.ts`, which the review deleted, from 2.1.1; added PR #108's four cancellation tests to the 2.1.4 table and fixed its line links that had moved; cited Plan Multimodal Trip's failure scenarios by their current numbers (5a, 5b); and said the timetabled test's clock is now in 2037. In 4.1, every `e2e/` class resets the account, the shared-support sentence counts three classes, and `TripProgressParsingTest` and `CancelledTripSummaryTest` are listed. The Bike rows in 4.2 also accept the bike-aboard rows |
| 2026-12-02        | 2.1.1, 2.1.4 | The per-address hourly and per-user daily plan limits can be raised in `backend/.env` (`PLAN_HOURLY_LIMIT_PER_ADDRESS`, `PLAN_DAILY_LIMIT_PER_USER`) for testing days. Added API tests that both follow the environment and that an invalid value stops the backend from starting, and fixed the plan-limit line links that moved |
| 2026-12-02        | 2.1.4 | Updated the line links into `gtfs-rt-decoder.test.ts` and `live-updates.test.ts`, which moved when their fixture helper was inlined to fix a Codacy issue |
| 2026-12-03        | 2.1.2, 2.2, 2.3, 2.4, 2.5, 2.6, 3.1, 3.2 | Final back-end run for CP3 on the last code commit on `main` (#115). Updated the commit, the coverage and its HTML report screenshots, and listed every line and branch the API tests don't reach, including the live update, bicycle and encryption files added since CP2, with the unit tests that run them. Replaced the NFR logs with this run's, including NFR 3's first log, and fixed its line link |
| 2026-12-03        | 4.1, 4.2 | CP3 front-end end-to-end run of all 38 tests on the API 37 emulator against a local backend, with each use case's results. 35 passed, `locationOffShowsChooseStartPoint` failed once and passed on a rerun, `aSearchWithNoConnectionOffersRetry` failed in both runs (cause not known yet), and `accountWithoutTripsSaysNoTripsYet` was skipped as designed. The run steps now say to point `API_BASE_URL` at the local backend and to start it before the script |

---

## 2. Back-end Test Specification: APIs

### 2.1. Locations of Back-end Tests and Instructions to Run Them

#### 2.1.1. Tests

Unit tests for the back end's own logic are in `backend/tests/unit/`. Run them with `cd backend; npm test -- tests/unit/`. They cover the team's own algorithms where the API tests can't cheaply reach every case (see 2.1.4); behaviour the use cases describe is tested once, through the API.

| **File** | **What it tests** |
| -------- | ----------------- |
| `planner.core.test.ts` | The Planner's candidate selection, lower bounds and pruning, scheduling, pricing, ranking and choice between alternative transit routes |
| `planner.google.service.test.ts` | Taking a transit route's departure and arrival from its timetable plus the walks around it, and the fallback without a timetable (#107) |
| `planner.replacements.test.ts` | Choosing at most three on-time replacements for a picked route that fails its detailed check, best for its label first (#107) |
| `bike-on-transit.test.ts` | Whether a bike may ride aboard a train: TransLink's Expo and Millennium Line rush-hour ban, read from the headsign (#107) |
| `bike-station.service.test.ts` | Ranking stations for Bike → Transit and Transit → Bike by cycling distance and detour, and finding them in the seeded TransLink station list (#88) |
| `transit-zones.test.ts` | Counting the fare zones a transit route crosses |
| `route-legs.test.ts` | Merging a route's walking legs and joining their polylines |
| `bc-time.test.ts` | B.C.'s calendar day at a fixed UTC-7, independent of the runtime's time zone data (#87) |
| `gtfs-rt-decoder.test.ts` | Decoding TransLink's GTFS-Realtime trip updates and alerts, including saved real feeds in `tests/fixtures/translink/` (#87) |
| `live-feeds.test.ts` | The TransLink poller: polling every 30 s only while a trip asks, and backing off after `429` or `403` (#87) |
| `live-match.test.ts` | Matching a trip's transit legs to TransLink's live runs and stops, using the committed GTFS files in `src/data/` (#87) |
| `live-updates.test.ts` | Building the live update for a trip's legs and alerts, and the scheduled fallback (#87) |
| `field-crypto.test.ts` | Encrypting and decrypting individual fields with authenticated encryption (issue #89) |

`backend/tests/no-mock/translink-quota.test.ts` tests the daily TransLink request cap (`reserveTranslinkRequest`) against the real test database, so it runs with the unmocked API tests. It tests an internal function rather than an endpoint, so it isn't in the table below.

| **Interface** | **Describe Group Location, No Mocks** | **Describe Group Location, With Mocks** | **Mocked Components** |
| ------------- | ------------------------------------- | --------------------------------------- | --------------------- |
| **POST /api/auth/google** | [`backend/tests/no-mock/auth.google.test.ts#L10`](../backend/tests/no-mock/auth.google.test.ts#L10) | [`backend/tests/mock/auth.google.test.ts#L34`](../backend/tests/mock/auth.google.test.ts#L34) | Google ID token verification (`OAuth2Client.verifyIdToken`), User DB, Session DB |
| **POST /api/auth/sign-out** | [`backend/tests/no-mock/auth.sign-out.test.ts#L12`](../backend/tests/no-mock/auth.sign-out.test.ts#L12) | [`backend/tests/mock/auth.sign-out.test.ts#L19`](../backend/tests/mock/auth.sign-out.test.ts#L19) | Session DB |
| **GET /api/users/me** | [`backend/tests/no-mock/users.me.test.ts#L11`](../backend/tests/no-mock/users.me.test.ts#L11) | [`backend/tests/mock/users.me.test.ts#L20`](../backend/tests/mock/users.me.test.ts#L20) | Session DB, User DB |
| **GET /api/users/me/trips** | [`backend/tests/no-mock/users.trips.test.ts#L14`](../backend/tests/no-mock/users.trips.test.ts#L14) | [`backend/tests/mock/users.trips.test.ts#L19`](../backend/tests/mock/users.trips.test.ts#L19) | Trip DB |
| **POST /api/users/me/trips** | [`backend/tests/no-mock/users.trips-save.test.ts#L39`](../backend/tests/no-mock/users.trips-save.test.ts#L39) | [`backend/tests/mock/users.trips-save.test.ts#L20`](../backend/tests/mock/users.trips-save.test.ts#L20) | Trip DB |
| **PATCH /api/users/me/trips/:id** | [`backend/tests/no-mock/users.trips-update.test.ts#L22`](../backend/tests/no-mock/users.trips-update.test.ts#L22) | [`backend/tests/mock/users.trips-update.test.ts#L29`](../backend/tests/mock/users.trips-update.test.ts#L29) | Trip DB |
| **DELETE /api/users/me/trips/:id** | [`backend/tests/no-mock/users.trips-delete.test.ts#L15`](../backend/tests/no-mock/users.trips-delete.test.ts#L15) | [`backend/tests/mock/users.trips-delete.test.ts#L29`](../backend/tests/mock/users.trips-delete.test.ts#L29) | Trip DB |
| **PUT /api/users/me/profile** | [`backend/tests/no-mock/users.profile.test.ts#L32`](../backend/tests/no-mock/users.profile.test.ts#L32) | [`backend/tests/mock/users.profile.test.ts#L21`](../backend/tests/mock/users.profile.test.ts#L21) | User DB |
| **PUT /api/users/me/gas-price** | [`backend/tests/no-mock/users.gas-price.test.ts#L11`](../backend/tests/no-mock/users.gas-price.test.ts#L11) | [`backend/tests/mock/users.gas-price.test.ts#L19`](../backend/tests/mock/users.gas-price.test.ts#L19) | User DB |
| **DELETE /api/users/me** | [`backend/tests/no-mock/users.delete.test.ts#L17`](../backend/tests/no-mock/users.delete.test.ts#L17) | [`backend/tests/mock/users.delete.test.ts#L23`](../backend/tests/mock/users.delete.test.ts#L23) | User DB, Trip DB, Session DB, Google ID token verification (`OAuth2Client.verifyIdToken`, to sign in again after deleting) |
| **GET /api/users/me/trips/:id/live/stream** | [`backend/tests/no-mock/users.trips-live-stream.test.ts#L28`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L28) | [`backend/tests/mock/users.trips-live-stream.test.ts#L64`](../backend/tests/mock/users.trips-live-stream.test.ts#L64) (the first event), [`#L310`](../backend/tests/mock/users.trips-live-stream.test.ts#L310) (pushing updates) | TransLink GTFS-Realtime feeds (`fetch`), TransLink quota DB, Trip DB, the poller's clock |
| **GET /api/users/me/parking-spots** | [`backend/tests/no-mock/users.parking-spots.test.ts#L16`](../backend/tests/no-mock/users.parking-spots.test.ts#L16) | [`backend/tests/mock/users.parking-spots.test.ts#L39`](../backend/tests/mock/users.parking-spots.test.ts#L39) | User DB |
| **POST /api/users/me/parking-spots** | [`backend/tests/no-mock/users.parking-spots.test.ts#L62`](../backend/tests/no-mock/users.parking-spots.test.ts#L62) | [`backend/tests/mock/users.parking-spots.test.ts#L73`](../backend/tests/mock/users.parking-spots.test.ts#L73) | User DB |
| **PUT /api/users/me/parking-spots/:id** | [`backend/tests/no-mock/users.parking-spots.test.ts#L275`](../backend/tests/no-mock/users.parking-spots.test.ts#L275) | [`backend/tests/mock/users.parking-spots.test.ts#L108`](../backend/tests/mock/users.parking-spots.test.ts#L108) | User DB |
| **DELETE /api/users/me/parking-spots/:id** | [`backend/tests/no-mock/users.parking-spots.test.ts#L364`](../backend/tests/no-mock/users.parking-spots.test.ts#L364) | [`backend/tests/mock/users.parking-spots.test.ts#L164`](../backend/tests/mock/users.parking-spots.test.ts#L164) | User DB |
| **GET /api/vehicles/makes** | [`backend/tests/no-mock/vehicles.test.ts#L14`](../backend/tests/no-mock/vehicles.test.ts#L14) | _None: nothing external can fail_ | _None_ |
| **GET /api/vehicles/makes/:make/models** | [`backend/tests/no-mock/vehicles.test.ts#L43`](../backend/tests/no-mock/vehicles.test.ts#L43) | _None: nothing external can fail_ | _None_ |
| **GET /health** | [`backend/tests/no-mock/health.test.ts#L10`](../backend/tests/no-mock/health.test.ts#L10), [`backend/tests/no-mock/database-down.test.ts#L31`](../backend/tests/no-mock/database-down.test.ts#L31) | _None: the outage is real, see the next rows_ | _None_ |
| **Rate limits, every `/api` endpoint** (issue #89) | [`backend/tests/no-mock/rate-limits.test.ts#L23`](../backend/tests/no-mock/rate-limits.test.ts#L23) (per user, sign-in, per address) | [`backend/tests/mock/routes.plan-limits.test.ts#L67`](../backend/tests/mock/routes.plan-limits.test.ts#L67) (plan limits and caps) | Google Routes API (`fetch`), the clock (`Date` only) |
| **Google calls from `POST /api/routes/plan`** (issue #89) | _None: Google must be faked to control its speed and errors_ | [`backend/tests/mock/routes.plan-google.test.ts#L43`](../backend/tests/mock/routes.plan-google.test.ts#L43) | Google Routes API (`fetch`) |
| **MongoDB unreachable, every signed-in endpoint** (issue #89) | [`backend/tests/no-mock/database-down.test.ts#L31`](../backend/tests/no-mock/database-down.test.ts#L31) (a real disconnect and reconnect) | [`backend/tests/mock/database-down.test.ts#L37`](../backend/tests/mock/database-down.test.ts#L37) | Session DB, User DB (network and server-selection errors) |
| **Session expiry, every signed-in endpoint** (issue #89) | [`backend/tests/no-mock/sessions.expiry-indexes.test.ts#L10`](../backend/tests/no-mock/sessions.expiry-indexes.test.ts#L10) (expiry indexes) | [`backend/tests/mock/auth.session-expiry.test.ts#L36`](../backend/tests/mock/auth.session-expiry.test.ts#L36) | Google ID token verification (`OAuth2Client.verifyIdToken`), the clock (`Date` only) |
| **User data at rest, every endpoint that saves user data** (issue #89) | [`backend/tests/no-mock/encryption-migration.test.ts#L75`](../backend/tests/no-mock/encryption-migration.test.ts#L75) (data saved before encryption, and the migration) | [`backend/tests/mock/encryption-at-rest.test.ts#L54`](../backend/tests/mock/encryption-at-rest.test.ts#L54) | Google ID token verification (`OAuth2Client.verifyIdToken`) |
| **POST /api/routes/plan** | [`backend/tests/no-mock/routes.plan.test.ts#L28`](../backend/tests/no-mock/routes.plan.test.ts#L28) | [`backend/tests/mock/routes.plan.test.ts#L571`](../backend/tests/mock/routes.plan.test.ts#L571) | Google Routes API (`fetch`), User DB for saved parking spots |
| **PUT /api/users/me/planning-preferences** | [`backend/tests/no-mock/users.planning-preferences.test.ts#L12`](../backend/tests/no-mock/users.planning-preferences.test.ts#L12) | [`backend/tests/mock/users.planning-preferences.test.ts#L19`](../backend/tests/mock/users.planning-preferences.test.ts#L19) | User DB |

"No mocks" tests run against a real MongoDB (the same `mongo:7.0` image deployed on the VM). The sign-in tests that need Google to accept a token are in the mocked group, because automated tests can't get a real Google ID token. Every other test signs users in by adding a user and session straight to the test database (`backend/tests/helpers/auth.ts`), so it doesn't need Google.

The stream tests start the app on a local port and read the stream with Node's `http` client (`backend/tests/helpers/live-stream.ts`), since supertest waits for a response to end and a stream doesn't. The unmocked `GET /api/users/me/trips/:id/live/stream` tests run with no TransLink API key (`tests/setup/env.ts` clears it, so no test can use a real key from `backend/.env`), so every first event is the scheduled fallback with `live: false`. They also check that the update lists no legs once the transit is done, that a bad `fromLeg` gets `400`, a planned or completed trip `409`, another user's or an unknown trip `404`, and that a session is required. The mocked tests fake TransLink's feeds by mocking `fetch`. The first group checks the first event: live times and alerts, a run TransLink cancelled, sharing one poll between connections, polling only alerts once no transit leg is left, TransLink refusing a feed (`429`, `403`) or failing (`500`, a network error), the daily request cap, no API key, database failures while counting a request or loading the trip, and that the API key is never logged or returned. The second group runs the poller and the stream's checks on a fake clock: the first update comes as soon as the stream opens, a new delay is pushed without the app asking, nothing but a heartbeat every 20 s is sent while the update is unchanged, the stream's timer is cleared when the app disconnects (and the poller stops polling TransLink within its 2-minute window), and the stream ends when the trip is completed elsewhere or a check fails.

The bicycle Planner tests (#88) are the describe group "Mocked: POST /api/routes/plan bicycle routes" at [`backend/tests/mock/routes.plan.test.ts#L222`](../backend/tests/mock/routes.plan.test.ts#L222): bicycle only (its time doesn't count toward the longest walk), a bicycle route over the distance limit, Bike → Transit (including a farther station winning on total time and a station route over the limit), and Transit → Bike with its retrieval buffer and zero bicycle cost. The groups at [`#L1500`](../backend/tests/mock/routes.plan.test.ts#L1500) and [`#L1557`](../backend/tests/mock/routes.plan.test.ts#L1557) cover transit-only alternatives and bikes at transit stops.

The vehicle list endpoints have no mocked group. Their data is `backend/src/data/vehicles.json`, a file in the repo loaded once at startup, so beyond the session check (already covered by the mocked `GET /api/users/me` tests) there is nothing external that can fail.

#### 2.1.2. Commit Hash Where Tests Run

`ea7b86ea53bba9f26f45627185f4069d421eac2b`

This is the last commit on `main` that changes code, the merge of the Codacy fixes (#115). The GitHub Actions run in 2.2 ran on it. The coverage in 2.3 to 2.6 and the NFR logs in 3.2 come from a local run on 2026-12-03 (Windows, Node 22.21.0) at `5085fa1`, which only changes documentation and the README after it.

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

#### 2.1.4. Test Review: What Each Test Checks (issue #90)

For M3, every back-end test was checked against the specification in [Requirements_and_Design.md](Requirements_and_Design.md): the formal use cases (3.5), the use cases they belong to (3.4), the non-functional requirements (3.7), and the interfaces and their errors (4.1). The review followed three rules:

- **A behaviour the spec describes is tested once, through the API.** The mocked and unmocked API tests call the endpoints the app calls, so they test what the user sees, and they are the runs whose coverage counts here. A unit test that repeats an API test's input and check was removed ([Google, "Prefer Testing Public APIs Over Implementation-Detail Classes"](https://testing.googleblog.com/2015/01/testing-on-toilet-prefer-testing-public.html)).
- **Unit tests stay for the team's own logic the API can't cheaply reach**, such as pruning and its lower bounds, ranking ties, fares by zone, decoding TransLink's feeds and matching their runs, and the encryption helpers. That is where a class "is complex enough that testing the public API can't reveal its problems" (same source).
- **Mocks stand in only for what the team doesn't control** (Google, TransLink, Google sign-in, and MongoDB failing), and tests check results (the status, the body, and what is stored), not which internal calls ran. Assertions on the call counts and arguments of internal Mongoose methods were replaced by checks of the stored data, since they fail on any refactor without a change in behaviour ([Google, "Change-Detector Tests Considered Harmful"](https://testing.googleblog.com/2015/01/testing-on-toilet-change-detector-tests.html)). Counts of calls to Google and TransLink stay: they are how the retry rule, the call cap, pruning (NFR 1) and the TransLink quota are observed.

**Test counts before and after** (executed cases, counting each `test.each` row; before is `main` at `95b2c26`):

| **Suite** | **Before** | **After** | **Change** |
| --------- | ---------- | --------- | ---------- |
| Mocked and unmocked API tests (`tests/mock/`, `tests/no-mock/`) | 262 (1 skipped) | 256 (1 skipped) | −6 |
| Unit tests (`tests/unit/`) | 143 | 127 | −16 |
| NFR tests (`tests/nfr/`) | 4 | 4 | 0 |
| **Total** | **409** | **387** | **−22** |

**Removed or merged, and why:**

| **Test (before)** | **Why** |
| ----------------- | ------- |
| `mock/routes.plan`: "Returns 503 after Google fails twice" | Same as "Retries a Google 5xx once" in `mock/routes.plan-google` (UC1 5b) |
| `no-mock/translink-quota`: "pacificDay uses the date in Vancouver" | Same moments and dates as `unit/bc-time`'s `bcDay` test; `pacificDay` was an alias of `bcDay` and was removed from the code |
| `no-mock/translink-quota`: "counts 0 for a new day" | Only tested `translinkRequestsOn`, which only tests called; removed from the code |
| `no-mock/users.trips-save`: "Cost breakdown that doesn't add up", "Distance that doesn't add up" | Merged into "Totals that don't add up are rejected": one rule, three cases |
| `no-mock/users.trips-save`: "Invalid leg is rejected" | Its unknown mode joined "Invalid leg fields are rejected"; its bad coordinate was already in "Invalid places are rejected" |
| `unit/route-legs`: merging walks, absorbing a trivial walk, stop labels | Same input and checks as `mock/routes.plan`'s "Merges consecutive walking steps" and "Merges short walks into the ride next to them" |
| `unit/planner.core`: `pickThree` "returns only the earliest route when every route is late" | Same as `mock/routes.plan`'s "Returns the earliest route when every route is late" |
| `unit/planner.core`: `scheduleBikeTransit` lock-up and retrieval buffers | The bicycle API tests check both buffers in the route's total time |
| `unit/live-updates`: "says not live once the feeds are stale", "needs only alerts once the transit is done", and five rows of "falls back when trip updates are …" | Same as `mock/users.trips-live`'s stale, refused, failed, undecodable, capped and no-key cases and "polls only alerts once no transit leg is left" |
| `unit/live-feeds`: "reports a fetch that throws as failed" | Same as `mock/users.trips-live`'s "does not ask TransLink when the quota cannot be checked" |
| `unit/planning-modes` (2 tests) | Snapshots of constant lists; a new user's default modes, Bike included, are checked by `GET /api/users/me` |

Trimmed rather than removed: `unit/planner.core`'s fare and `filterChains` tests keep only the cases the API tests don't have (a three-zone contactless fare, daily and unknown parking, leaving in the past); `unit/live-updates`' cancelled-run test keeps the skipped-stop case; `unit/route-legs`' turn order test keeps the drive case; and `unit/bc-time` no longer checks the offset constant itself.

**Other changes from the review:** the seven bicycle tests in `mock/routes.plan` were outside any describe group and are now in "Mocked: POST /api/routes/plan bicycle routes"; every API test has its input, status, behaviour and output comments; the five copies of the Google sign-in fake are one helper (`acceptGoogleSignIn` in `tests/helpers/auth.ts`); and the timetabled transit alternatives test, whose timetable is fixed on 2037-11-30, pins the clock to that morning, since it failed on every run from 2026-12-01. The GitHub Actions job now also runs the unit and NFR tests (2.2).

**Coverage** of the combined API run is unchanged: the same 217 statements, 406 branches and 29 functions are uncovered before and after. The percentages moved by 0.02 points only because the removed `pacificDay` and `translinkRequestsOn` were covered lines.

| **Combined run** | **Statements** | **Branches** | **Functions** | **Lines** |
| ---------------- | -------------- | ------------ | ------------- | --------- |
| Before (`main` at `95b2c26`, with the clock fix) | 92.53% (2689/2906) | 81.71% (1814/2220) | 94.77% (526/555) | 95.07% (2372/2495) |
| After | 92.51% (2684/2901) | 81.69% (1812/2218) | 94.75% (524/553) | 95.06% (2367/2490) |
| `main` at `295bb3f` (PR #109) | 92.78% (2741/2954) | 81.86% (1837/2244) | 95.18% (534/561) | 95.26% (2416/2536) |
| This review rebased onto `295bb3f` | 92.77% (2736/2949) | 81.84% (1835/2242) | 95.16% (532/559) | 95.25% (2411/2531) |

The review was rebased onto PR #109 (live updates over Server-Sent Events, test clocks pinned to 2037, and `RATE_LIMITS_DISABLED`). Where both changed the same test, #109's version was kept, with only the review's `pacificDay` → `bcDay` rename applied. The counts above were taken before the rebase; #109 adds 10 more back-end tests (`mock/rate-limits-disabled` and the stream tests in `mock/users.trips-live-stream`), which the table below includes. After the rebase, the same statements, branches and functions are uncovered in every file as on `main`.

**What each back-end test checks.** "UC" is a formal use case in 3.5 and its step; "Use case" is one of the use cases in 3.4; "§4.1" is an interface rule in 4.1. The front-end tests are mapped step by step in 4.2.

<details>
<summary>All 383 back-end tests, a <code>test.each</code> counted once (click to expand)</summary>

| **File** | **Test** | **Checks** |
| -------- | -------- | ---------- |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L40) | New user gets an account and a session | Use case 1 Sign In with Google: an account is created on first sign-in |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L75) | Returning user does not get a duplicate account | Use case 1 Sign In with Google: an account is created on first sign-in |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L95) | Concurrent first sign-ins create only one account | Use case 1 Sign In with Google: an account is created on first sign-in |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L115) | Google account without a name or photo | Use case 1 Sign In with Google: an account is created on first sign-in |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L129) | Google rejects the token or omits the email | Use case 1 Sign In with Google: an invalid Google token gives 401 |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L153) | Database error while saving the user | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/auth.google`](../backend/tests/mock/auth.google.test.ts#L169) | Database error while creating the session | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/auth.session-expiry`](../backend/tests/mock/auth.session-expiry.test.ts#L42) | Ends a session unused for 30 days | NFR 2 Security: a session ends after 30 days unused and 90 days after sign-in |
| [`mock/auth.session-expiry`](../backend/tests/mock/auth.session-expiry.test.ts#L60) | Keeps a session in use alive past 30 days, but ends it 90 days after sign-in | NFR 2 Security: a session ends after 30 days unused and 90 days after sign-in |
| [`mock/auth.session-expiry`](../backend/tests/mock/auth.session-expiry.test.ts#L80) | Lets the user sign in again after expiry | NFR 2 Security: a session ends after 30 days unused and 90 days after sign-in |
| [`mock/auth.sign-out`](../backend/tests/mock/auth.sign-out.test.ts#L25) | Database error while deleting the session | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/database-down`](../backend/tests/mock/database-down.test.ts#L43) | Returns 503 when %s during the session lookup | §4.1: every signed-in endpoint gives 503 while MongoDB is unreachable (#89) |
| [`mock/database-down`](../backend/tests/mock/database-down.test.ts#L58) | Returns 503 when %s while loading user data | §4.1: every signed-in endpoint gives 503 while MongoDB is unreachable (#89) |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L60) | Stores no personal data in plaintext | NFR 2 Security: all stored user data is encrypted |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L78) | Returns the saved data unchanged | NFR 2 Security: all stored user data is encrypted |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L108) | Finds the account again by its hashed Google ID | NFR 2 Security: all stored user data is encrypted |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L122) | Signs in an account saved before encryption | NFR 2 Security: all stored user data is encrypted |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L141) | Still refuses a duplicate place | NFR 2 Security: all stored user data is encrypted |
| [`mock/encryption-at-rest`](../backend/tests/mock/encryption-at-rest.test.ts#L155) | Won't open a value copied from another account | NFR 2 Security: all stored user data is encrypted |
| [`mock/rate-limits-disabled`](../backend/tests/mock/rate-limits-disabled.test.ts#L64) | Turns off the per-address /api limit | NFR 2 Security: the limits can be turned off for local test runs, never in production |
| [`mock/rate-limits-disabled`](../backend/tests/mock/rate-limits-disabled.test.ts#L77) | Turns off the per-user signed-in limit | NFR 2 Security: the limits can be turned off for local test runs, never in production |
| [`mock/rate-limits-disabled`](../backend/tests/mock/rate-limits-disabled.test.ts#L93) | Turns off the per-user plan limit | NFR 2 Security: the limits can be turned off for local test runs, never in production |
| [`mock/rate-limits-disabled`](../backend/tests/mock/rate-limits-disabled.test.ts#L109) | Is ignored in production | NFR 2 Security: the limits can be turned off for local test runs, never in production |
| [`mock/routes.plan-google`](../backend/tests/mock/routes.plan-google.test.ts#L49) | Never has more than 20 Google calls in flight | NFR 2 Security: at most 20 Google calls in flight, each waiting at most 2 s |
| [`mock/routes.plan-google`](../backend/tests/mock/routes.plan-google.test.ts#L64) | Returns 503 when a Google call can't get a slot within 2 s | NFR 2 Security: at most 20 Google calls in flight, each waiting at most 2 s |
| [`mock/routes.plan-google`](../backend/tests/mock/routes.plan-google.test.ts#L81) | Does not retry a Google %i | UC1 Plan Multimodal Trip 5b: Google Routes can't be reached, even after one retry (no retry after a 4xx) |
| [`mock/routes.plan-google`](../backend/tests/mock/routes.plan-google.test.ts#L96) | Retries a Google 5xx once | UC1 Plan Multimodal Trip 5b: Google Routes can't be reached, even after one retry (no retry after a 4xx) |
| [`mock/routes.plan-google`](../backend/tests/mock/routes.plan-google.test.ts#L111) | Retries a network failure once | UC1 Plan Multimodal Trip 5b: Google Routes can't be reached, even after one retry (no retry after a 4xx) |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L73) | Refuses one user's 11th plan within a minute | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L94) | Lets a different user plan in that same minute | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L112) | Lets the user plan again after the minute passes | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L130) | Refuses one user's 21st plan in a day | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L152) | Refuses the 61st plan of the day across all users | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L179) | Refuses plans past the monthly cap until the 1st of next month | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L201) | Keeps the shared counts after a restart | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L218) | Holds the per-user limit against a concurrent burst | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L239) | Holds the shared daily cap against a concurrent burst | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L261) | Refuses the 31st plan in an hour from one address | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L284) | Uses the per-address hourly limit set in the environment | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L306) | Uses the per-user daily limit set in the environment | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L328) | Refuses to start with PLAN_HOURLY_LIMIT_PER_ADDRESS=1OO | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan-limits`](../backend/tests/mock/routes.plan-limits.test.ts#L328) | Refuses to start with PLAN_DAILY_LIMIT_PER_USER=0 | NFR 2 Security: per-user, per-address and shared plan limits |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L228) | Plans a bicycle-only journey and keeps bicycle time out of the walking limit | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L268) | Drops bicycle routes whose routed distance exceeds the bicycle-only limit and says it is too far | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L285) | Drops an over-limit bike-only ride at screening, without asking for its details | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L302) | Allows a bike-only ride longer than the bike-to-transit limit | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L320) | Plans bicycle-to-transit and prefers a farther station when its full journey is faster | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L370) | Rejects an over-limit station route and compares the remaining bicycle-transit alternatives | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L408) | Plans transit-to-bicycle with the retrieval buffer and zero bicycle cost | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L577) | Replaces a selected candidate with no detailed route | UC1 Plan Multimodal Trip 6: a pick that turns out late or has no route is replaced |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L670) | Plans a saved-spot Drive-to-Transit chain and baselines | UC1 Plan Multimodal Trip 5: driving the whole way, transit the whole way, and through a saved spot |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L762) | Plans a transit-only baseline | UC1 Plan Multimodal Trip 5: driving the whole way, transit the whole way, and through a saved spot |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L795) | Merges consecutive walking steps in the plan response | UC2 Preview Route 2: each leg on the map and the timeline |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L873) | Returns turn-by-turn steps for a drive leg | UC3 Navigate Trip 3: the next turn on a drive or walk leg |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L914) | Returns turn-by-turn steps for walk legs only | UC3 Navigate Trip 3: the next turn on a drive or walk leg |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L932) | Drops a route with a walking stretch longer than the saved max walk | UC1 Plan Multimodal Trip 3: the longest walk |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L944) | Keeps a route whose walking is split into stretches under the max | UC1 Plan Multimodal Trip 3: the longest walk |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L957) | Uses the request's max walk over the saved one | UC1 Plan Multimodal Trip 3: the longest walk |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L971) | Uses a transit alternative when the first route walks too far | UC1 Plan Multimodal Trip 3: the longest walk |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1006) | Never prices transit from a spot that cannot win | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1041) | Skips spots Google finds no drive to or transit from | UC1 Plan Multimodal Trip 5a: no route exists for a mode |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1069) | Counts each vehicle change as a transfer and sends short line names | UC1 Plan Multimodal Trip 6: up to three labelled routes with transfers |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1092) | Sends each transit line its stop locations and scheduled times | UC3 Navigate Trip 6: transit legs carry what live updates match |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1125) | Retries a transient Google error once | UC1 Plan Multimodal Trip 5b: Google Routes can't be reached, even after one retry |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1142) | Returns 503 after the route service times out twice | UC1 Plan Multimodal Trip 5b: Google Routes can't be reached, even after one retry |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1159) | Returns an empty options list when Google finds no route | UC1 Plan Multimodal Trip 5a: no route exists for a mode |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1174) | Returns no options when the detailed route has no geometry | UC1 Plan Multimodal Trip 5a: no route exists for a mode |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1188) | Handles a database error while loading parking spots | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1210) | Handles a database error | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1229) | Plans backward from an arrive-by time | UC1 Plan Multimodal Trip 3–5: Arrive by, scheduled back from the deadline |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1263) | Returns the earliest route when every route is late | UC1 Plan Multimodal Trip 3–5: Arrive by, scheduled back from the deadline |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1287) | Replaces picks that turn out late with on-time spots | UC1 Plan Multimodal Trip 6: a pick that turns out late or has no route is replaced |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1323) | Returns the earliest late route when every pick turns out late | UC1 Plan Multimodal Trip 3–5: Arrive by, scheduled back from the deadline |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1350) | Drops a chain that would park overnight where it is not allowed | UC1 Plan Multimodal Trip 5: driving to nearby saved spots, then transit |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1376) | Merges short walks into the ride next to them | UC2 Preview Route 2: each leg on the map and the timeline |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1393) | Mocked: POST /api/routes/plan (test.each) | UC1 Plan Multimodal Trip 5: priced by the user's fare type |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1518) | Returns up to three transit routes ordered by real arrival, each labelled | UC1 Plan Multimodal Trip 6: up to three labelled routes with transfers |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1576) | Bikes straight to the R4 stop on 41st Ave instead of a SkyTrain station | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1671) | Offers bringing the bike aboard, biking both ends | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/routes.plan`](../backend/tests/mock/routes.plan.test.ts#L1687) | Leaves out bringing the bike aboard a westbound Expo Line train in the morning rush | UC1 Plan Multimodal Trip 5: Bike, Bike → Transit and Transit → Bike routes (#88) |
| [`mock/users.delete`](../backend/tests/mock/users.delete.test.ts#L29) | Signing in again creates a new account | Use case 3 Delete Account: signing in again starts a new account |
| [`mock/users.delete`](../backend/tests/mock/users.delete.test.ts#L49) | Database error while deleting the user | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.delete`](../backend/tests/mock/users.delete.test.ts#L66) | Database error while deleting the trips | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.delete`](../backend/tests/mock/users.delete.test.ts#L88) | Database error while deleting the sessions | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.gas-price`](../backend/tests/mock/users.gas-price.test.ts#L25) | Database error while saving | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.gas-price`](../backend/tests/mock/users.gas-price.test.ts#L46) | Account deleted while saving | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.me`](../backend/tests/mock/users.me.test.ts#L26) | Database error while finding the session | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.me`](../backend/tests/mock/users.me.test.ts#L41) | Database error while finding the user | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L45) | Database error while listing | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L60) | Account deleted while listing | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L79) | Database error while saving | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L95) | Account deleted while saving | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L114) | Database error while editing | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L132) | Account deleted while editing | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L150) | Spot deleted while editing | Use case 16 Edit Parking Spot: a spot removed meanwhile is not found |
| [`mock/users.parking-spots`](../backend/tests/mock/users.parking-spots.test.ts#L170) | Database error while deleting | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.planning-preferences`](../backend/tests/mock/users.planning-preferences.test.ts#L25) | Handles a database error | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.planning-preferences`](../backend/tests/mock/users.planning-preferences.test.ts#L43) | Handles an account deleted during the update | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.profile`](../backend/tests/mock/users.profile.test.ts#L27) | Database error while saving | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.profile`](../backend/tests/mock/users.profile.test.ts#L45) | Account deleted while saving | NFR 2 Security: a session whose user was deleted gives 401 |
| [`mock/users.trips-delete`](../backend/tests/mock/users.trips-delete.test.ts#L35) | Database error while deleting | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips-delete`](../backend/tests/mock/users.trips-delete.test.ts#L53) | Database error while explaining a rejected delete | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L73) | returns live times and alerts for the active trip | UC3 Navigate Trip 6: delays, cancellations and alerts on the trip's lines |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L112) | marks a leg whose run TransLink cancelled | UC3 Navigate Trip 6: delays, cancellations and alerts on the trip's lines |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L131) | answers a reconnect from the poller without asking TransLink again | NFR 3 Live Update Latency: one shared poll, only the feeds a trip needs |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L148) | polls only alerts once no transit leg is left | NFR 3 Live Update Latency: one shared poll, only the feeds a trip needs |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L165) | falls back to scheduled times when TransLink refuses with %i | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L189) | Mocked: GET /api/users/me/trips/:id/live/stream, the first event (test.each) | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L209) | stops at the daily cap | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L226) | spends the last request and logs the cap | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L244) | does not ask TransLink when the quota cannot be checked | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L261) | says not live without an API key | UC3 Navigate Trip 6a: TransLink's live data isn't available (and the key is never exposed) |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L277) | returns 500 when the trip cannot be loaded | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L292) | never logs or returns the API key | UC3 Navigate Trip 6a: TransLink's live data isn't available (and the key is never exposed) |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L341) | sends the current update as soon as the stream opens | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L356) | pushes a new event when the update changes | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L373) | sends nothing but heartbeats while the update is unchanged | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L391) | cleans up when the app disconnects | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L412) | ends the stream when the trip stops being active | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-live-stream`](../backend/tests/mock/users.trips-live-stream.test.ts#L427) | ends the stream when a check fails | NFR 3 Live Update Latency: each change is pushed to the app over the open stream |
| [`mock/users.trips-save`](../backend/tests/mock/users.trips-save.test.ts#L26) | Database error while saving | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips-update`](../backend/tests/mock/users.trips-update.test.ts#L35) | Database error while updating | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips-update`](../backend/tests/mock/users.trips-update.test.ts#L53) | Database error while explaining a rejected update | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`mock/users.trips`](../backend/tests/mock/users.trips.test.ts#L25) | Database error while reading trips | §4.1 interface errors: a database failure gives 500 and changes nothing |
| [`nfr/live-updates.latency`](../backend/tests/nfr/live-updates.latency.test.ts#L95) | delay | NFR 3 Live Update Latency |
| [`nfr/planner.load`](../backend/tests/nfr/planner.load.test.ts#L44) | serves 200 plans from 50 users, 20 at a time, without a 500 | NFR 2 Security: the limits under load, without a 500 (#89) |
| [`nfr/planner.response-time`](../backend/tests/nfr/planner.response-time.test.ts#L103) | returns three routes within the 4-second p95 target | NFR 1 Planning Response Time |
| [`no-mock/auth.google`](../backend/tests/no-mock/auth.google.test.ts#L15) | Missing body | Use case 1 Sign In with Google: a missing or invalid token gives 400 or 401 |
| [`no-mock/auth.google`](../backend/tests/no-mock/auth.google.test.ts#L27) | idToken is not a non-empty string | Use case 1 Sign In with Google: a missing or invalid token gives 400 or 401 |
| [`no-mock/auth.google`](../backend/tests/no-mock/auth.google.test.ts#L42) | Malformed JSON body | Use case 1 Sign In with Google: a missing or invalid token gives 400 or 401 |
| [`no-mock/auth.google`](../backend/tests/no-mock/auth.google.test.ts#L56) | Invalid Google token | Use case 1 Sign In with Google: a missing or invalid token gives 400 or 401 |
| [`no-mock/auth.sign-out`](../backend/tests/no-mock/auth.sign-out.test.ts#L17) | Session stops working after sign-out | Use case 2 Sign Out: ends the session on this device only |
| [`no-mock/auth.sign-out`](../backend/tests/no-mock/auth.sign-out.test.ts#L34) | The same user's other devices stay signed in | Use case 2 Sign Out: ends the session on this device only |
| [`no-mock/auth.sign-out`](../backend/tests/no-mock/auth.sign-out.test.ts#L51) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/database-down`](../backend/tests/no-mock/database-down.test.ts#L37) | Returns 503 quickly while the database is down, and recovers without a restart | §4.1: every signed-in endpoint gives 503 while MongoDB is unreachable (#89) |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L80) | Reads plaintext saved before encryption | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L95) | Only counts on a dry run | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L110) | Seals every plaintext field, and the app reads the same data | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L129) | Finds nothing to do the second time | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L142) | Edits a spot saved before encryption | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/encryption-migration`](../backend/tests/no-mock/encryption-migration.test.ts#L163) | Refuses a duplicate of a spot saved before encryption | NFR 2 Security: all stored user data is encrypted, including data saved before |
| [`no-mock/health`](../backend/tests/no-mock/health.test.ts#L15) | Healthy service | §4.1: the health check, and 404 for an unknown route |
| [`no-mock/health`](../backend/tests/no-mock/health.test.ts#L29) | Unregistered route | §4.1: the health check, and 404 for an unknown route |
| [`no-mock/rate-limits`](../backend/tests/no-mock/rate-limits.test.ts#L28) | Refuses one user's 61st signed-in request in a minute | NFR 2 Security: per-user, sign-in and per-address request limits |
| [`no-mock/rate-limits`](../backend/tests/no-mock/rate-limits.test.ts#L42) | Holds the limit against the reported burst of 100 concurrent requests | NFR 2 Security: per-user, sign-in and per-address request limits |
| [`no-mock/rate-limits`](../backend/tests/no-mock/rate-limits.test.ts#L61) | Refuses the 11th sign-in from one address in a minute | NFR 2 Security: per-user, sign-in and per-address request limits |
| [`no-mock/rate-limits`](../backend/tests/no-mock/rate-limits.test.ts#L79) | Refuses the 301st /api request from one address in a minute | NFR 2 Security: per-user, sign-in and per-address request limits |
| [`no-mock/rate-limits`](../backend/tests/no-mock/rate-limits.test.ts#L95) | Never limits /health | NFR 2 Security: per-user, sign-in and per-address request limits |
| [`no-mock/routes.plan`](../backend/tests/no-mock/routes.plan.test.ts#L33) | Rejects a missing session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/routes.plan`](../backend/tests/no-mock/routes.plan.test.ts#L46) | Rejects invalid request fields | UC1 Plan Multimodal Trip 3–4: the trip sent to the Planner is checked |
| [`no-mock/sessions.expiry-indexes`](../backend/tests/no-mock/sessions.expiry-indexes.test.ts#L15) | Has expiry indexes for 30 days unused and 90 days after sign-in | NFR 2 Security: a session ends after 30 days unused and 90 days after sign-in |
| [`no-mock/translink-quota`](../backend/tests/no-mock/translink-quota.test.ts#L30) | allows exactly the cap, even when requests race | UC3 Navigate Trip 6a: live data stops at TransLink's daily request cap |
| [`no-mock/translink-quota`](../backend/tests/no-mock/translink-quota.test.ts#L43) | counts racing first requests of a day | UC3 Navigate Trip 6a: live data stops at TransLink's daily request cap |
| [`no-mock/translink-quota`](../backend/tests/no-mock/translink-quota.test.ts#L54) | resets at midnight Pacific | UC3 Navigate Trip 6a: live data stops at TransLink's daily request cap |
| [`no-mock/users.delete`](../backend/tests/no-mock/users.delete.test.ts#L22) | Account is deleted and every device is signed out | Use case 3 Delete Account: deletes the profile, spots, trips and sessions |
| [`no-mock/users.delete`](../backend/tests/no-mock/users.delete.test.ts#L46) | Parking spots are deleted with the account | Use case 3 Delete Account: deletes the profile, spots, trips and sessions |
| [`no-mock/users.delete`](../backend/tests/no-mock/users.delete.test.ts#L64) | Other users' accounts are kept | Use case 3 Delete Account: deletes the profile, spots, trips and sessions |
| [`no-mock/users.delete`](../backend/tests/no-mock/users.delete.test.ts#L84) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.gas-price`](../backend/tests/no-mock/users.gas-price.test.ts#L16) | Valid price is saved with the current time | Use case 8 Update Gas Price: 50.0–400.0 ¢/L |
| [`no-mock/users.gas-price`](../backend/tests/no-mock/users.gas-price.test.ts#L39) | Prices at the limits are accepted | Use case 8 Update Gas Price: 50.0–400.0 ¢/L |
| [`no-mock/users.gas-price`](../backend/tests/no-mock/users.gas-price.test.ts#L58) | Invalid prices are rejected | Use case 8 Update Gas Price: 50.0–400.0 ¢/L |
| [`no-mock/users.gas-price`](../backend/tests/no-mock/users.gas-price.test.ts#L87) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L16) | Valid session | Use case 5 View Profile |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L44) | Account with no planning preferences stored | Use case 5 View Profile |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L65) | Returns the saved profile after it is submitted | Use case 5 View Profile |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L85) | Returns the last gas price and the date it was saved | Use case 5 View Profile |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L99) | No session, malformed header, or fake session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.me`](../backend/tests/no-mock/users.me.test.ts#L120) | Session whose account was deleted | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L21) | New user has no spots | UC4 Save Parking Spot 4: the spot is saved, and listed for the map's P markers |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L34) | User's spots are returned newest first | UC4 Save Parking Spot 4: the spot is saved, and listed for the map's P markers |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L53) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L67) | Valid spot is saved and returned with an id | UC4 Save Parking Spot 4: the spot is saved, and listed for the map's P markers |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L96) | Optional fields default to unknown cost and overnight allowed | UC4 Save Parking Spot 4: the spot is saved, and listed for the map's P markers |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L117) | Values at the limits are accepted | UC4 Save Parking Spot 3a: the name is blank or the cost is invalid |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L143) | Invalid spots are rejected | UC4 Save Parking Spot 3a: the name is blank or the cost is invalid |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L181) | A 21st spot is rejected | UC4 Save Parking Spot 4a: the user already has 20 parking spots |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L196) | The same placeId twice is rejected | UC4 Save Parking Spot 4b: the place is already one of the user's spots |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L215) | Dropped pins without a placeId are never duplicates | UC4 Save Parking Spot 4b: the place is already one of the user's spots |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L231) | Different users can save the same place | UC4 Save Parking Spot 4b: the place is already one of the user's spots |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L248) | Accounts made before parking spots can list and save | UC4 Save Parking Spot 4: the spot is saved, and listed for the map's P markers |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L266) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L281) | Spot details are changed | Use case 16 Edit Parking Spot |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L302) | Leaving out the cost clears it | Use case 16 Edit Parking Spot |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L318) | Invalid details are rejected | Use case 16 Edit Parking Spot |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L336) | Someone else's or an unknown spot is not found | NFR 2 Security: another user's spot gives 404 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L355) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L369) | Spot is removed | Use case 17 Remove Parking Spot |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L385) | Someone else's or an unknown spot is not found | NFR 2 Security: another user's spot gives 404 |
| [`no-mock/users.parking-spots`](../backend/tests/no-mock/users.parking-spots.test.ts#L405) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.planning-preferences`](../backend/tests/no-mock/users.planning-preferences.test.ts#L17) | Saves valid preferences | Use case 10 Set Planning Preferences |
| [`no-mock/users.planning-preferences`](../backend/tests/no-mock/users.planning-preferences.test.ts#L33) | Saves and returns the bicycle planning mode | Use case 10 Set Planning Preferences |
| [`no-mock/users.planning-preferences`](../backend/tests/no-mock/users.planning-preferences.test.ts#L55) | Saves the max walk and keeps it when a save leaves it out | Use case 10 Set Planning Preferences |
| [`no-mock/users.planning-preferences`](../backend/tests/no-mock/users.planning-preferences.test.ts#L76) | Rejects out-of-range values and unknown modes | Use case 10 Set Planning Preferences |
| [`no-mock/users.planning-preferences`](../backend/tests/no-mock/users.planning-preferences.test.ts#L101) | Rejects a missing session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L37) | Driver with a pay-per-trip fare | Use cases 4, 6 and 7: Complete Questionnaire, Edit Vehicle, Edit Transit |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L66) | Doesn't drive and doesn't take transit | Use cases 4, 6 and 7: Complete Questionnaire, Edit Vehicle, Edit Transit |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L80) | Adult monthly pass with zones | Use cases 4, 6 and 7: Complete Questionnaire, Edit Vehicle, Edit Transit |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L102) | Changing from driving to not driving | Use cases 4, 6 and 7: Complete Questionnaire, Edit Vehicle, Edit Transit |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L117) | Invalid answers | Use cases 4, 6 and 7: Complete Questionnaire, Edit Vehicle, Edit Transit |
| [`no-mock/users.profile`](../backend/tests/no-mock/users.profile.test.ts#L154) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.trips-delete`](../backend/tests/no-mock/users.trips-delete.test.ts#L20) | PLANNED trip is deleted | Use case 21 Delete Saved Trip: only planned trips |
| [`no-mock/users.trips-delete`](../backend/tests/no-mock/users.trips-delete.test.ts#L38) | COMPLETED and ACTIVE trips are not deleted | Use case 21 Delete Saved Trip: only planned trips |
| [`no-mock/users.trips-delete`](../backend/tests/no-mock/users.trips-delete.test.ts#L57) | Unknown id is rejected | Use case 21 Delete Saved Trip: only planned trips |
| [`no-mock/users.trips-delete`](../backend/tests/no-mock/users.trips-delete.test.ts#L72) | Someone else's trip is rejected | NFR 2 Security: another user's trip gives 404 |
| [`no-mock/users.trips-delete`](../backend/tests/no-mock/users.trips-delete.test.ts#L89) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L34) | returns scheduled times when live data is unavailable | UC3 Navigate Trip 6a: TransLink's live data isn't available |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L63) | lists no legs once the transit is done | UC3 Navigate Trip 6: live updates only for the active trip's legs ahead |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L82) | ?fromLeg=2 | UC3 Navigate Trip 6: live updates only for the active trip's legs ahead |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L96) | PLANNED | UC3 Navigate Trip 6: live updates only for the active trip's legs ahead |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L110) | returns 404 for a trip the user does not have | NFR 2 Security: another user's trip gives 404 |
| [`no-mock/users.trips-live-stream`](../backend/tests/no-mock/users.trips-live-stream.test.ts#L127) | requires a session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L46) | Valid PLANNED trip is saved and returned | Use case 12 Save Trip for Later |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L86) | Valid ACTIVE trip is saved with the app start time | UC3 Navigate Trip 1–2: the trip is saved as active |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L101) | ACTIVE trip without a start time starts now | UC3 Navigate Trip 1–2: the trip is saved as active |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L119) | PLANNED trip ignores a start time | Use case 12 Save Trip for Later |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L134) | Totals that don't add up are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L145) | Duration that includes waiting between legs is saved | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L159) | Unknown status is rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L169) | COMPLETED on create is rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L178) | Missing legs are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L188) | Too many legs are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L198) | Route arriving before it leaves is rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L207) | Start time in the future is rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L217) | Starting a second ACTIVE trip is rejected | UC3 Navigate Trip 2a: the user already has an active trip |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L233) | Another user's ACTIVE trip doesn't block mine | UC3 Navigate Trip 2a: the user already has an active trip |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L250) | Optional fields may be null or left out | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L278) | Body or route that is not an object is rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L289) | Invalid places are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L309) | Invalid leg fields are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L329) | Invalid transit lines are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L347) | Transit line short name is saved | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L363) | Invalid turn-by-turn steps are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L382) | Invalid totals and cost breakdown are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L401) | Invalid time formats are rejected | §4.1 POST /api/users/me/trips: the saved route is checked |
| [`no-mock/users.trips-save`](../backend/tests/no-mock/users.trips-save.test.ts#L416) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L28) | PLANNED → ACTIVE sets actualStart | Use case 20 Start Saved Trip |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L46) | ACTIVE → COMPLETED sets actualEnd | UC3 Navigate Trip 5: arriving completes the trip |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L63) | ACTIVE → CANCELLED ends it now | UC3 Navigate Trip 5a: ending early cancels the trip |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L78) | Cancellation saves encrypted progress and returns it in history | UC3 Navigate Trip 5a: ending early saves the estimated current leg and last known location |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L105) | Cancellation can record the leg without an available location | UC3 Navigate Trip 5a: ending early saves the estimated current leg and last known location |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L116) | Invalid cancellation progress is rejected without ending the trip | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L133) | Cancellation with progress cannot end before it started or change another user’s trip | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L152) | COMPLETED → anything is rejected | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L170) | PLANNED → COMPLETED is rejected | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L185) | actualEnd before actualStart is rejected | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L201) | Starting a planned trip while another is ACTIVE is rejected | UC3 Navigate Trip 2a: the user already has an active trip |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L219) | Invalid status change is rejected | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L237) | Unknown id is rejected | §4.1 PATCH /api/users/me/trips/:id: only valid status changes |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L253) | Someone else's trip is rejected | NFR 2 Security: another user's trip gives 404 |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L270) | Trip saved before CP2 counts as COMPLETED | UC5 View Trip History 5a: a trip saved before CP2 |
| [`no-mock/users.trips-update`](../backend/tests/no-mock/users.trips-update.test.ts#L286) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/users.trips`](../backend/tests/no-mock/users.trips.test.ts#L19) | Returns only my trips, newest first | UC5 View Trip History 2: the user's trips, newest first |
| [`no-mock/users.trips`](../backend/tests/no-mock/users.trips.test.ts#L62) | Trip saved before CP2 loads with defaults | UC5 View Trip History 5a: a trip saved before CP2 |
| [`no-mock/users.trips`](../backend/tests/no-mock/users.trips.test.ts#L131) | No trips yet | UC5 View Trip History 2a: the user has no trips |
| [`no-mock/users.trips`](../backend/tests/no-mock/users.trips.test.ts#L146) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/vehicles`](../backend/tests/no-mock/vehicles.test.ts#L19) | Makes are sorted alphabetically | Use case 4 Complete Questionnaire: car make and model lists |
| [`no-mock/vehicles`](../backend/tests/no-mock/vehicles.test.ts#L34) | No session | NFR 2 Security: no valid session gives 401 |
| [`no-mock/vehicles`](../backend/tests/no-mock/vehicles.test.ts#L48) | Known make | Use case 4 Complete Questionnaire: car make and model lists |
| [`no-mock/vehicles`](../backend/tests/no-mock/vehicles.test.ts#L69) | Unknown make | Use case 4 Complete Questionnaire: car make and model lists |
| [`no-mock/vehicles`](../backend/tests/no-mock/vehicles.test.ts#L85) | No session | NFR 2 Security: no valid session gives 401 |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L8) | changes at 07:00 UTC all year | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L19) | uses the fixed offset for B.C.'s zone | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L27) | uses the runtime for other zones | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L36) | rejects an unknown zone | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L45) | finds the next midnight at 07:00 UTC | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bc-time`](../backend/tests/unit/bc-time.test.ts#L53) | finds the month and the next 1st of the month | UC1 Plan Multimodal Trip 5 and NFR 2 Security: B.C.'s days, for overnight parking and the daily plan caps |
| [`unit/bike-on-transit`](../backend/tests/unit/bike-on-transit.test.ts#L15) | reads the direction from the terminus only when it is clear | UC1 Plan Multimodal Trip 5: when a bike may ride transit (#88) |
| [`unit/bike-on-transit`](../backend/tests/unit/bike-on-transit.test.ts#L29) | bans bikes on westbound Expo and Millennium trains weekdays 7 to 9 a.m. | UC1 Plan Multimodal Trip 5: when a bike may ride transit (#88) |
| [`unit/bike-on-transit`](../backend/tests/unit/bike-on-transit.test.ts#L38) | bans bikes on eastbound trains weekdays 4 to 6 p.m. | UC1 Plan Multimodal Trip 5: when a bike may ride transit (#88) |
| [`unit/bike-on-transit`](../backend/tests/unit/bike-on-transit.test.ts#L46) | allows other lines and is unsure without a clear direction or time | UC1 Plan Multimodal Trip 5: when a bike may ride transit (#88) |
| [`unit/bike-on-transit`](../backend/tests/unit/bike-on-transit.test.ts#L55) | gives the first ban among several rides | UC1 Plan Multimodal Trip 5: when a bike may ride transit (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L49) | keeps stations within the cycling distance and excludes those outside it | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L64) | prefers stations along the journey over stations offset from it | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L79) | rejects stations outside the journey corridor that add excessive detour | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L91) | uses the destination as the cycling endpoint for transit-to-bike journeys | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L105) | removes duplicate station locations and returns only the best few | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L125) | keeps stops up to 1 km behind the origin | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L140) | tries the plain transit route stops first, then a few seeded stations | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L164) | offers the R4 stop on 41st Ave for French St to UBC | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L179) | uses the seeded TransLink stations | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L197) | uses Google Places only when seeded stations cannot fill the requested count | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L226) | reuses cached Places results for the same nearby station query | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L245) | returns an empty list when Places succeeds without results | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L261) | keeps seeded candidates when Places responds with an HTTP error | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/bike-station.service`](../backend/tests/unit/bike-station.service.test.ts#L287) | keeps seeded candidates when the Places fallback fails | UC1 Plan Multimodal Trip 5: stations for Bike → Transit and Transit → Bike (#88) |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L27) | returns the sealed value, Dates included | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L37) | seals the same value differently every time | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L48) | refuses a value moved to another document or field | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L57) | refuses a changed value | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L67) | refuses an unknown key version | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L77) | tells sealed values from plaintext | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L92) | seals all but the readable fields, and opens them again | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L107) | passes plaintext saved before encryption through | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L115) | hashes the same value the same way, without revealing it | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L128) | refuses to start production without the KMS-wrapped key | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L137) | unwraps the data key with Cloud KMS | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L153) | needs DATA_KEY outside production | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L161) | refuses a key of the wrong length | NFR 2 Security: all stored user data is encrypted |
| [`unit/field-crypto`](../backend/tests/unit/field-crypto.test.ts#L171) | refuses to seal in production | NFR 2 Security: all stored user data is encrypted |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L13) | decodes a trip update | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L48) | decodes cancelled runs, skipped stops and whole-trip delays | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L62) | decodes an alert | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L92) | fills in alert defaults | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L104) | picks the English translation | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L117) | skips unknown fields and unexpected wire types | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L138) | decodes an empty feed | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L144) | reads only its slice of a shared buffer | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L154) | rejects bytes that are not a valid feed | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L178) | decodes the saved trip updates feed | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/gtfs-rt-decoder`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L213) | decodes the saved alerts feed | UC3 Navigate Trip 6: reading TransLink's GTFS-Realtime feeds |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L26) | does not poll without demand | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L36) | polls both feeds every 30 s for a trip with transit ahead, then stops | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L53) | polls only alerts when no transit is ahead | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L66) | fetches trip updates as soon as a trip needs them | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L77) | backs off after a refusal | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L94) | shares one poll between requests | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L102) | does not wait forever for the first fetch | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-feeds`](../backend/tests/unit/live-feeds.test.ts#L113) | reset stops polling | NFR 3 Live Update Latency: polling TransLink every 30 s while a trip needs it |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L55) | matches a bus by its short name and nearest stops | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L61) | tells the two directions of a bus apart | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L76) | matches a SkyTrain line by name and its direction by stop order | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L83) | matches stops by name when the trip has no locations | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L92) | keeps a match without an alighting stop | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L101) | returns null when the line or its boarding stop is not found | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L116) | finds alerts on a line, its direction, its stops and their stations | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L131) | skips alerts for other routes, directions and stops | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L146) | skips network-wide alerts | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L159) | keeps an alert that also names one of the lines | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L169) | keeps only alerts in effect now | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L184) | skips lines that did not match | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L200) | picks the run the trip planned to take | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L221) | finds a run\ | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L235) | falls back to the arrival time and the run delay | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L247) | reports cancelled runs and skipped stops | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L259) | returns null when no run is the planned one | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L278) | finds the route of a trip_id | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-match`](../backend/tests/unit/live-match.test.ts#L291) | knows every run in the saved feed | UC3 Navigate Trip 6: matching the trip's lines to TransLink's runs and alerts |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L41) | matches a real run and its alerts | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L76) | falls back when trip updates are missing | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L87) | falls back when alerts are unusable | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L95) | marks a leg whose run skips the boarding stop | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L110) | marks a leg whose transfer run is cancelled | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L131) | moves the scheduled arrival when the last line has no prediction | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/live-updates`](../backend/tests/unit/live-updates.test.ts#L155) | fills in what an alert leaves out | UC3 Navigate Trip 6 and 6a: the live update for the trip's legs, or its scheduled times |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L62) | keeps on-the-way spots and drops spots behind the origin | UC1 Plan Multimodal Trip 5: the nearby saved spots the Planner considers |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L74) | caps candidates at eight closest to the line | UC1 Plan Multimodal Trip 5: the nearby saved spots the Planner considers |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L84) | schedules backward from arrive-by with the parking buffer | UC1 Plan Multimodal Trip 3–5: scheduled back from Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L98) | rejects a bike-to-transit schedule when the connecting service leaves before cycling is possible | UC1 Plan Multimodal Trip 5: Bike → Transit and Transit → Bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L116) | returns a late fallback when the deadline is too early | UC1 Plan Multimodal Trip 5: Bike → Transit and Transit → Bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L126) | starts now when there is no arrive-by time | UC1 Plan Multimodal Trip 5: Bike → Transit and Transit → Bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L136) | refines the chain with exact route-detail timestamps | UC1 Plan Multimodal Trip 5: Bike → Transit and Transit → Bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L155) | refines a baseline with exact route-detail timestamps | UC1 Plan Multimodal Trip 5: Bike → Transit and Transit → Bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L187) | prices fuel, hourly parking and stored-value fare | UC1 Plan Multimodal Trip 5 and 5b: pricing (defaults without a car or gas price) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L200) | prices daily and unknown parking and a three-zone fare | UC1 Plan Multimodal Trip 5 and 5b: pricing (defaults without a car or gas price) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L210) | uses defaults when vehicle or gas price is missing | UC1 Plan Multimodal Trip 5 and 5b: pricing (defaults without a car or gas price) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L227) | filters routes that would leave before now | UC1 Plan Multimodal Trip 5: routes that leave in the past or park overnight where not allowed |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L240) | uses B.C.'s fixed UTC-7 midnight for a Vancouver user | UC1 Plan Multimodal Trip 5: routes that leave in the past or park overnight where not allowed |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L264) | assigns the three labels to distinct spots | UC1 Plan Multimodal Trip 6: Cheapest, Fastest and Balanced |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L281) | returns fewer than three options and resolves ties deterministically | UC1 Plan Multimodal Trip 6: Cheapest, Fastest and Balanced |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L293) | prefers on-time routes whenever any can meet the deadline | UC1 Plan Multimodal Trip 6: Cheapest, Fastest and Balanced |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L315) | never exceeds a real transit time | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L325) | is a floor on time, cost and score | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L356) | drops only spots the baselines beat on time, cost and score | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L370) | takes cost only from the transit-only baseline | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L380) | prunes nothing without a transit-only baseline | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L389) | always keeps the best-scoring spot | NFR 1 Planning Response Time: pruning spots that can’t win, so fewer Google calls |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L409) | picks the shortest alternative within the max walk | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L417) | breaks ties with fewer transit lines | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L423) | returns null when no route fits | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L430) | leaving now, picks the earliest arrival rather than the shortest ride | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L438) | arriving by a time, picks the latest departure that makes it | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L450) | falls back to duration when a route has no times | UC1 Plan Multimodal Trip 3: the longest walk, and Arrive by |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L468) | keeps the usable routes best first and says why each other was dropped | UC1 Plan Multimodal Trip 6: transit alternatives ranked |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L490) | names each option by what it does better than Fastest | UC1 Plan Multimodal Trip 6: transit alternatives labelled |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L500) | uses each label once while another fits, then falls back to Alternative | UC1 Plan Multimodal Trip 6: transit alternatives labelled |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L530) | times both rides around the timetabled transit ride | UC1 Plan Multimodal Trip 5: bike, transit, bike schedules (#88) |
| [`unit/planner.core`](../backend/tests/unit/planner.core.test.ts#L542) | counts lateness against the final arrival and refuses a bus that cannot be reached | UC1 Plan Multimodal Trip 5: bike, transit, bike schedules (#88) |
| [`unit/planner.google.service`](../backend/tests/unit/planner.google.service.test.ts#L39) | takes departure and arrival from the timetable plus the walks around it | UC1 Plan Multimodal Trip 5: route times from Google's timetable |
| [`unit/planner.google.service`](../backend/tests/unit/planner.google.service.test.ts#L59) | falls back to the requested time and duration without a timetable | UC1 Plan Multimodal Trip 5: route times from Google's timetable |
| [`unit/planner.replacements`](../backend/tests/unit/planner.replacements.test.ts#L27) | tries at most three untried, on-time candidates, best for the label first | UC1 Plan Multimodal Trip 6: replacing picks that turn out late |
| [`unit/route-legs`](../backend/tests/unit/route-legs.test.ts#L65) | leaves a single walk alone | UC2 Preview Route 2: the legs on the map and the timeline |
| [`unit/route-legs`](../backend/tests/unit/route-legs.test.ts#L75) | does not merge walks separated by transit or drive | UC2 Preview Route 2: the legs on the map and the timeline |
| [`unit/route-legs`](../backend/tests/unit/route-legs.test.ts#L92) | preserves duration, distance, and cost totals | UC2 Preview Route 2: the legs on the map and the timeline |
| [`unit/route-legs`](../backend/tests/unit/route-legs.test.ts#L106) | keeps turn-by-turn steps in order when absorbing a trivial walk | UC2 Preview Route 2: the legs on the map and the timeline |
| [`unit/transit-zones`](../backend/tests/unit/transit-zones.test.ts#L25) | counts known SkyTrain fare zones | UC1 Plan Multimodal Trip 5: fares by zones crossed |
| [`unit/transit-zones`](../backend/tests/unit/transit-zones.test.ts#L31) | uses one zone for buses and unknown station endpoints | UC1 Plan Multimodal Trip 5: fares by zones crossed |
| [`unit/transit-zones`](../backend/tests/unit/transit-zones.test.ts#L38) | defaults empty routes to one zone | UC1 Plan Multimodal Trip 5: fares by zones crossed |

</details>

### 2.2. GitHub Actions Configuration Location

`~/.github/workflows/backend.yml` (the `test` job runs the same script, with a `mongo:7.0` service container, then the unit tests with `npm test -- tests/unit/` and the NFR tests with `scripts/run-backend-nfr-tests.sh`)

Each run posts a coverage table for all three runs on its summary page and uploads the three HTML reports as the `backend-coverage` artifact. The combined report is also uploaded to Codacy.

![Passing Backend workflow run with the coverage summary](images/backend-ci-run.png)

### 2.3. Jest Coverage Report Screenshots With Mocks

Each screenshot in 2.3 to 2.5 is that run's HTML coverage report (`backend/coverage/mock/index.html`, `backend/coverage/no-mock/index.html` and `backend/coverage/interface/index.html`), whose heading names the run (see 2.1.3).

![Jest coverage report for tests/mock/](images/backend-coverage-mock.png)

### 2.4. Jest Coverage Report Screenshots Without Mocks

![Jest coverage report for tests/no-mock/](images/backend-coverage-no-mock.png)

### 2.5. Jest Coverage Report Screenshots, Both Combined

![Jest coverage report for tests/mock/ and tests/no-mock/ together](images/backend-coverage-combined.png)

The mocked run has 136 tests and the unmocked run 138 (1 skipped, see 2.1.3), all passing. The combined run covers 92.83% of statements, 82.07% of branches, 95.03% of functions and 95.27% of lines. Every file below 100% is listed in 2.6, with the lines the API tests don't run and why, and 2.6.1 lists the branches they don't exercise.

### 2.6. Lines API Tests Can't Reach

The combined run covers every line of every back-end file except the lines below. Some of them the API can't reach at all, and the rest it could reach, but only with a Google or TransLink response, a profile or a volume of requests that no API test sends. Where the unit tests in `backend/tests/unit/` run a line, the reason says so. API tests build the app with `createApp()` and never start the server process.

| **File** | **Lines** | **Reason** |
| -------- | --------- | ---------- |
| `backend/src/index.ts` | 1–35 | The process entry point: it checks the environment, loads the data key, connects to MongoDB, calls `listen`, and closes the server on SIGINT/SIGTERM. Tests import `createApp()` instead of starting the server, and the test helper connects to the database itself. |
| `backend/src/config/env.ts` | 20 | Rejecting an invalid `PORT`. This runs once when the module is first loaded, and tests can't change the environment before that. |
| `backend/src/config/env.ts` | 26 | Throwing when a required variable is missing. The test setup always provides `GOOGLE_BACKEND_CLIENT_ID` and `GOOGLE_ROUTES_API_KEY`, and `MONGODB_URI` is only read at startup. |
| `backend/src/config/env.ts` | 58, 96–97 | The `mongodbUri` getter and `assertEnv()`, which only `index.ts` calls. |
| `backend/src/middleware/error-handler.middleware.ts` | 32–33 | Handing the error to Express when the response has already started. Every route sends its response in a single call after its work succeeds, except the live update stream, which catches its own errors once its headers have gone out (it ends the stream, and the app reconnects). |
| `backend/src/middleware/rate-limit.middleware.ts` | 45–46 | Dropping finished rate-limit windows once 10,000 users or client addresses are tracked, so memory stays bounded. Reaching it would take 10,000 different users or addresses in one test. |
| `backend/src/services/bc-time.ts` | 37 | The local date in a time zone outside B.C., used to check whether a parking spot without overnight parking would be parked past midnight. Every API test user's profile is in `America/Vancouver`. The unit tests (`bc-time.test.ts`) run it. |
| `backend/src/services/bike-on-transit.ts` | 76 | An Expo or Millennium Line ride with a bike, in a known direction, that misses the rush-hour ban. No bicycle API test plans one. The unit tests (`bike-on-transit.test.ts`) run it. |
| `backend/src/services/bike-station.service.ts` | 93, 96, 102 | Rejecting a station search with a bad cycling distance, candidate count or coordinates. The Planner passes its own configured values, which are checked at startup, and coordinates the controller has already validated. |
| `backend/src/services/bike-station.service.ts` | 121 | Skipping a station with a missing ID or name or invalid coordinates. The API tests' stations all have valid fields: the seeded stations come from TransLink's schedule, and the stubbed transit routes' stops are complete. |
| `backend/src/services/bike-station.service.ts` | 150, 154–171, 188–212, 266–267 | Asking Google Places for more stations when fewer than three were found near the cycling end of a trip, and reading its answer. The API tests run without `GOOGLE_PLACES_API_KEY`, so the lookup stops at the key check and the Planner keeps the stations it found (that path is covered). The unit tests (`bike-station.service.test.ts`) stub Places and run these lines. |
| `backend/src/services/bike-station.service.ts` | 224–225 | Dropping the oldest cached Places answer once more than 100 are cached. The API tests never reach Places (above). |
| `backend/src/services/field-crypto.ts` | 46–53, 66–72 | Loading the data key at startup, and unwrapping it with Cloud KMS in production. Only `index.ts` and the one-time migration script call `loadDataKey()`, and tests use the local `DATA_KEY` from the test setup. The unit tests (`field-crypto.test.ts`) stub KMS and run these lines. |
| `backend/src/services/gtfs-rt-decoder.ts` | 133, 137, 168–178, 185–186, 210, 222–223, 236, 248–249, 261, 272–274, 291, 309, 322 | Decoding parts of a GTFS-realtime feed that the API tests' fake TransLink feeds don't contain: long and overlong varints, 32- and 64-bit fields, truncated fields, and fields the app doesn't use. The fake feeds hold only the fields the app reads. The unit tests (`gtfs-rt-decoder.test.ts`) run all of these lines except 210, 261 and 291 (an unknown field in a stop time, an alert's active period, and a translation). |
| `backend/src/services/live-feeds.ts` | 133–134 | Giving up waiting for TransLink's first answer after 8 s (the poll carries on). The fake TransLink answers at once. The unit tests (`live-feeds.test.ts`) run it. |
| `backend/src/services/live-match.ts` | 55, 62–63, 83–85 | Matching a line that has no short name (like the Expo Line or SeaBus) by its name, and finding a stop by name for a trip saved before #87, which has no stop locations. The API tests' live trips ride the 99 and have stop locations. The unit tests (`live-match.test.ts`) run these lines. |
| `backend/src/services/planner.core.ts` | 272–277 | Ranking two or more of Google's alternative transit routes against an **Arrive by** time. No API test plans with **Arrive by** and gets more than one timed alternative. The unit tests (`planner.core.test.ts`) run it. |
| `backend/src/services/planner.core.ts` | 317 | `chooseRoute`, which only the unit tests call. The Planner calls `rankRoutes` directly. |
| `backend/src/services/planner.core.ts` | 398 | The schedule estimate used when a transit route has no departure or arrival time. Every route details request the Planner sends includes a time, so Google always returns both. |
| `backend/src/services/planner.service.ts` | 575–581 | Asking Google again for a later transit route when the first one leaves before the rider could cycle to it (or has already left). The stubbed transit routes in the bicycle API tests always leave late enough. No test runs it yet. |
| `backend/src/services/planner.service.ts` | 1099 | Adding up step times for part of a transit route that has no timetable times. As for `planner.core.ts` line 398, Google always returns the times. |
| `backend/src/services/route-legs.ts` | 181 | The last `else` when a short walk is merged into a leg next to it. Back-to-back walks are grouped into one first, so a short walk always has a non-walking leg on at least one side. |
| `backend/src/services/translink-api.ts` | 108–109, 112–113 | A TransLink download that fails while its body is read, and a feed over the size limit. The fake TransLink always sends a small, complete body. |
| `backend/src/services/translink-static.ts` | 80 | A TransLink trip ID that isn't in the bundled schedule (an added run, or a newer schedule). The fake feeds use trip IDs from the schedule. The unit tests (`live-match.test.ts`) run it. |

#### 2.6.1. Branches Not Covered

These are the branches the API tests don't exercise, in the files that have any. Most belong to the lines in 2.6, and the rest are fallbacks for values the API always provides.

| **File** | **Branches** | **What isn't exercised** |
| -------- | ------------ | ------------------------ |
| `backend/src/services/planner.service.ts` | 70 | 44 are in the bicycle Planner (#88), in `getDetailedBicycleCandidate`, `getDetailedBikeAboardCandidate` and `screenBicycleCandidates`: Google returning no usable route for one part of a bike trip, the later transit route in 2.6, and fallbacks for missing optional fields. The rest are tie-breakers in the ranking comparators (two routes with the same cost, time or score), and checks that can't fail through the API, like an empty departure time or a chain without a spot. |
| `backend/src/services/bike-station.service.ts` | 58 | 41 are in the Google Places lookup and its checks of each field of a place (2.6). The rest are searches and stations the API can't send (2.6), and ties when nearby stations are merged. |
| `backend/src/services/gtfs-rt-decoder.ts` | 49 | Feed contents the fake TransLink feeds don't have (2.6). |
| `backend/src/services/planner.core.ts` | 44 | Comparing alternatives against an **Arrive by** time and `chooseRoute` (2.6). Bike trip schedules (13) with an **Arrive by** time too early to make, or a transit route without times. A chain through a spot with no cost or a daily rate, a chain that would leave in the past or walk too far, an origin equal to the destination, and comparator tie-breakers. A tie between two alternative routes and a later spot with a better lower bound than the first are covered by the unit tests in `planner.core.test.ts`. |
| `backend/src/services/live-match.ts` | 44 | Lines without a short name and stops found by name (2.6), and the fallbacks in alert matching and arrival prediction for feed fields the fake feeds don't send. |
| `backend/src/services/route-legs.ts` | 39 | Errors for a malformed encoded polyline, choosing a leg's start and end labels when its step has no useful label, and joining two polylines that don't meet at the same point. |
| `backend/src/services/planner.google.service.ts` | 33 | A matrix response that isn't a list or has malformed elements, invalid timestamps, and the fallbacks for optional fields Google always sends in the tests (line names, colours, stop details, distances and step times). |
| `backend/src/services/live-updates.service.ts` | 17 | A feed without its own timestamp, alert periods without a start or that end, alerts without text, and combinations of missing or stale feeds that no API test sends when an update is built. |
| `backend/src/services/field-crypto.ts` | 10 | Loading the key at startup and in production (2.6), a data key that isn't 32 bytes, and a stored value sealed with an unknown key version. |
| `backend/src/services/bike-on-transit.ts` | 9 | Headsigns that name both directions or neither, rides without times or longer than a day, and the ride in 2.6. |
| `backend/src/services/translink-api.ts` | 7 | Redacting the key from an error message, a `Retry-After` header on a refused request, a failure that isn't an `Error`, and the body failures in 2.6. |
| `backend/src/config/env.ts` | 6 | The `PORT` default and checks and a missing required variable (2.6), and a `GOOGLE_PLACES_API_KEY` that is set but blank. |
| `backend/src/middleware/rate-limit.middleware.ts` | 4 | The cleanup in 2.6, and a request with no client address, which Express always sets for a real connection. |
| `backend/src/controllers/trips.controller.ts` | 3 | The live update stream's heartbeat or next check after the app has disconnected, and a stream failure that isn't an `Error`. |
| `backend/src/index.ts` | 2 | The entry point (2.6). |
| `backend/src/services/encryption-migration.service.ts` | 2 | A user without a parking spot list and a trip without `updatedAt`. Every document the migration tests store has both. |
| `backend/src/services/live-feeds.ts` | 2 | A feed with no state yet when a request reads it, which only happens when TransLink's first answer takes longer than 8 s (2.6). |
| `backend/src/services/translink-static.ts` | 2 | A trip ID that isn't a number, and the line in 2.6. |
| `backend/src/services/bc-time.ts` | 1 | The time zone in 2.6. |
| `backend/src/middleware/error-handler.middleware.ts` | 1 | The response that has already started (2.6). |
| `backend/src/services/parking-spot.service.ts` | 1 | An update that returns no parking spot list, which MongoDB always returns. |
| `backend/src/services/plan-quota.service.ts` | 1 | A database error other than the duplicate key that two first requests of the day cause together. |
| `backend/src/services/planner.constants.ts` | 1 | An adult monthly pass with no zones saved. The questionnaire rejects that fare type without zones, so the API can't reach it. |
| `backend/src/services/trip.service.ts` | 1 | Cancellation progress sent for a trip that isn't in the status the change starts from. The API tests only send progress for active trips. |
| `backend/src/services/user.service.ts` | 1 | An upsert that returns no user, which MongoDB never does. |

---

## 3. Tests of Non-Functional Requirements

### 3.1. Test Locations in Git

| **Non-Functional Requirement** | **Location in Git** |
| ------------------------------ | ------------------- |
| **NFR 1: Planning Response Time** (95% of plans within 4 s) | [`backend/tests/nfr/planner.response-time.test.ts#L95`](../backend/tests/nfr/planner.response-time.test.ts#L95) |
| **Planner under load** (issue #89: no `500`s with the limits on) | [`backend/tests/nfr/planner.load.test.ts#L36`](../backend/tests/nfr/planner.load.test.ts#L36) |
| **NFR 3: Live Update Latency** (a TransLink change reaches the app within 60 s) | [`backend/tests/nfr/live-updates.latency.test.ts#L97`](../backend/tests/nfr/live-updates.latency.test.ts#L97) |

Run them from the repository root with `./scripts/run-backend-nfr-tests.sh` (macOS / Linux) or `.\scripts\run-backend-nfr-tests.ps1` (Windows), with Docker running: like the interface script, it starts the test MongoDB unless `MONGODB_TEST_URI` is set. The GitHub Actions `test` job runs the same script on every push and pull request (2.2). The script shows NFR 3's results, but Jest only prints the two Planner tests' `console.log` lines with `--verbose`, so the logs in 3.2 come from `npm test -- tests/nfr/ --coverage=false --verbose --runInBand` in `backend/`, which also runs the three tests one at a time so their timings don't compete.

NFR 3 is the second automated NFR test, in place of the Security test planned at CP2. NFR 2 (Security) is checked by the API tests instead: the unmocked group of every endpoint that needs a session sends a request without a valid one and expects `401`, and the trip and parking spot groups expect `404` for another user's trip or spot. Its HTTPS part is the Caddy deployment, which tests that build the app with `createApp()` don't reach.

### 3.2. Test Verification and Logs

- **Planning Response Time**

  - **Verification:** The test signs in a user with a car, a gas price, a transit fare and three saved parking spots between UBC and Waterfront Station, then sends 20 authenticated `POST /api/routes/plan` requests from UBC to Waterfront with Drive and Transit allowed. It replaces Google Routes with a stub that waits the latencies in [`backend/tests/fixtures/planner-google-latencies.json`](../backend/tests/fixtures/planner-google-latencies.json) (35 ms for the driving matrix, 50 ms for each transit matrix and 40 ms for each route's details) before answering, and answers each matrix for the origins and destinations it was sent. Each plan therefore waits on three Google rounds in a row: the driving and direct transit matrices together, the transit matrix from the spots that survive pruning, and the route details. The timing covers the whole request through Express, the session check, MongoDB, and the Planner's candidate selection, scheduling, pricing and ranking, without depending on Google's speed or charging the API key. It measures each request with `performance.now()`, checks that every response is `200` with three routes, and passes only if the 95th percentile is at most 4,000 ms. The fixture latencies are far below real Google calls, so this measures the time the Planner itself adds, not Google's.
  - **Log Output** (2026-12-03, Node 22.21.0, commit `5085fa1`, see 3.1). The test labels the last line the Planner logs, which is now its `Planner usage` summary rather than the `Planner screening` line.
    ```
    Planner response times ms: 286.8, 193.7, 251.2, 201.1, 188.0, 204.1, 215.8, 187.3, 189.2, 199.1, 207.5, 198.0, 187.2, 198.6, 186.5, 186.5, 186.8, 188.3, 184.2, 202.1
    Planner p95: 251.2 ms. Last plan's screening: Planner usage: modes DRIVE+TRANSIT, 3 Route Matrix calls (7 elements), 4 route-detail calls (0 reused), 3 options
    ```
  - **Pruning tradeoff (issue #86):** The Planner logs one `Planner screening` line per plan, with the Route Matrix elements it priced, the spots it pruned and how long each round took. Before #86 a plan priced every candidate spot's transit, so with `n` spots it priced `2(n + 1)` elements in one round; now it prices `n + 2` in the first round and one more per surviving spot in the second, so it saves exactly one element per pruned spot. In the run above, each plan priced 7 elements for 3 spots instead of 8, so it pruned 1 spot and saved 1 of 8 elements (12.5%). The cost is a second round trip: on the same stub, the code before #86 had a p95 of 135.9 ms, and pruning added about 79 ms in the 2026-11-17 run (57 ms in the 2026-11-15 run), roughly one extra transit matrix call plus run-to-run variation. With real Google latencies the extra round trip costs more, and the saving is only as large as the number of spots pruned, which is zero when every spot could still win. For a user with few saved spots the latency cost outweighs the saving in elements; the saving grows with the number of saved spots near the route, and planning stays well within the 4 s target either way. Asking for alternative transit routes adds no request and stays in the Essentials SKU, so it costs nothing extra.

- **Live Update Latency**

  - **Verification:** The test runs the real app, `GET /api/users/me/trips/:id/live/stream` endpoint, TransLink poller, request quota and test MongoDB, with only TransLink faked (by mocking `fetch`) and the poller and the stream's checks on a fake clock, so minutes of polling run in about a second. For each case it signs in a user, creates an active trip that rides the 99 and then walks, and opens the trip's stream once, as Navigation does. The fake TransLink then publishes a change: a new 300 s delay on the trip's run in one test, and a new alert on its line in the other. To measure the worst case rather than one lucky timing, each test publishes the change at 10 points in the poller's 30 s cycle (every 3 s), with the stream's 5 s checks 0, 1, 2.5 and 4 s out of step with the poller (another rider's trip started the polling earlier), which is 40 runs per test. Each run measures the time from TransLink publishing the change to the event that pushes it, and checks every event is `live: true`. The test prints the worst and mean latency over the 40 runs, and passes only if the worst is at most 60 s. The expected worst case is a change published just after a poll, fetched by the next poll and pushed at the stream's next check, about 30 + 5 s.
  - **Log Output** (2026-12-03, Node 22.21.0, commit `5085fa1`, see 3.1). Both changes reach the app within 33.0 s at worst, against the 60 s target and the expected worst case of about 35 s.
    ```
    NFR 3 delay: worst 32.999 s, mean 17.2 s over 40 phases
    NFR 3 alert: worst 32.999 s, mean 17.2 s over 40 phases
    ```

- **Planner under load (issue #89)**

  - **Verification:** One app instance serves 200 `POST /api/routes/plan` requests from 50 signed-in users on 50 client addresses, 4 each, with 20 in flight at a time. Google is stubbed at the fixture latencies above, and the all-users caps are raised in the environment, as an operator would for a load test, so the test measures the limits and the Google call cap under load rather than the caps. It logs requests per second, the median and 95th-percentile latency and the count of each status, and passes only if no request gets a `500`.
  - **Log Output** (2026-12-03, Node 22.21.0, commit `5085fa1`, see 3.1). Every plan succeeded. The throughput is lower than in the 2026-11-18 run on branch `server-db-robust` (70.9 per second, p95 430.7 ms), but the test only fails on a `500`, and the p95 stays far below NFR 1's 4 s.
    ```
    Planner load: 200 plans in 4.3 s (46.7 per second); median 394.5 ms, p95 794.8 ms; statuses {"200":200}
    Test Suites: 3 passed, 3 total
    Tests:       4 passed, 4 total
    ```

- **Backup restore drill (issue #89)**

  - **Verification:** `scripts/backup-mongo.sh` dumped the local `trailmix` database, encrypted it to a throwaway gpg key and wrote it to a file instead of the bucket. The encrypted file didn't contain the stored user's email. `scripts/restore-mongo.sh` decrypted it into `trailmix_restore_drill`, and the document counts matched the source per collection. The drill database and the throwaway key were then deleted.
  - **Result** (2026-11-18): `sessions` 6 and 6, `trips` 4 and 4, `users` 1 and 1 (source and restored).
  - **Production drill:** The VM's first backup (`trailmix-2026-11-19T0408Z.archive.gz.gpg`, 14 KB) was restored from the bucket into `trailmix_restore_drill` on a key holder's laptop, then compared with production's counts taken right after, with the read-only backup user. The drill database was then deleted.
  - **Result** (2026-11-19, production and restored): `sessions` 6 and 6, `translink_quota` 0 and 0, `trips` 18 and 18, `usages` 0 and 0, `users` 5 and 5.

---

## 4. Front-end Test Specification

### 4.1. Location in Git of Front-end Test Suite:

`frontend/app/src/androidTest/java/com/example/cpen321application/e2e/` (run on the Pixel 9 emulator, API 37 for the run in 4.2, against a local backend started with `npm run dev`, with `RATE_LIMITS_DISABLED=true`)

The end-to-end tests are [`PlanTripTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/PlanTripTest.kt) (4 tests), [`BicyclePlanTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/BicyclePlanTest.kt) (6 tests, #88), [`PlanningPreferencesTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/PlanningPreferencesTest.kt) (2 tests), [`TripLifecycleTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/TripLifecycleTest.kt) (6 tests), [`ParkingSpotTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/ParkingSpotTest.kt) (4 tests) and [`CommuteProfileTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/CommuteProfileTest.kt) (8 tests). The last three, [`SaveParkingSpotTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/SaveParkingSpotTest.kt) (3 tests), [`SearchPlacesTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/SearchPlacesTest.kt) (2 tests) and [`TripHistoryTest.kt`](../frontend/app/src/androidTest/java/com/example/cpen321application/e2e/TripHistoryTest.kt) (3 tests, #90) share `support/E2eSupport.kt`, which is outside `e2e/` because the run script treats the first class in every file there as a test class. They drive the app through Compose testing against the real backend, Google Places and Google Routes, with nothing mocked.

`BackButtonTest`, `NavBarTest` and `QuestionnaireBackTest` use stand-in screens and a fake backend, so they aren't end-to-end tests; they moved from `e2e/` to `androidTest/.../ui/` and `ui/questionnaire/` (#90). The other instrumented tests aren't end-to-end tests either: `data/LiveUpdateParsingTest` parses the live update response, `data/TripProgressParsingTest` sends and reads a cancelled trip's progress, `data/PlanningBicycleApiTest` checks that Bike is sent in plan requests and read from saved preferences, and `ui/planning/` (`BicycleJourneyVisualsTest`, `BicyclePlanningIntegrationTest` and `ModesMenuTest`) checks the Planning and Trip Preview screens with fixed data.

**How to run them:**

1. Start MongoDB (`docker compose up -d mongo`) and, in `backend/`, the backend with `npm run dev`. Set `RATE_LIMITS_DISABLED=true` and, if needed, a raised `PLAN_DAILY_CAP` in `backend/.env` first. The Docker backend doesn't work here: it runs in production mode, which ignores `RATE_LIMITS_DISABLED`. Start this backend before the run script, which uses a backend already on port 3000 and only starts the Docker one when there is none.
2. Set `API_BASE_URL=http://10.0.2.2:3000` in `frontend/local.properties`, so the app reaches the local backend (`10.0.2.2` is the emulator's name for the host). Start the Pixel 9 emulator, and install and open the debug app (`./scripts/run-frontend.sh` or `.\scripts\run-frontend.ps1`).
3. Sign in with a dedicated test account that has finished the questionnaire, not a personal one: before each test, every class in `e2e/` deletes all of the account's parking spots, cancels any active trip, resets its planning preferences and adds a car if it has none. The emulator must run API 30 or later, since the no-connection tests turn airplane mode on (and off again afterwards).
4. From the repository root, run `./scripts/run-frontend-e2e-tests.sh` (macOS / Linux) or `.\scripts\run-frontend-e2e-tests.ps1` (Windows), and press Enter when it asks whether you're signed in.

The tests grant location permission themselves, and after each test they clean up after it: `PlanTripTest` saves its own parking spot through the app and deletes it afterwards, puts back the car `noCarShowsTheProfileBanner` removes, and turns device location back on after `locationOffShowsChooseStartPoint`. `BicyclePlanTest` sets the account's default modes for each test and restores the saved planning preferences afterwards. `PlanningPreferencesTest` restores the saved preferences, `ParkingSpotTest` removes its spots, `CommuteProfileTest` puts back the profile and saves the old gas price again (with a new date), and `TripLifecycleTest` deletes the planned trips it saves and cancels any trip it leaves active. The trips it cancels stay in History, as every cancelled trip does, and don't count in the totals; the one trip `arrivingAtTheDestinationCompletesTheTrip` completes stays and does count. That test moves the emulator to the destination with mock GPS fixes and gives the real location back afterwards. `SaveParkingSpotTest` fills the account to 20 spots with dropped pins for one test and removes every spot it saved. `TripHistoryTest` plans its trips through the backend, deletes the planned ones afterwards, and leaves one completed "Trailmix e2e" trip dated 40 days back, which only shows under **All time**.

Unit tests for the app's logic are in `frontend/app/src/test/java/com/example/cpen321application/`. Sign-in routing and sign-out are covered by `AuthViewModelTest`, and the questionnaire and Profile by `QuestionnaireViewModelTest`, `ProfileViewModelTest` and `DecimalDigitsFieldTest`. The Map tab's search, parking spots, tapped places and location prompts are covered by `MapSearchViewModelTest`, `ParkingSpotsViewModelTest`, `LocationStateTest` and `ParkingSpotFormatTest`. Planning and Trip Preview are covered by `PlanningViewModelTest`, `PlanningFormatTest`, `PreviewFormatTest`, `PreviewGeometryTest` and `FakePlannerApiTest`. The trip lifecycle (issue #74) is covered by `TripHistoryViewModelTest` (save, start, the "End your current trip?" flow, end and delete), `TripTotalsTest`, `TripHistoryListTest`, `CommuteInsightsTest` and `CancelledTripSummaryTest` (History's totals, list, insights and the estimates for trips ended early), and `NavigationFormatTest` (the current leg, arriving, ending early and the Navigation text). Live updates (#87) are covered by `LiveUpdatesViewModelTest` (showing each pushed update, reconnecting with a back-off, falling back to scheduled times, and stopping), `SseReaderTest` (reading the stream's events) and `LiveFormatTest` (the live times, delays and alerts Navigation shows).

### 4.2. Tests

The test designs cover every use case of three features from Requirements_and_Design.md 3.4: **Multimodal Trip Planning** (use cases 9 to 13), **Parking Spots and Place Search** (14 to 17) and **Commute Profile** (4 to 8), and the formal use case **View Trip History** (18) of Trip History and Insights. Each lists the success scenario and the failure scenarios, and says why any step isn't automated.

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

  - **Test Logs:** The CP3 run of `scripts/run-frontend-e2e-tests.sh` on 2026-12-03, at commit `5085fa1` (the front end is unchanged since `ea7b86e`, see 2.1.2), on the Pixel 9 emulator (API 37), against a local backend started with `npm run dev` and `RATE_LIMITS_DISABLED=true`. It runs all 38 end-to-end tests, so the other use cases below point back to it. The Gradle build output and progress lines are trimmed. Gradle's console only prints totals and failures, so each test's result comes from the run's JUnit report in `frontend/app/build/outputs/androidTest-results/connected/debug/`. 35 tests passed, 2 failed and 1 was skipped:
    - `PlanTripTest.locationOffShowsChooseStartPoint` failed when it relaunched the app with location off and first looked for the Map tab: Compose found no screen yet ("No compose hierarchies found"). It passed when `PlanTripTest` and `SearchPlacesTest` were run again straight after (second log), so the failure is in the test's wait for the relaunched app, not in the scenario.
    - `SearchPlacesTest.aSearchWithNoConnectionOffersRetry` failed in both runs, at its last step (see Search Places).
    - `TripHistoryTest.accountWithoutTripsSaysNoTripsYet` only runs on an account with no trips, and this account already had some (see View Trip History).
    ```
    $ ./scripts/run-frontend-e2e-tests.sh
    ==> Backend already running on :3000; using it
    ==> Starting emulator 'Pixel_9' ...
    ==> Emulator ready.
    ==> Building and installing app...
    Installed on 1 device.
    BUILD SUCCESSFUL in 1m 11s
    ==> Launching app...
    ==> Done. Sign in on the emulator to verify.
    ==> Running frontend E2E tests (com.example.cpen321application.e2e.BicyclePlanTest,com.example.cpen321application.e2e.CommuteProfileTest,com.example.cpen321application.e2e.ParkingSpotTest,com.example.cpen321application.e2e.PlanningPreferencesTest,com.example.cpen321application.e2e.PlanTripTest,com.example.cpen321application.e2e.SaveParkingSpotTest,com.example.cpen321application.e2e.SearchPlacesTest,com.example.cpen321application.e2e.TripHistoryTest,com.example.cpen321application.e2e.TripLifecycleTest) ...
    
    > Task :app:connectedDebugAndroidTest
    Starting 38 tests on Pixel_9(AVD) - 17
    com.example.cpen321application.e2e.PlanTripTest > locationOffShowsChooseStartPoint[Pixel_9(AVD) - 17] FAILED
            java.lang.IllegalStateException: No compose hierarchies found in the app. [...]
    com.example.cpen321application.e2e.SearchPlacesTest > aSearchWithNoConnectionOffersRetry[Pixel_9(AVD) - 17] FAILED
            androidx.compose.ui.test.ComposeTimeoutException: Condition still not satisfied after 15000 ms
    com.example.cpen321application.e2e.TripHistoryTest > accountWithoutTripsSaysNoTripsYet[Pixel_9(AVD) - 17] SKIPPED
    Pixel_9(AVD) - 17 Tests 38/38 completed. (1 skipped) (2 failed)
    Tests on Pixel_9(AVD) - 17 failed: There was 2 failure(s).
    BUILD FAILED in 11m 9s
    
    PASSED  BicyclePlanTest.bikeAndTransitProducesARealBicycleJourneyOnTheMapAndTimeline  40.40 s
    PASSED  BicyclePlanTest.bicycleOnlyJourneyCanBePlannedAndDisplayed                    25.76 s
    PASSED  BicyclePlanTest.transitToBikeJourneyShowsTheBicycleHandoffAfterAlighting      39.63 s
    PASSED  BicyclePlanTest.bikeToTransitJourneyShowsTheBicycleHandoffBeforeBoarding      30.93 s
    PASSED  BicyclePlanTest.savedBikeAndTransitPreferencesAreRestoredAfterRelaunch        33.90 s
    PASSED  BicyclePlanTest.driveOnlyAndTransitOnlyPlanningRemainAvailable                16.55 s
    PASSED  CommuteProfileTest.updatingTheGasPriceSavesIt                                  8.23 s
    PASSED  CommuteProfileTest.savingTheVehicleWithNoConnectionShowsTheMessage            18.01 s
    PASSED  CommuteProfileTest.profileWithNoConnectionOffersRetry                         17.36 s
    PASSED  CommuteProfileTest.profileShowsTheSavedCommuteDetails                          4.94 s
    PASSED  CommuteProfileTest.aMonthlyPassWithoutZonesCantBeSaved                         6.85 s
    PASSED  CommuteProfileTest.aGasPriceOutOfRangeIsRejected                               7.96 s
    PASSED  CommuteProfileTest.aBlankFuelConsumptionCantBeSaved                            9.39 s
    PASSED  CommuteProfileTest.editingTransitSavesTheNewFare                               5.70 s
    PASSED  ParkingSpotTest.removingWithNoConnectionKeepsTheSpot                          20.79 s
    PASSED  ParkingSpotTest.aBlankNameCantBeSaved                                         12.93 s
    PASSED  ParkingSpotTest.removingASpotDeletesIt                                        10.34 s
    PASSED  ParkingSpotTest.editingASpotSavesItsNewDetails                                13.04 s
    PASSED  PlanningPreferencesTest.aChosenMaxWalkBecomesTheDefault                       20.04 s
    PASSED  PlanningPreferencesTest.aMaxWalkChosenWithNoConnectionIsNotSaved              28.73 s
    PASSED  PlanTripTest.noCarShowsTheProfileBanner                                       11.77 s
    FAILED  PlanTripTest.locationOffShowsChooseStartPoint                                 13.79 s
    PASSED  PlanTripTest.driveWithNoParkingSpotsShowsTheBanner                            12.22 s
    PASSED  PlanTripTest.plansUpToThreeRoutesAndPreviewsOne                               18.94 s
    PASSED  SaveParkingSpotTest.savingWithNoConnectionKeepsTheDialogOpen                  16.80 s
    PASSED  SaveParkingSpotTest.aPlaceAlreadySavedIsRefused                               17.62 s
    PASSED  SaveParkingSpotTest.aTwentyFirstSpotIsRefused                                  9.01 s
    FAILED  SearchPlacesTest.aSearchWithNoConnectionOffersRetry                           29.14 s
    PASSED  SearchPlacesTest.aSearchWithNoMatchesSaysSo                                    4.38 s
    SKIPPED TripHistoryTest.accountWithoutTripsSaysNoTripsYet                              0.47 s
    PASSED  TripHistoryTest.listsTripsWithTotalsAndOpensOneInPreview                       7.70 s
    PASSED  TripHistoryTest.periodWithoutCompletedTripsSaysSo                              5.04 s
    PASSED  TripLifecycleTest.arrivingAtTheDestinationCompletesTheTrip                    22.77 s
    PASSED  TripLifecycleTest.startNavigatesTheTripAndEndingEarlyCancelsIt                20.49 s
    PASSED  TripLifecycleTest.saveForLaterAddsAPlannedTripToHistory                       11.22 s
    PASSED  TripLifecycleTest.startWhileAnotherTripIsActiveAsksToEndIt                    17.40 s
    PASSED  TripLifecycleTest.saveForLaterWithNoConnectionShowsTheMessage                 18.41 s
    PASSED  TripLifecycleTest.startWithNoConnectionShowsTheMessage                        21.81 s
    ```

  - **Rerun** of the two classes with failures, straight after, the same way the script runs them:
    ```
    $ ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.cpen321application.e2e.PlanTripTest,com.example.cpen321application.e2e.SearchPlacesTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
    Starting 6 tests on Pixel_9(AVD) - 17
    com.example.cpen321application.e2e.SearchPlacesTest > aSearchWithNoConnectionOffersRetry[Pixel_9(AVD) - 17] FAILED
    Finished 6 tests on Pixel_9(AVD) - 17
    BUILD FAILED in 2m 26s
    
    Results (JUnit report, 6 tests, 1 failure, 0 errors, 0 skipped):
    PASSED  PlanTripTest.noCarShowsTheProfileBanner              28.32 s
    PASSED  PlanTripTest.locationOffShowsChooseStartPoint        14.34 s
    PASSED  PlanTripTest.driveWithNoParkingSpotsShowsTheBanner   14.71 s
    PASSED  PlanTripTest.plansUpToThreeRoutesAndPreviewsOne      21.43 s
    FAILED  SearchPlacesTest.aSearchWithNoConnectionOffersRetry  30.21 s
    PASSED  SearchPlacesTest.aSearchWithNoMatchesSaysSo           6.53 s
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
    | 6. The app shows up to three routes labelled Cheapest, Fastest and Balanced. | Tap a route that includes Bike, and check Trip Preview: **Bike to …** and the green bicycle icon and leg on the timeline. For Bike → Transit, **Lock bike at …** (or **Put bike on rack / bring bike aboard at …**) comes before **Board at …**; for Transit → Bike, **Get off at …** comes before **Pick up bike at …** (or **Take bike off at …**); for bicycle only, there is no **Get off at**. With Drive only and then Transit only, a Drive route and then a Transit route show. |
    | Saved Bike preference | `savedBikeAndTransitPreferencesAreRestoredAfterRelaunch`: save Bike and Transit as the default modes, relaunch the app, plan again without opening the modes menu, and check a Bike and Transit route still shows. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  BicyclePlanTest.bikeAndTransitProducesARealBicycleJourneyOnTheMapAndTimeline  40.40 s
    PASSED  BicyclePlanTest.bicycleOnlyJourneyCanBePlannedAndDisplayed                    25.76 s
    PASSED  BicyclePlanTest.transitToBikeJourneyShowsTheBicycleHandoffAfterAlighting      39.63 s
    PASSED  BicyclePlanTest.bikeToTransitJourneyShowsTheBicycleHandoffBeforeBoarding      30.93 s
    PASSED  BicyclePlanTest.savedBikeAndTransitPreferencesAreRestoredAfterRelaunch        33.90 s
    PASSED  BicyclePlanTest.driveOnlyAndTransitOnlyPlanningRemainAvailable                16.55 s
    ```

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

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, since `plansUpToThreeRoutesAndPreviewsOne` covers both use cases. It passed in both runs:
    ```
    PASSED  PlanTripTest.plansUpToThreeRoutesAndPreviewsOne  18.94 s
    ```


- **Use Case: Set Planning Preferences** ([Requirements_and_Design.md 3.4, use case 10](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. In Planning, the user opens **Walk ≤ N min ▾** and picks a longest walk. | `aChosenMaxWalkBecomesTheDefault`: plan from UBC to Waterfront Station and wait for the plan, so the saved preferences have loaded, then open the chip and pick a walk that isn't the saved one. |
    | 2. The app plans again with it and saves it as the user's default. | Wait until the backend's saved `maxWalkMinutes` is the new walk. |
    | 3. The next Planning starts from the saved default. | Close and relaunch the app, plan again, and check the chip shows the new walk. The saved preferences are put back afterwards. |
    | Default modes | Not automated through the app: no screen saves the default modes. `BicyclePlanTest.savedBikeAndTransitPreferencesAreRestoredAfterRelaunch` saves them through the backend and checks that Planning uses them. |
    | Failure: there is no connection when the walk is chosen, so the trip uses it but it isn't saved. | `aMaxWalkChosenWithNoConnectionIsNotSaved`: plan, turn airplane mode on, pick a new walk and check the chip shows it, turn airplane mode off, check the backend still has the old walk, then relaunch and check Planning starts from the old walk. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  PlanningPreferencesTest.aChosenMaxWalkBecomesTheDefault           20.04 s
    PASSED  PlanningPreferencesTest.aMaxWalkChosenWithNoConnectionIsNotSaved  28.73 s
    ```

- **Use Case: Save Trip for Later** ([Requirements_and_Design.md 3.4, use case 12](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. In Trip Preview, the user taps **Save for later**. | `saveForLaterAddsAPlannedTripToHistory`: plan from UBC to Waterfront Station, open the first route, and tap **Save for later**. |
    | 2. The app saves the route as a planned trip and shows "Saved to History". | Wait for "Saved to History", and check the backend has exactly one new trip, `PLANNED`. |
    | 3. The trip shows in History with **Start** and **Delete**. | Open the History tab and check a trip to Waterfront Station shows with **Start** and **Delete**. The trip is deleted afterwards. |
    | Failure: there is no connection, so the app shows "Couldn't update the trip. Check your connection and try again." and stays in Trip Preview. | `saveForLaterWithNoConnectionShowsTheMessage`: open a route, turn airplane mode on, tap **Save for later**, check the message shows and **Save for later** is still on screen, then turn airplane mode off and check the backend has no new trip. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  TripLifecycleTest.saveForLaterAddsAPlannedTripToHistory        11.22 s
    PASSED  TripLifecycleTest.saveForLaterWithNoConnectionShowsTheMessage  18.41 s
    ```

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

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  TripLifecycleTest.startNavigatesTheTripAndEndingEarlyCancelsIt  20.49 s
    PASSED  TripLifecycleTest.arrivingAtTheDestinationCompletesTheTrip      22.77 s
    PASSED  TripLifecycleTest.startWhileAnotherTripIsActiveAsksToEndIt      17.40 s
    PASSED  TripLifecycleTest.startWithNoConnectionShowsTheMessage          21.81 s
    ```

**Feature: Parking Spots and Place Search**

- **Use Case: Search Places** ([Requirements_and_Design.md 3.4, use case 14](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user types in the Map tab's search box, and the app suggests places. | Every end-to-end test above and below: type the place's name and wait for a suggestion that contains it. |
    | 2. The user picks a suggestion, or taps a place on the map, and the app opens its sheet. | Tap the first matching suggestion and wait for **Directions** on its sheet. Tapping a place on the map isn't automated: the map's labels aren't visible to Compose's test APIs. |
    | Failure: Google Places finds nothing, so the app shows "No places found". | `SearchPlacesTest.aSearchWithNoMatchesSaysSo`: type letters no place is called, check "No places found" shows and no suggestion does. |
    | Failure: Google Places can't be reached, so the app shows "Couldn't search. Check your connection." with **Retry**. | `SearchPlacesTest.aSearchWithNoConnectionOffersRetry`: turn airplane mode on, search for Waterfront Station, check the message shows, turn airplane mode off, tap **Retry**, and check Waterfront Station is suggested. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above. Steps 1 and 2 pass in every other end-to-end test, which all search for a place. `aSearchWithNoConnectionOffersRetry` failed in both runs at its last step: the message and **Retry** showed with airplane mode on, but after airplane mode went off (the test waits until the device has a validated network and the backend answers) and **Retry** was tapped, no Waterfront Station suggestion showed within 15 s. The cause isn't known yet: the app or the Google Places SDK may not recover the connection by the time **Retry** asks again, or the test may not wait long enough.
    ```
    PASSED  SearchPlacesTest.aSearchWithNoMatchesSaysSo           4.38 s
    FAILED  SearchPlacesTest.aSearchWithNoConnectionOffersRetry  29.14 s
    ```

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

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed. Steps 1 to 4 are the first part of every `ParkingSpotTest` test and of `plansUpToThreeRoutesAndPreviewsOne`.
    ```
    PASSED  SaveParkingSpotTest.aTwentyFirstSpotIsRefused                  9.01 s
    PASSED  SaveParkingSpotTest.aPlaceAlreadySavedIsRefused               17.62 s
    PASSED  SaveParkingSpotTest.savingWithNoConnectionKeepsTheDialogOpen  16.80 s
    PASSED  PlanTripTest.plansUpToThreeRoutesAndPreviewsOne               18.94 s
    ```

- **Use Case: Edit Parking Spot** ([Requirements_and_Design.md 3.4, use case 16](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On a saved spot's sheet, the user taps **Edit**. | `editingASpotSavesItsNewDetails`: save the test spot (Save Parking Spot, steps 1 to 4), tap **Edit** on its sheet, and wait for "Edit parking spot". |
    | 2. The user changes the name, cost or overnight rule and taps **Save**. | Replace the name, enter a cost of 3, pick **per hour**, and tap **Save**. |
    | 3. The app saves the spot and its sheet shows the new details. | Wait for the new name on the sheet, check the dialog closed and "$3.00 per hour" shows, and check the backend has the new name, 300 cents and `HOUR`. The spot is removed afterwards. |
    | Failure: the name is blank or the cost is invalid, so the field is marked and **Save** stays disabled. | `aBlankNameCantBeSaved`: clear the name, check "Enter a name" shows and **Save** is disabled, tap **Cancel**, and check the backend still has the old name. An invalid cost isn't automated. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  ParkingSpotTest.editingASpotSavesItsNewDetails  13.04 s
    PASSED  ParkingSpotTest.aBlankNameCantBeSaved           12.93 s
    ```

- **Use Case: Remove Parking Spot** ([Requirements_and_Design.md 3.4, use case 17](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On a saved spot's sheet, the user taps **Remove parking spot**, or **Remove** on a P marker's sheet. | `removingASpotDeletesIt`: save the test spot, then tap **Remove parking spot**. Opening a P marker's sheet isn't automated. |
    | 2. The app asks "Remove this parking spot?", and the user taps **Remove**. | Check the dialog shows and tap **Remove**. |
    | 3. The app removes the spot, shows "Parking spot removed", and the sheet offers **Save as parking spot** again. | Wait for "Parking spot removed" and **Save as parking spot**, and check the backend no longer has the spot. |
    | Failure: there is no connection, so the app shows "Couldn't remove. Check your connection and try again." and the spot stays. | `removingWithNoConnectionKeepsTheSpot`: turn airplane mode on, remove the spot, check the message shows and **Remove parking spot** is still on the sheet, then turn airplane mode off and check the backend still has the spot. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  ParkingSpotTest.removingASpotDeletesIt                10.34 s
    PASSED  ParkingSpotTest.removingWithNoConnectionKeepsTheSpot  20.79 s
    ```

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

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  CommuteProfileTest.profileShowsTheSavedCommuteDetails   4.94 s
    PASSED  CommuteProfileTest.profileWithNoConnectionOffersRetry  17.36 s
    ```

- **Use Case: Edit Vehicle** ([Requirements_and_Design.md 3.4, use case 6](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps the Vehicle section's **Edit**. | `PlanTripTest.noCarShowsTheProfileBanner`: tap **Profile**, then the Vehicle section's **Edit**. |
    | 2. The user answers "Do you drive?" and, for Yes, the car's make, model, colour and fuel use, and taps **Save**. | Answer **No** and tap **Save**. Choosing another car isn't automated. |
    | 3. The app saves it, and Profile shows the new answer. | Wait for "You don't drive" on Profile. The car is put back afterwards. |
    | Failure: a required answer is missing or invalid, so it's marked and nothing is saved. | `CommuteProfileTest.aBlankFuelConsumptionCantBeSaved`: open Edit vehicle, delete the fuel consumption, tap **Save**, check "Required" shows and the screen stays open, check the backend's car hasn't changed, then go Back and **Discard**. |
    | Failure: there is no connection, so the app shows "Couldn't save. Check your connection and try again." | `CommuteProfileTest.savingTheVehicleWithNoConnectionShowsTheMessage`: open Edit vehicle, turn airplane mode on, tap **Save**, check the message shows and the screen stays open, then turn airplane mode off and check the backend's car hasn't changed. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  PlanTripTest.noCarShowsTheProfileBanner                             11.77 s
    PASSED  CommuteProfileTest.aBlankFuelConsumptionCantBeSaved                  9.39 s
    PASSED  CommuteProfileTest.savingTheVehicleWithNoConnectionShowsTheMessage  18.01 s
    ```

- **Use Case: Edit Transit** ([Requirements_and_Design.md 3.4, use case 7](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps the Transit section's **Edit**. | `editingTransitSavesTheNewFare`: tap **Profile**, then the Transit section's **Edit**, and wait for "How do you usually pay for transit?". |
    | 2. The user picks how they pay (and the zones of an adult monthly pass) and taps **Save**. | Pick **U-Pass BC** (or **Tap a credit/debit card or phone** if the account already has U-Pass) and tap **Save**. |
    | 3. The app saves it, and Profile shows the new fare. | Wait for the edit screen to close, check the new fare shows on Profile, and check the backend has the new fare type. The profile is put back afterwards. |
    | Failure: an adult monthly pass has no zones, so the app shows "Please choose an option" and saves nothing. | `aMonthlyPassWithoutZonesCantBeSaved`: set the account's fare to contactless through the backend, open Edit transit, pick **Adult monthly pass** without zones, tap **Save**, check "Please choose an option" shows and the screen stays open, check the backend still has contactless, then go Back and **Discard**. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  CommuteProfileTest.editingTransitSavesTheNewFare         5.70 s
    PASSED  CommuteProfileTest.aMonthlyPassWithoutZonesCantBeSaved   6.85 s
    ```

- **Use Case: Update Gas Price** ([Requirements_and_Design.md 3.4, use case 8](Requirements_and_Design.md#34-use-case-description))

  - **Expected Behaviors:**

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. On Profile, the user taps **Update** next to Last gas price, which drivers have. | `updatingTheGasPriceSavesIt`: tap **Profile**, then **Update**, and wait for the "Price (¢/L)" field. |
    | 2. The user types a price from 50.0 to 400.0 ¢/L and taps **Save**. | Delete the saved price digit by digit, type 1, 8, 9 and 9 (189.9 ¢/L), and tap **Save**. |
    | 3. The app saves it with today's date, and Profile shows it. | Wait for "189.9 ¢/L, updated …", check the dialog closed, and check the backend has 189.9. The old price is saved again afterwards. |
    | Failure: the price is outside 50.0 to 400.0 ¢/L, so the app shows "Enter a price between 50.0 and 400.0" and the dialog stays open. | `aGasPriceOutOfRangeIsRejected`: type 30.0, tap **Save**, check the message shows and the dialog stays open, and check the backend's price hasn't changed. |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above, all passed:
    ```
    PASSED  CommuteProfileTest.updatingTheGasPriceSavesIt      8.23 s
    PASSED  CommuteProfileTest.aGasPriceOutOfRangeIsRejected   7.96 s
    ```

**Feature: Trip History and Insights**

- **Use Case: View Trip History** ([Requirements_and_Design.md, Use Case 5](Requirements_and_Design.md#uc5), #90)

  - **Expected Behaviors:** `TripHistoryTest` plans a transit route from UBC to Waterfront through the backend and saves its trips from it (places named "Trailmix e2e history …"), so it doesn't depend on the account's history. The app loads the history once, when it opens, so each test saves its trips before opening the app. Each run's trip names end with the time it started, since completed trips from earlier runs stay. Planned trips are deleted afterwards. A completed trip can't be deleted through the API, so the one it saves is dated 40 days back, where it only shows under **All time** and doesn't change the default view.

    | **Scenario Steps** | **Test Case Steps** |
    | ------------------ | ------------------- |
    | 1. The user opens the History tab. | Every test: tap **History** and wait for the "Last 14 days" menu. |
    | 2. The app lists the trips of the last 14 days, newest first, or shows "No trips yet." or "No trips in this period." if there are none. | `listsTripsWithTotalsAndOpensOneInPreview`: check the planned test trip's row shows and the 40-day-old completed one doesn't. `accountWithoutTripsSaysNoTripsYet`: only on an account with no trips (skipped otherwise, since completed and cancelled trips can't be deleted), check "No trips yet." shows. "No trips in this period." isn't automated, for the same reason. |
    | 3. Above the list, the app shows the totals of the period's completed trips, or "No completed trips in this period." if none were completed. | `listsTripsWithTotalsAndOpensOneInPreview`: after choosing **All time**, check "Totals from …" shows. `periodWithoutCompletedTripsSaysSo`: unless the account completed a trip in the last 14 days (then it's skipped; `TripLifecycleTest.arrivingAtTheDestinationCompletesTheTrip` completes one), save a planned trip and check "No completed trips in this period." shows. |
    | 4. The user changes the date range or the sort, and the list and totals update. | `listsTripsWithTotalsAndOpensOneInPreview`: choose **All time** and then **Lowest cost**, check the menu reads "All time · Lowest cost", the totals show, and the completed trip's row is now in the list. |
    | 5. The user taps a trip, and the app opens it read-only in Trip Preview, with **Plan again**. | Same test: tap the completed trip's row, and check **Plan again** shows and **Start** doesn't. |
    | 2a. Loading fails, so the app shows "Couldn't load trip history. Check your connection and try again." with **Retry**. | Not automated end to end: the app loads the history once, right after it checks the session when it opens. With no connection at that point it stops at "Couldn't reach Trailmix" before History, and once History has loaded it doesn't load again, so only a connection lost between those two requests reaches this message. The unit test `TripHistoryViewModelTest.loadingFailureShowsTheMessageAndRetryLoads` checks the message and **Retry**. |
    | 5a. The trip was saved by an earlier version of the app, without the details Trip Preview needs, so it can't be opened. | Not automated: the API can no longer save a trip without its route. The API tests "Trip saved before CP2 loads with defaults" and "Trip saved before CP2 counts as COMPLETED" check such trips, and the app doesn't make a row tappable when its trip has no route (`TripHistoryRow` in `TripHistoryScreen.kt`). |

  - **Test Logs:** from the CP3 run under Plan Multimodal Trip above. `accountWithoutTripsSaysNoTripsYet` was skipped, as designed, since the test account already had trips, and completed and cancelled trips can't be deleted.
    ```
    PASSED  TripHistoryTest.listsTripsWithTotalsAndOpensOneInPreview   7.70 s
    PASSED  TripHistoryTest.periodWithoutCompletedTripsSaysSo          5.04 s
    SKIPPED TripHistoryTest.accountWithoutTripsSaysNoTripsYet          0.47 s
    ```
