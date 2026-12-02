# Code Review

## 1. Change History

| **Change Date**   | **Modified Sections** | **Rationale** |
| ----------------- | --------------------- | ------------- |
| 2026-10-16        | 2.4 | Justified the "Promise returned in function argument" warnings on the Express routes (issue #10) |
| 2026-10-19        | 2.4 | Justified the "Promise returned in function argument" warning on the chained route and the "Unsafe return of an error typed value" warning in its tests (issue #7) |
| 2026-10-20        | 2.1, 2.2, 2.3, 2.4, 3 | Added the commit Codacy ran on and the Codacy screenshots for CP1, noted that the remaining issues are carried forward to CP2, and noted that the manual review is filled in after the class peer review |
| 2026-11-04        | 2.1, 2.2, 2.3, 2.4 | Updated the commit Codacy ran on and the Codacy screenshots for CP2, after the Planner (#72), Planning and Trip Preview (#73) and trip lifecycle (#74) merged. Grouped the justifications by code pattern, added the new false positives with citations, and removed the `routes.chained` justifications, since that endpoint and its tests were deleted |
| 2026-11-04        | 2.1, 2.4 | Fixed the 43 issues that couldn't be justified (#82), and updated the commit Codacy ran on and the line links that moved |
| 2026-11-18        | 3, 3.1, 3.2 | Filled in the CP3 peer review: the review we performed of ExploreUBC (scores, major fault and screenshots) and the review ExploreUBC gave us (scores and the rate-limiting fault), and removed the note that the section would be filled in later |
| 2026-11-30        | 2.1 | CP3 TA feedback: removed the claim that later commits only change documentation, which is false |
| 2026-11-30        | 3.3 | Filled in the actions we took on the rate-limiting fault ExploreUBC reported (#89) |
| 2026-12-01        | 2.4 | Went through the 94 issues Codacy reported on `main` after the live updates (#87), encryption (#89), bicycle (#107), cancelled trip (#108) and test review (#110) merges. Fixed 32: split the 16 functions detekt found too long (14 composables, `timelineRows` and a test helper), cut the parameter lists of `CasedPolyline` and `TimelineItem`, moved the planning preferences out of `TripPlan.kt`, replaced the labelled return in `TripPreview.kt`, split the TransLink station generator's `generate`, and fixed the unused variable, optional chain, ternary formatting, `NodeJS` global, `type` alias, `Map` key, `require-await` and type assertion issues in the backend. Justified the other 62 with citations, adding new patterns for the timing attack, `fs` filename, `no-void`, `require-await`, Bandit `B310` and detekt `TooManyFunctions` false positives, and updated the line links that moved |
| 2026-12-02        | 2.4 | Codacy's ESLint had stopped partway through every analysis since 2026-11-18, because `security-node/detect-unhandled-async-errors` crashes on a `try` without a `catch` in an `async function` declaration, so the ESLint issues it showed were left over from older runs. After the crash was fixed (#112), the first full run reported 101 issues. Fixed 6: four multi-line ternaries, an always-false `closed` check in `trips.controller.ts`, and an `eslint-disable` comment that named `no-require-imports` by its old name. Justified the other 95, adding a new pattern for `prefer-nullish-coalescing` and the new locations of the existing patterns (mostly code from #89 that Codacy's ESLint had never finished checking), and updated the line links that moved |
| 2026-12-02        | 2.4 | Checked the Codacy setup against the course's requirements: turned off Pylint, Prospector and Bandit, which had been enabled on the repository besides detekt, ESLint and Trivy, and removed the two inline suppressions of Codacy rules (an `eslint-disable` comment in `field-crypto.test.ts` and a detekt `LongParameterList` suppression in `FakePlannerApi.kt`) by fixing the code instead. Removed the Bandit `B310` justification, since Bandit no longer runs. Justified the two remaining departures from the provided setup: the `ignorePatterns` added to `.eslintrc.json` and two compiler `@Suppress("DEPRECATION")` annotations |

---

## 2. Automated Code Review Results

### 2.1. Commit Hash Where Codacy Ran

`4af7b0632009b09bca8502b04ef34cc77fee5e7a`

This is the last commit on `main` that changes code, the same one the tests run on (see `Testing.md` 2.1.2).

### 2.2. Unfixed Issues per Codacy Category

![Codacy issues breakdown by category](images/codacy-issues-breakdown.png)

![Codacy quality evolution over the last 7 days](images/codacy-quality-evolution.png)

### 2.3. Unfixed Issues per Codacy Code Pattern

![Codacy Issues page with the open issues grouped by code pattern](images/codacy-issues-patterns.png)

The issues under the "Others" category are:

![The issues under the "Others" code pattern group](images/codacy-issues-others.png)

### 2.4. Justifications for Unfixed Issues

Every issue left open in 2.2 and 2.3 is listed below, grouped by code pattern. Each one is a false positive or a rule that doesn't fit the code it flags, and the justification says why, with a source. The line links point at the current code.

- **Code Pattern: Promise returned in function argument where a void return was expected** (`@typescript-eslint/no-misused-promises`)

  1. **Issues**

     - **Location in Git:** [`backend/src/routes/auth.route.ts#L7`](../backend/src/routes/auth.route.ts#L7), [`#L8`](../backend/src/routes/auth.route.ts#L8), [`backend/src/routes/users.route.ts#L15`](../backend/src/routes/users.route.ts#L15), [`#L17`](../backend/src/routes/users.route.ts#L17) to [`#L28`](../backend/src/routes/users.route.ts#L28) (13 issues, one per route), [`backend/src/routes/planner.route.ts#L8`](../backend/src/routes/planner.route.ts#L8), and the 3 issues ignored in Codacy in CP1 on [`backend/src/routes/vehicles.route.ts#L7`](../backend/src/routes/vehicles.route.ts#L7) and [`#L8`](../backend/src/routes/vehicles.route.ts#L8)
     - **Justification:** The rule's `checksVoidReturn` option reports a promise-returning function passed where a function returning `void` is expected, because a plain callback that returns a promise can lose its rejection ([typescript-eslint: no-misused-promises](https://typescript-eslint.io/rules/no-misused-promises/#checksvoidreturn)). Express 5 route handlers don't have that problem. Express documents that "starting with Express 5, route handlers and middleware that return a Promise will call `next(value)` automatically when they reject or throw an error" ([Express: Error Handling](https://expressjs.com/en/guide/error-handling.html#catching-errors)), so every rejection from `requireSession` or a controller reaches our error handler. Express 5's own types (`@types/express-serve-static-core` 5) declare a handler's return type as `unknown`, not `void`, so with the installed types the rule has nothing to report. Codacy reports it because its analysis doesn't load the project's installed type definitions. The mocked API tests show it in practice: a failing database call returns a 500 instead of crashing the server. Wrapping every handler to silence the rule would add code that does nothing Express 5 doesn't already do.

- **Code Pattern: Unsafe return of an error typed value, unsafe argument, and redundant type constituents** (`@typescript-eslint/no-unsafe-return`, `@typescript-eslint/no-unsafe-argument`, `@typescript-eslint/no-redundant-type-constituents`)

  1. **Issues**

     - **Location in Git:** [`backend/src/services/google.service.ts#L13`](../backend/src/services/google.service.ts#L13), [`backend/tests/mock/auth.google.test.ts#L22`](../backend/tests/mock/auth.google.test.ts#L22), [`#L100`](../backend/tests/mock/auth.google.test.ts#L100), [`backend/tests/helpers/auth.ts#L72`](../backend/tests/helpers/auth.ts#L72), [`#L73`](../backend/tests/helpers/auth.ts#L73), [`backend/tests/mock/routes.plan.test.ts#L96`](../backend/tests/mock/routes.plan.test.ts#L96), [`#L101`](../backend/tests/mock/routes.plan.test.ts#L101), [`#L1665`](../backend/tests/mock/routes.plan.test.ts#L1665), [`backend/tests/no-mock/users.planning-preferences.test.ts#L57`](../backend/tests/no-mock/users.planning-preferences.test.ts#L57), [`backend/src/services/field-crypto.ts#L54`](../backend/src/services/field-crypto.ts#L54), [`backend/tests/mock/rate-limits-disabled.test.ts#L37`](../backend/tests/mock/rate-limits-disabled.test.ts#L37), [`#L67`](../backend/tests/mock/rate-limits-disabled.test.ts#L67), [`#L83`](../backend/tests/mock/rate-limits-disabled.test.ts#L83), [`#L100`](../backend/tests/mock/rate-limits-disabled.test.ts#L100), [`backend/tests/no-mock/rate-limits.test.ts#L46`](../backend/tests/no-mock/rate-limits.test.ts#L46), [`#L83`](../backend/tests/no-mock/rate-limits.test.ts#L83), [`#L100`](../backend/tests/no-mock/rate-limits.test.ts#L100), [`backend/tests/mock/routes.plan-limits.test.ts#L223`](../backend/tests/mock/routes.plan-limits.test.ts#L223), [`#L246`](../backend/tests/mock/routes.plan-limits.test.ts#L246), [`backend/tests/mock/routes.plan-google.test.ts#L24`](../backend/tests/mock/routes.plan-google.test.ts#L24), [`backend/tests/no-mock/encryption-migration.test.ts#L64`](../backend/tests/no-mock/encryption-migration.test.ts#L64), [`#L66`](../backend/tests/no-mock/encryption-migration.test.ts#L66), [`backend/tests/nfr/planner.load.test.ts#L64`](../backend/tests/nfr/planner.load.test.ts#L64)
     - **Justification:** Each line uses a type from an installed package: `OAuth2Client`, `TokenPayload` and the KMS client from `GoogleAuth` (in `field-crypto.ts`) from `google-auth-library`, and the requests and responses of `supertest` (`@types/supertest`) in the tests. "Error typed" is what typescript-eslint calls a type TypeScript couldn't resolve, and type-aware rules can only work when the linter has the project's full type information, including its dependencies ([typescript-eslint: Linting with Type Information](https://typescript-eslint.io/getting-started/typed-linting/)). Codacy lints without the installed packages, so these types become the error type, which the rules then treat like `any`. With the real types these are an `OAuth2Client`, a `TokenPayload`, a typed KMS response, and a `supertest` `Test` or `Response`, and `npm run typecheck` (strict mode, run in CI on every push) passes with no errors.

- **Code Pattern: Generic Object Injection Sink** (`security/detect-object-injection`)

  1. **Issues**

     - **Location in Git:** [`backend/src/config/env.ts#L24`](../backend/src/config/env.ts#L24), [`#L32`](../backend/src/config/env.ts#L32), [`backend/src/services/live-feeds.ts#L103`](../backend/src/services/live-feeds.ts#L103), [`#L160`](../backend/src/services/live-feeds.ts#L160), [`#L163`](../backend/src/services/live-feeds.ts#L163), [`#L164`](../backend/src/services/live-feeds.ts#L164), [`#L168`](../backend/src/services/live-feeds.ts#L168), [`#L182`](../backend/src/services/live-feeds.ts#L182), [`backend/src/services/live-match.ts#L100`](../backend/src/services/live-match.ts#L100), [`backend/src/services/live-updates.service.ts#L128`](../backend/src/services/live-updates.service.ts#L128), [`backend/src/services/planner.constants.ts#L23`](../backend/src/services/planner.constants.ts#L23), [`#L25`](../backend/src/services/planner.constants.ts#L25), [`#L27`](../backend/src/services/planner.constants.ts#L27), [`backend/src/services/planner.service.ts#L1089`](../backend/src/services/planner.service.ts#L1089), [`#L1090`](../backend/src/services/planner.service.ts#L1090), [`#L1296`](../backend/src/services/planner.service.ts#L1296), [`#L1344`](../backend/src/services/planner.service.ts#L1344), [`backend/src/services/planner.google.service.ts#L303`](../backend/src/services/planner.google.service.ts#L303), [`#L304`](../backend/src/services/planner.google.service.ts#L304), [`backend/src/services/bike-on-transit.ts#L91`](../backend/src/services/bike-on-transit.ts#L91), [`backend/src/services/plan-quota.service.ts#L25`](../backend/src/services/plan-quota.service.ts#L25), [`backend/src/services/field-crypto.ts#L87`](../backend/src/services/field-crypto.ts#L87), [`#L94`](../backend/src/services/field-crypto.ts#L94), [`backend/src/middleware/rate-limit.middleware.ts#L69`](../backend/src/middleware/rate-limit.middleware.ts#L69), [`backend/src/services/route-legs.ts#L150`](../backend/src/services/route-legs.ts#L150), [`#L159`](../backend/src/services/route-legs.ts#L159), [`#L166`](../backend/src/services/route-legs.ts#L166), [`backend/src/services/translink-api.ts#L79`](../backend/src/services/translink-api.ts#L79), [`backend/src/services/translink-static.ts#L74`](../backend/src/services/translink-static.ts#L74), [`backend/tests/mock/routes.plan.test.ts#L375`](../backend/tests/mock/routes.plan.test.ts#L375), [`backend/tests/no-mock/routes.plan.test.ts#L97`](../backend/tests/no-mock/routes.plan.test.ts#L97), [`backend/tests/mock/rate-limits-disabled.test.ts#L117`](../backend/tests/mock/rate-limits-disabled.test.ts#L117), [`backend/tests/mock/users.trips-live-stream.test.ts#L56`](../backend/tests/mock/users.trips-live-stream.test.ts#L56)
     - **Justification:** The rule flags every `object[variable]`, whatever the variable is ([eslint-plugin-security: detect-object-injection](https://github.com/eslint-community/eslint-plugin-security/blob/main/docs/rules/detect-object-injection.md)). The risk is a key the user controls, such as `__proto__`, reaching a property lookup or assignment ([OWASP: Prototype Pollution Prevention](https://cheatsheetseries.owasp.org/cheatsheets/Prototype_Pollution_Prevention_Cheat_Sheet.html)). None of these keys come from a user. In `planner.service.ts`, `planner.google.service.ts`, `route-legs.ts`, `live-updates.service.ts`, `translink-static.ts` (a binary search), the two `routes.plan` tests and `rate-limits-disabled.test.ts`, the key is a number index into an array. In `live-match.ts` it is `directionId`, which loops over the literal `[0, 1]`. In `live-feeds.ts`, `translink-api.ts` and `users.trips-live-stream.test.ts` it is a `FeedKind`, typed `'tripUpdates' | 'alerts'` and taken from the code's own `KINDS` list. In `planner.constants.ts` it is `tier`, typed `0 | 1 | 2` and computed from a zone count. In `bike-on-transit.ts` it is `direction`, a `LineDirection` that `headsignDirection` returns and the line above checks isn't `null`. In `rate-limit.middleware.ts` it is `name`, typed `keyof Limiters` and passed as a literal by the routes. In `field-crypto.ts`, line 87 reads `this[key]` inside a `JSON.stringify` replacer, where `key` is a property `JSON.stringify` itself found on the object being sealed, and the value is only read, never assigned. Line 94 reads the constant `DATE_TAG`. In `env.ts` and `plan-quota.service.ts` it is the name of an environment variable, which only the code passes in.

- **Code Pattern: Detect console.log() with non Literal argument** (`security-node/detect-crlf`)

  1. **Issues**

     - **Location in Git:** [`backend/src/index.ts#L14`](../backend/src/index.ts#L14), [`backend/src/services/translink-quota.ts#L49`](../backend/src/services/translink-quota.ts#L49), [`backend/tests/nfr/planner.response-time.test.ts#L145`](../backend/tests/nfr/planner.response-time.test.ts#L145), [`#L146`](../backend/tests/nfr/planner.response-time.test.ts#L146), [`backend/tests/nfr/planner.load.test.ts#L69`](../backend/tests/nfr/planner.load.test.ts#L69), [`backend/src/scripts/encrypt-existing.ts#L20`](../backend/src/scripts/encrypt-existing.ts#L20), [`#L21`](../backend/src/scripts/encrypt-existing.ts#L21)
     - **Justification:** The rule guards against log injection, where a user-supplied string with line breaks forges extra log lines ([OWASP: Log Injection](https://owasp.org/www-community/attacks/Log_Injection)). None of these lines log user input. `index.ts` logs `env.port`, which `env.ts` parses as an integer at startup. `translink-quota.ts` logs the day, which `pacificDay` formats as `YYYY-MM-DD` from a `Date`, and two numbers. The NFR tests log response times formatted with `toFixed`, the test's own screening mode, and a `JSON.stringify` of the count of each status code. `encrypt-existing.ts` logs a `JSON.stringify` of the migration's `MigrationReport`, which holds only counts. `JSON.stringify` writes a line break inside a string as the two characters `\n`, so its output is one line. None of them can contain a line break.

- **Code Pattern: Unsafe Regular Expression** (`security/detect-unsafe-regex`)

  1. **Issue**

     - **Location in Git:** [`backend/src/services/planner.google.service.ts#L91`](../backend/src/services/planner.google.service.ts#L91)
     - **Justification:** The pattern is `/^\d+(\.\d+)?s$/`, which reads Google's durations like `"900s"`. A regular expression is only open to ReDoS when it can match the same text in many ways, as with nested or overlapping quantifiers like `(a+)+` ([OWASP: ReDoS](https://owasp.org/www-community/attacks/Regular_expression_Denial_of_Service_-_ReDoS)). Here the optional group must start with a literal `.`, which `\d` can't match, so each input has at most one way to match and the check runs in linear time. The rule only counts quantifiers and can't see that. The input is also a field of Google's response, not user input.

- **Code Pattern: Prefer using nullish coalescing operator instead of a logical or** (`@typescript-eslint/prefer-nullish-coalescing`)

  1. **Issue**

     - **Location in Git:** [`backend/src/services/planner.service.ts#L1071`](../backend/src/services/planner.service.ts#L1071)
     - **Justification:** The rule prefers `??` because "it is much safer than relying upon logical OR operator chaining `||`, which coalesces on any _falsy_ value" ([typescript-eslint: prefer-nullish-coalescing](https://typescript-eslint.io/rules/prefer-nullish-coalescing/)). Here coalescing on a falsy value is the point. The line picks a transfer stop's name, and `toTransitLine` in `planner.google.service.ts` stores `''` when Google leaves a stop's name out. With `??`, an empty name would be kept and the stop would show no name. With `||`, it falls back to the step's label and then to `'Transit stop'`. The rule has an `ignorePrimitives` option whose `string` setting skips string operands for this case ([typescript-eslint: prefer-nullish-coalescing, ignorePrimitives](https://typescript-eslint.io/rules/prefer-nullish-coalescing/#ignoreprimitives)), and Codacy runs it with the default, which is off.

- **Code Pattern: Unhandled errors detected in asynchronous function** (`security-node/detect-unhandled-async-errors`)

  1. **Issues**

     - **Location in Git:** [`backend/src/services/planner.google.service.ts#L157`](../backend/src/services/planner.google.service.ts#L157), [`backend/tests/mock/routes.plan-limits.test.ts#L39`](../backend/tests/mock/routes.plan-limits.test.ts#L39)
     - **Justification:** The flagged line is the deliberate `throw` of `RouteServiceUnavailableError` after both attempts fail, inside the `try`/`catch` loop that retries Google once. The error is handled: `planRoute` catches it and returns `503`, and anything else reaches the error handler, since Express 5 passes a rejected handler's error to `next` (see the first pattern above). The mocked `POST /api/routes/plan` tests check this, since a failing Google call returns `503` instead of crashing. The rule's documentation asks for an async function's errors to be handled with `try`/`catch`, `.catch`, or a separate error handler ([eslint-plugin-security-node: detect-unhandled-async-errors](https://github.com/gkouziik/eslint-plugin-security-node/blob/master/docs/rules/detect-unhandled-async-errors.md)), and this code does both. In `routes.plan-limits.test.ts` the flagged function is `planOk`, a test helper that sends plan requests and checks each one succeeds. A failed request or check rejects its promise, the test awaits it, and Jest fails the test, which is what the helper is for. The rule also crashes on a `try` without a `catch` in an `async function` declaration, which stopped Codacy's ESLint from finishing, so the four functions with that shape (`main` in `encrypt-existing.ts`, `postGoogle`, `withServer` and `latency`) were rewritten not to have it (#112).

- **Code Pattern: Potential timing attack** (`security/detect-possible-timing-attacks`, `security-node/detect-possible-timing-attacks`)

  1. **Issues**

     - **Location in Git:** [`backend/src/services/bike-station.service.ts#L186`](../backend/src/services/bike-station.service.ts#L186) and [`backend/tests/helpers/live-stream.ts#L56`](../backend/tests/helpers/live-stream.ts#L56) (each line reported once by each plugin)
     - **Justification:** The rule "detects insecure comparisons (`==`, `!=`, `!==` and `===`), which check input sequentially" ([eslint-plugin-security: detect-possible-timing-attacks](https://github.com/eslint-community/eslint-plugin-security/blob/main/docs/rules/detect-possible-timing-attacks.md)), and it flags any comparison where one side has a name like `apiKey`. A timing attack needs an attacker to guess a secret by timing how far a comparison gets against a value they send. This line compares our own Google Places key, read from the environment, with `undefined` to see whether it is configured. No request value is compared, nothing about the key leaks through timing, and the key is only ever sent to Google. In `live-stream.ts`, a test helper, `token !== null` decides whether a test's own session token goes in the request's `Authorization` header, so nothing secret is compared either.

- **Code Pattern: Found readFileSync with non literal argument** (`security/detect-non-literal-fs-filename`)

  1. **Issues**

     - **Location in Git:** [`backend/tests/unit/gtfs-rt-decoder.test.ts#L175`](../backend/tests/unit/gtfs-rt-decoder.test.ts#L175), [`backend/tests/unit/live-updates.test.ts#L12`](../backend/tests/unit/live-updates.test.ts#L12)
     - **Justification:** The rule flags a variable in the filename of an `fs` call because it "might allow an attacker to access anything on your system", that is, path traversal ([eslint-plugin-security: detect-non-literal-fs-filename](https://github.com/eslint-community/eslint-plugin-security/blob/main/docs/rules/detect-non-literal-fs-filename.md)). Both lines are test helpers that read recorded TransLink feeds from `tests/fixtures/translink/`. The only `name`s passed to them are string literals in the same test file, so no outside input reaches the path, and the tests don't ship with the backend.

- **Code Pattern: Expected 'undefined' and instead saw 'void'** (`no-void`)

  1. **Issues**

     - **Location in Git:** [`backend/src/services/bike-station.service.ts#L227`](../backend/src/services/bike-station.service.ts#L227), [`backend/src/services/live-feeds.ts#L50`](../backend/src/services/live-feeds.ts#L50)
     - **Justification:** Both lines start a promise on purpose without awaiting it. Our ESLint setup also runs `@typescript-eslint/no-floating-promises`, which accepts "`void`ing it" as one of the ways to handle a promise, and says that when that option is on, "if you are using `no-void`, you should turn on the `allowAsStatement` option" ([typescript-eslint: no-floating-promises](https://typescript-eslint.io/rules/no-floating-promises/#ignorevoid)). Codacy runs `no-void` without `allowAsStatement`, so the two rules contradict each other here, and `no-void`'s own docs say "If you intentionally use the `void` operator then you can disable this rule" ([ESLint: no-void](https://eslint.org/docs/latest/rules/no-void)). Neither promise can reject unhandled. In `bike-station.service.ts` the voided promise is the result of `.catch()`, whose handler only drops the failed request from the cache. In `live-feeds.ts` the callback is a poll, and `fetchOne` catches every error from TransLink and records the feed as failed.

- **Code Pattern: Async arrow function has no 'await' expression** (`@typescript-eslint/require-await`)

  1. **Issues**

     - **Location in Git:** [`backend/tests/helpers/live.ts#L118`](../backend/tests/helpers/live.ts#L118), [`backend/tests/unit/live-feeds.test.ts#L18`](../backend/tests/unit/live-feeds.test.ts#L18)
     - **Justification:** Both are fakes for asynchronous functions (`fetch`, and the poller's `fetchFeed`), and some tests make them throw to simulate a network or database error. `async` is what turns that `throw` into a rejected promise, which is how the real functions fail. ESLint's documentation for this rule says "Asynchronous functions are designed to work with promises such that throwing an error will cause a promise's rejection handler (such as `catch()`) to be called", and "If you are throwing an error inside of an asynchronous function for this purpose, then you may want to disable this rule" ([ESLint: require-await](https://eslint.org/docs/latest/rules/require-await#when-not-to-use-it)). Dropping `async` would make the fakes throw synchronously, which the real functions never do. The same issue in `live-feeds.ts`, which had nothing to throw, was fixed.

- **Code Pattern: Too many functions** (detekt `TooManyFunctions`)

  1. **Issue**

     - **Location in Git:** [`frontend/app/src/main/java/com/example/cpen321application/data/BackendApi.kt#L265`](../frontend/app/src/main/java/com/example/cpen321application/data/BackendApi.kt#L265)
     - **Justification:** detekt reports this because "Too many functions indicate a violation of the single responsibility principle" ([detekt: TooManyFunctions](https://detekt.dev/docs/rules/complexity/#toomanyfunctions)). `BackendApi` has exactly the threshold of 20, and every one of them is an `override` of one of the 8 small interfaces it implements (`AuthApi`, `ProfileApi`, `AccountApi`, `TripApi`, `LiveUpdateApi`, `ParkingSpotApi`, `PlannerApi` and `PlanningPreferencesApi`), each calling one backend endpoint. The responsibilities are already split: each view model depends only on the interfaces it uses, and its tests pass fakes of those interfaces. detekt has an `ignoreOverridden` option ("ignore overridden functions") for this case. Splitting the object into 8 would duplicate the shared `request` plumbing without making any screen depend on less.

The setup has two departures from the provided configuration, neither of which hides a Codacy issue in our TypeScript or Kotlin:

- **`ignorePatterns` in `.eslintrc.json`**

  - **Location in Git:** [`.eslintrc.json#L34`](../.eslintrc.json#L34)
  - **Justification:** The provided configuration turns on typed linting with `"parserOptions": { "project": "./backend/tsconfig.json" }`, which covers every `.ts` file in `backend/src` and `backend/tests`. The repository also has three plain JavaScript files that are not part of that TypeScript project: `backend/jest.config.js` and the two developer scripts `scripts/seed-trips.js` and `scripts/update-translink-gtfs.js`. Typed linting fails on a file the TSConfig doesn't include, and for a file you don't want to lint, typescript-eslint's fix is to "Use one of the options ESLint offers to ignore files, namely a `.eslintignore` file, or `ignorePatterns` config" ([typescript-eslint: Typed Linting troubleshooting](https://typescript-eslint.io/troubleshooting/typed-linting/#i-get-errors-telling-me-eslint-was-configured-to-run--however-that-tsconfig-does-not--none-of-those-tsconfigs-include-this-file)). The three added lines do only that: they skip `*.js`, `*.cjs` and `*.mjs` files, and every TypeScript file is still linted with every rule. Without them, Codacy's typed ESLint fails on `backend/jest.config.js`.

- **`@Suppress("DEPRECATION")` on two Android API calls**

  - **Location in Git:** [`frontend/app/src/androidTest/java/com/example/cpen321application/support/E2eSupport.kt#L136`](../frontend/app/src/androidTest/java/com/example/cpen321application/support/E2eSupport.kt#L136), [`frontend/app/src/main/java/com/example/cpen321application/data/PlaceSearch.kt#L121`](../frontend/app/src/main/java/com/example/cpen321application/data/PlaceSearch.kt#L121)
  - **Justification:** Kotlin's `@Suppress` "Suppresses the given compilation warnings in the annotated element" ([Kotlin: Suppress](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-suppress/)), and these silence the compiler's deprecation warning, not a Codacy issue. detekt's own `Deprecation` rule accepts `DEPRECATION` as an alias, but it "Requires Type Resolution" ([detekt: Deprecation](https://detekt.dev/docs/rules/potential-bugs/#deprecation)), rules that need type resolution "will not run" without it ([detekt: Type Resolution](https://detekt.dev/docs/gettingstarted/type-resolution/#is-my-rule-using-type-resolution)), and the provided `detekt.yml` sets it to `active: false`, so there is no Codacy finding for the annotation to hide. Both calls use the old API only where the new one doesn't exist. In `E2eSupport.kt` (the end-to-end tests' mock GPS), `Criteria` "was deprecated in API level 34" ([Android: Criteria](https://developer.android.com/reference/android/location/Criteria)), but `ProviderProperties`, which replaces it in `addTestProvider`, was "Added in API level 31" ([Android: ProviderProperties](https://developer.android.com/reference/android/location/provider/ProviderProperties)), and the tests support emulators from API 30 (`Testing.md`). In `PlaceSearch.kt`, `getFromLocation` without a listener "was deprecated in API level 33" and the listener form was added in API level 33 ([Android: Geocoder](https://developer.android.com/reference/android/location/Geocoder#getFromLocation(double,%20double,%20int))), so `firstAddress` calls the listener form from Android 13 on and the old one only on the older versions our `minSdk` of 26 supports.

---

## 3. Manual Code Review Results

### 3.1. Review You Performed

- **Peer group reviewed:** ExploreUBC ([`islamhampriv/ExploreUBC`](https://github.com/islamhampriv/ExploreUBC))
- **Commit SHA reviewed:** `c8fa76d72ecaa6c403e29545cf280c3547885ad0`
- **Date the artifacts were exchanged:** November 7, 2026
- **Review report submitted:** `CP3_ExploreUBC_Review.pdf`

| **Section**          | **Item**                                                                                                                                             | **Score** |
| -------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| Manual code review   | Code is maintainable (well-documented, uses self-explanatory variable names, does not have complicated and long methods, magic numbers, etc.), efficient, handles error cases well | 3/10      |
| Manual test review   | Tests are complete (all APIs exposed to the front-end are tested, three main features are tested), errors and edge cases are thoroughly tested, correct assertions are used | 7/10      |
| Manual test review   | Test code is maintainable and well-structured                                                                                                          | 8/10      |
| Manual test review   | Test implementation matches the requirements and design                                                                                                | 6/10      |
| Manual test review   | Non-functional requirements are tested well                                                                                                            | 5/10      |
| Manual test review   | Tests achieve high coverage and cases of < 100% coverage are well-justified                                                                            | 8/10      |
| Manual test review   | All back-end tests can be run automatically                                                                                                            | 9/10      |
| Automated code review| Codacy runs with the required setup                                                                                                                    | 6/10      |
| Automated code review| All remaining Codacy issues are well-justified                                                                                                          | 3/10      |
|                      | **Total**                                                                                                                                              | **55/90** |

**Major fault reported**

- **Description:** The backend has no authentication or authorization, although ExploreUBC's NFR1 requires it to verify the Google ID token (signature, issuer, audience and expiry) and issue a session credential. At the reviewed commit:
  - No middleware checks a token. Every route takes `userId` from the URL path, and the DAO's `ownerId` filter compares against that same value, so the ownership check protects nothing. `JWT_SECRET` and `GOOGLE_CLIENT_ID` are listed in `.env.example` and the README, but no code in `backend/src` reads them.
  - Sign-in never reaches the backend. `MainActivity.kt` reads only the display name from the Google credential, shows it in a toast, and opens `MainActivity2`. The ID token is never sent to the backend.
  - Every user shares one account. `MainActivity2.kt` line 100 hard-codes `userId = "6acd519c76376cefc61e97f1"`, and line 99, which read the ID from the intent, is commented out.
- **Steps to reproduce:**
  1. Start the local database and backend: `docker compose up -d mongo`, then in `backend/` run `npm install`, `npm run db:init` and `npm run dev`.
  2. With no headers or tokens, run `curl http://localhost:3000/api/v1/users/6acd519c76376cefc61e97f1`. The seeded user's profile is returned.
  3. Run `curl -X PATCH -H 'Content-Type: application/json' -d '{"displayName":"changed"}' http://localhost:3000/api/v1/users/6acd519c76376cefc61e97f1`. The profile is modified.
  4. Run `curl -X DELETE http://localhost:3000/api/v1/users/6acd519c76376cefc61e97f1/itineraries/6705f1000000000000000001`. The seeded itinerary is deleted.
  5. In the app, sign in with any Google account and open the Trips tab. The data shown belongs to the hard-coded user, not the signed-in account.
- **Screenshots:** Steps 1 to 4 were run at the reviewed commit with no credentials of any kind. The GET returned `200` with the full profile, including the user's email; the PATCH returned `200` with `displayName` now `"changed"`; and the DELETE returned `204`, after which a GET of the itinerary returned `404 ITINERARY_NOT_FOUND`.

  A new account ("Matthew Lam") signs in, and its Trips tab shows the hard-coded user's itinerary:

  <img src="images/peer-review-exploreubc-sign-in.png" alt="Sign-in toast for a new account, Matthew Lam" width="240"> <img src="images/peer-review-exploreubc-shared-itinerary.png" alt="The new account's Trips tab showing the hard-coded user's UBC Afternoon itinerary" width="240">

  Deleting another user's itinerary without credentials (`204`), then getting it (`404`):

  ![curl DELETE of an itinerary returning 204, then a GET returning 404 ITINERARY_NOT_FOUND](images/peer-review-exploreubc-delete-itinerary.png)

- **Severity:** Critical. Anyone who knows or guesses a user ID can read or change that user's profile, and read, create, edit or delete their itineraries, activities and transportation segments, without any credentials. Because the app uses one hard-coded identity, all real users also see and overwrite each other's data. Automated tools wouldn't flag it: each file is well-formed and passes linting, and the fault only shows when the implementation is compared with NFR1. Recommended fix: a sign-in endpoint that verifies the Google ID token with Google's library and creates or finds the user by `googleSubject`; a short-lived signed session token (using the existing `JWT_SECRET`); middleware on all `/api/v1` routes that rejects a request whose token subject doesn't match `:userId`; removing the hard-coded ID from the app; and the NFR1 tests (valid, invalid, expired and wrong-audience tokens, plus cross-user access).

### 3.2. Review You Received

- **Reviewing group:** ExploreUBC
- **Commit SHA that was reviewed:** `6d12cd1496c569073a144350f8fe535b93f53d54`
- **Review report received:** `CP3_TrailMix_Review.pdf`

| **Section**          | **Item**                                                                                                                                             | **Score** |
| -------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| Manual code review   | Code is maintainable, efficient, handles error cases well                                                                                               | 8/10      |
| Manual test review   | Tests are complete, errors and edge cases are thoroughly tested, correct assertions are used                                                            | 8/10      |
| Manual test review   | Test code is maintainable and well-structured                                                                                                          | 8/10      |
| Manual test review   | Test implementation matches the requirements and design                                                                                                | 7/10      |
| Manual test review   | Non-functional requirements are tested well                                                                                                            | 3/10      |
| Manual test review   | Tests achieve high coverage and cases of < 100% coverage are well-justified                                                                            | 9/10      |
| Manual test review   | All back-end tests can be run automatically                                                                                                            | 8/10      |
| Automated code review| Codacy runs with the required setup                                                                                                                    | 10/10     |
| Automated code review| All remaining Codacy issues are well-justified                                                                                                          | 9/10      |
|                      | **Total**                                                                                                                                              | **70/90** |

**Major fault reported against your project**

- **Description:** The backend has no request rate limiting or throttling, in Express or in Caddy. A signed-in user can send an unbounded number of authenticated requests, and each `POST /api/routes/plan` can fan out into several Google Route Matrix and route details calls, including retries. An attacker could use up the project's Google API quota, run up API charges, and stop route planning for everyone else. The same applies to Google sign-in and every user-data endpoint: `backend/src/app.ts`, `backend/package.json` and `deploy/Caddyfile` configure no rate limiter. The reviewers sent 100 concurrent authenticated `GET /api/users/me` requests through `createApp()`, and all 100 returned `200`, with no `429 Too Many Requests`.
- **Severity:** High. It only takes a normal Google account, can be repeated remotely with no request ceiling, can affect every user by exhausting the shared Google Routes quota or the backend, and can cost money through billable API calls. The reviewers recommend per-IP and per-session throttling, strict limits on `/api/auth/google` and `/api/routes/plan`, `429` responses with `Retry-After`, Google Cloud quota and budget alerts, and automated tests that a burst is rejected.

### 3.3. Actions Taken in Response to the Review

| **Finding** | **Action Taken** | **Commit / Location in Git** |
| ----------- | ---------------- | ---------------------------- |
| No rate limiting: one user or address can send unbounded requests | Fixed-window limits in Express on every `/api` route answer `429` with `Retry-After`: 300 requests a minute per client address, and 60 signed-in requests a minute per user | `e809bd2` (PR #96, issue #89), [`backend/src/middleware/rate-limit.middleware.ts`](../backend/src/middleware/rate-limit.middleware.ts), [`backend/src/app.ts`](../backend/src/app.ts), [`backend/src/middleware/require-session.middleware.ts`](../backend/src/middleware/require-session.middleware.ts) |
| Strict limits on `/api/auth/google` and `/api/routes/plan` | 10 sign-ins a minute and 30 plans an hour per address, and 10 plans a minute and 20 a day per user | `e809bd2` (PR #96), [`backend/src/app.ts`](../backend/src/app.ts), [`backend/src/routes/planner.route.ts`](../backend/src/routes/planner.route.ts) |
| Plans can use up the shared Google quota and run up charges | All users together are capped at 60 plans a day and 900 a month, counted in MongoDB before any Google call, with `503 PLAN_LIMIT_REACHED` past a cap; at most 20 Google Routes calls run at once, and a call is retried only after a timeout, a network error or a 5xx | `e809bd2` (PR #96), [`backend/src/services/plan-quota.service.ts`](../backend/src/services/plan-quota.service.ts), [`backend/src/services/planner.google.service.ts`](../backend/src/services/planner.google.service.ts) |
| Users get no clear answer when refused | The app shows why planning is unavailable: too many requests (`429`), the daily plan limit, or the server busy (`503`) | `1c570dc` (PR #97, issue #89), [`frontend/app/src/main/java/com/example/cpen321application/data/BackendApi.kt`](../frontend/app/src/main/java/com/example/cpen321application/data/BackendApi.kt) (`busyMessage`) |
| No automated tests that a burst is rejected | API tests of every limit, including the review's burst of 100 concurrent `GET /api/users/me` requests from one user (now exactly 60 succeed), tests of the plan limits and caps, and a load test of 200 plans from 50 users with no `500`s | `e809bd2` (PR #96), [`backend/tests/no-mock/rate-limits.test.ts#L42`](../backend/tests/no-mock/rate-limits.test.ts#L42), [`backend/tests/mock/routes.plan-limits.test.ts#L65`](../backend/tests/mock/routes.plan-limits.test.ts#L65), [`backend/tests/nfr/planner.load.test.ts#L36`](../backend/tests/nfr/planner.load.test.ts#L36) |

- **Findings not acted on.** None: we acted on the one fault reported.
