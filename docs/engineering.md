# Engineering notes

## Source and build reconciliation

The original public repository had application source and tests in the standard Maven layout, but no root POM, wrapper, Dockerfile or README. The separate local folder had no Git history. It contained build tooling plus two application implementations:

- `uk.ac.ed.inf.pizzadronz` under the nonstandard `src/main/pizzadronz` directory. Its 25 Java source files matched the remote implementation after line-ending normalisation.
- `com.rishiplawat` under `src/main/java`. The original local POM packaged this implementation, while all current tests imported the other package. Its API behaviour also differs, including its fixed identifier and proximity boundary.

All 20 remote test classes were compared with the local tests. Differences were package declarations and import organisation, with no unique local test behaviour. The remote packages allow Spring's test configuration discovery to locate the application correctly.

The published project therefore retains the remote application and tests, adds the local Maven wrapper and Java 17 / Spring Boot 3.3.4 build, and targets that application consistently in the executable JAR and Dockerfile. WebFlux, Gson and development-tool dependencies used by the alternate local setup are unnecessary for the selected implementation. No application algorithm or public endpoint was rewritten during this reconciliation.

The six assessment PDFs and nine `.DS_Store` files were removed from the current tree. The original two Git commits remain ancestors, with their authors and dates intact. The alternate local code, interview guide and original documents were kept outside this tracked checkout. Maven wrapper upstream licence comments are preserved; no new project licence was applied.

The assessment papers describe some requirements and measurements that are not demonstrated by this REST implementation. For example, command-line URL/date arguments, three exported files, hover moves and coverage percentages are not presented as implemented features or current verification results.

## Components and decisions

The application entry point is `PizzaDronzApplication`. `AppConfig` supplies a blocking `RestTemplate`. Controllers depend on handler interfaces, with Spring selecting the service implementations. Outbound access is isolated sufficiently for tests to replace the HTTP client while exercising real validation, routing and serialisation.

`OrderValidationService` mutates the incoming order's status, validation code and internal restaurant association. `LngLatService` then fetches region data and passes the restaurant location and fixed Appleton Tower destination to `AStarAlgorithm`. GeoJSON generation serialises the resulting route without a separate storage layer.

`DeliveryPathDataFetcherService` calls `/noFlyZones` and `/centralArea`; order validation calls `/restaurants`. The base URL is hard-coded as `https://ilp-rest-2024.azurewebsites.net`. Only the live contract tests call `/orders`. The application does not download and schedule a day's orders automatically.

A* explores an implicit graph of eight fixed-length moves. `gScore` records the cheapest discovered distance to a coordinate, a closed set avoids revisiting exactly equal coordinates, and the priority queue orders by `g + h`, then heuristic, longitude and latitude. The heuristic is Euclidean distance to the exact destination. Goal acceptance uses the separate proximity threshold.

Each candidate move checks no-fly polygon membership and segment intersection, including touching edges. The central-area rule compares the current and next points: a move starting inside must finish inside. Ray casting treats polygon borders as inside. Currency is represented as integer pence to avoid fractional monetary rounding.

## Tests

| Category | Tests | Scope |
| --- | ---: | --- |
| Unit | 62 | Geometry, A*, domain models, validation and HTTP adapters |
| Controller | 24 | MVC request binding, delegation and status responses with mocked handlers |
| Offline integration | 11 | Spring MVC and real services, mocked outbound HTTP |
| System | 21 | Context startup and random-port HTTP requests with fixture data |
| Robustness | 3 | Simulated external exceptions |
| Performance | 2 | One small A* search and concurrent local requests |
| Live | 4 | Real university data and validation contract |

Default `test` and `verify` exclude the existing JUnit `live` tag: **123 tests**. The `live` Maven profile selects only that tag: **four tests**. Integration and system tests run through Surefire as part of the default suite; they do not require a separate Failsafe phase. The profile changes test selection only, not runtime endpoints.

The concurrency check submits 40 tasks on eight threads; each calls `/isAlive` and `/distanceTo` under a ten-second limit. The performance-package A* check covers a tiny obstacle-free route under one second. A separate system test requires a fixture-based GeoJSON response within 60 seconds. These checks do not establish throughput, latency percentiles or performance for arbitrary routes. No current coverage percentage is claimed.

## Known limitations

- The public data service is required for order and delivery endpoints. There is no runtime fixture mode or configurable base URL, connection/read timeout, retry or cache.
- `DRONE_MAX_MOVES = 2000` is defined but unused. Search has no expansion, duration or path-length budget; difficult or unreachable requests may consume substantial CPU and memory.
- Coordinates are exact floating-point record keys, so mathematically equivalent positions can become distinct search states. No fixed grid quantisation is applied.
- The heuristic targets the exact destination while termination accepts a neighbourhood. An optimal route to that neighbourhood is not proven.
- The central-area constraint examines endpoints, not every crossing along a segment. The search does not separately reject an invalid start before checking goal proximity.
- A start already close to the goal returns one coordinate; wrapping this as a GeoJSON `LineString` does not satisfy its usual two-position minimum.
- Input validation is incomplete: a null region object or null polygon element can cause HTTP 500. Explicit null card numbers/CVVs can also cause errors; omitted primitive coordinate fields may default to zero. Non-finite values are not explicitly rejected by the coordinate model.
- Polygon validation does not establish simplicity or nonzero area. Menu matching gathers every restaurant with a matching item name, so duplicate names across menus can reject a basket even if one restaurant could fulfil it.
- `/validateOrder` returns the submitted card data. `toString()` masks card details, but JSON is not redacted. There is no card-network or Luhn validation and no payment processing.
- There is no persistent order history, fleet scheduling, return trip, physical flight control, or production access control. The framework version is retained from the original project, with no claim of production readiness.

## Verification record — 12 December 2026

| Check | Result |
| --- | --- |
| Maven wrapper | Maven 3.9.9 launched; distribution SHA-256 matched the wrapper properties |
| Clean build | `mvnw.cmd clean verify` passed on Windows with Microsoft OpenJDK 21.0.12.1, compiling with Java `--release 17`; executable `target/pizzadronz.jar` produced |
| Default tests | 123 passed, zero failures/errors/skips; four live tests excluded by selection |
| Java 17 CI | Clean Ubuntu / Temurin Java 17 build passed all 123 offline tests and packaged the JAR; [verified run](https://github.com/rishiplawat/pizzadronz/actions/runs/48954858827) |
| Live profile | Four tests executed, four DNS-related errors (`UnknownHostException` for the university hostname); not passing or skipped |
| JAR startup | Started successfully on the default port 8080 |
| Source startup | `mvnw.cmd spring-boot:run` started successfully with an explicit port 8081; `/isAlive` returned `true` |
| HTTP examples | Health/identity, distance, proximity below/at threshold, movement and region samples returned the documented results |
| HTTP errors | Malformed JSON, missing coordinate pair, angle 361 and an open polygon returned 400; unavailable restaurants returned 500 with `External service error` |
| Known error case | A null region object returned 500, confirming the limitation above |
| Docker | CLI/engine unavailable, so image build and container startup were not run; the chosen upstream Java 17 image tag was confirmed available |
| Content review | Both original commits and the proposed files reviewed for credential patterns and oversized objects; no actual credential found. A wrapper variable matched the scanner and was checked manually. Largest historical blob was a 210,170-byte assessment PDF |

The first local build encountered Windows sandbox file-access restrictions in Java's ZIP handling; the same build passed with ordinary host access. The wrapper's initial PowerShell download also failed in the sandbox; the Maven distribution was downloaded separately from its configured Maven Central URL, checksum-verified, and placed in the wrapper cache. These are environment observations, not changes to the wrapper or passing evidence for a fresh Windows download.

GitHub Actions builds on pushes and pull requests. Its Java 17 result is recorded separately from the local Java 21 result above. The newly added workflow uses maintained action versions; the original application framework version is unchanged.
