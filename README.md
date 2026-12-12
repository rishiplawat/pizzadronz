# PizzaDronz — Drone Delivery Simulator and Java REST API

PizzaDronz is an individual university project for simulating pizza deliveries by drone in Edinburgh. The Spring Boot service validates orders against restaurant menus and opening days, calculates routes to Appleton Tower, and returns coordinates or GeoJSON for visualisation. It also exposes the geometry operations used by the simulation.

The project brings together application development and software testing coursework. It models a single delivery as a sequence of moves; it has no physical drone connection, fleet scheduler, database, or payment integration.

## Implemented features

- Distance, proximity, movement and point-in-polygon REST endpoints.
- Order validation: card format and expiry, pizza count, menu membership, one-restaurant matching, opening day, item prices and total including delivery.
- A* route search with no-fly polygon and segment checks, plus a central-area transition constraint.
- JSON paths and GeoJSON `FeatureCollection` output containing a `LineString`.
- Unit, MVC, offline integration, HTTP system, dependency-failure, performance and opt-in live-service tests.

**Stack:** Java 17, Spring Boot 3.3.4 / Spring MVC, Jackson, Maven 3.9.9, JUnit 5, Mockito, AssertJ and Docker. The original Spring Boot version is retained.

## Build, test and run

Install a JDK 17 and set `JAVA_HOME` to its directory. The Maven wrapper downloads Maven 3.9.9 and verifies its distribution checksum; a separate Maven installation is unnecessary. The first build needs internet access to Maven Central.

From a checkout of [rishiplawat/pizzadronz](https://github.com/rishiplawat/pizzadronz):

```sh
./mvnw clean verify
java -jar target/pizzadronz.jar
```

PowerShell:

```powershell
.\mvnw.cmd clean verify
java -jar target/pizzadronz.jar
```

The service starts at `http://localhost:8080`. To run directly from source, use `./mvnw spring-boot:run` or `.\mvnw.cmd spring-boot:run`. To run just the tests, use `./mvnw test` or `.\mvnw.cmd test`.

There are no required environment variables beyond the JDK setup. Standard Spring Boot settings apply: for example, `java -jar target/pizzadronz.jar --server.port=8081` changes the port, or set `SERVER_PORT`. No API keys are required.

**External service limitation:** order and delivery endpoints use the hard-coded university service at `https://ilp-rest-2024.azurewebsites.net`. Its hostname did not resolve during verification on 12 December 2026. Geometry endpoints and default tests work without it. Offline integration and system tests provide restaurant and region fixtures without changing the application architecture.

## Try the API

With the server running, these requests work without the university service. Use `curl.exe` in PowerShell to avoid its `curl` alias; `curl` works in Unix shells.

```powershell
curl.exe http://localhost:8080/isAlive
curl.exe -H "Content-Type: application/json" --data-binary "@examples/distance.json" http://localhost:8080/distanceTo
curl.exe -H "Content-Type: application/json" --data-binary "@examples/next-position.json" http://localhost:8080/nextPosition
curl.exe -H "Content-Type: application/json" --data-binary "@examples/region.json" http://localhost:8080/isInRegion
```

The supplied synthetic coordinates give `true`, `5.0`, `{"lng":1.5E-4,"lat":0.0}` and `true`, respectively. Distance is Euclidean in coordinate degrees, not metres. See the [API reference](docs/api.md) for bodies, error responses, order examples and route output.

## How it works

```mermaid
flowchart LR
    HTTP[JSON HTTP requests] --> Controllers[REST controllers]
    Controllers --> Validation[OrderValidationService]
    Controllers --> Geometry[LngLatService]
    Validation --> REST[RestTemplate]
    Geometry --> Fetcher[DeliveryPathDataFetcherService]
    Fetcher --> REST
    REST --> University[University REST service]
    Geometry --> Algorithms[AStarAlgorithm and RayCastingAlgorithm]
```

The [controllers](src/main/java/uk/ac/ed/inf/pizzadronz/controllers) bind requests and delegate through [interfaces](src/main/java/uk/ac/ed/inf/pizzadronz/interfaces). Validation attaches a restaurant internally to the order; the route service uses that location as its origin. Jackson excludes this association from the public JSON.

The [geometry service](src/main/java/uk/ac/ed/inf/pizzadronz/services/LngLatService.java) uses straight-line coordinate differences, a strict proximity threshold of `< 0.00015`, and moves of `0.00015` degrees. The movement endpoint accepts angles from 0 through 360 degrees; route search generates eight headings at 45-degree intervals. Ray casting includes polygon boundaries, with an edge cross-product tolerance of `1e-10`.

[A*](src/main/java/uk/ac/ed/inf/pizzadronz/utils/AStarAlgorithm.java) uses a priority queue, accumulated distance, a straight-line heuristic and deterministic tie-breakers. It rejects points inside no-fly zones and moves whose segments intersect their edges. A move from inside the central area to outside is rejected. Search stops within the proximity threshold of Appleton Tower, rather than necessarily at its exact coordinates. Read [engineering notes](docs/engineering.md) for constraints and trade-offs.

## Tests

The default Maven build runs the offline suite, including small performance checks. Outbound HTTP is mocked in integration and system tests; system tests start a real embedded server on a random port. Maven dependencies must already be cached for a fully disconnected build (`./mvnw -o test`).

The three live test classes retain their existing `live` tags and are opt-in:

```sh
./mvnw -Plive test
./mvnw "-Dtest=AStarAlgorithmPerformanceTest,ConcurrentRequestsTest" test
```

In PowerShell, replace `./mvnw` with `.\mvnw.cmd` and keep the quoted `-Dtest` argument. `-Plive` runs only the four tests against the real university service. The performance tests check a small route and 40 concurrent tasks on eight threads; they are regression checks, not capacity benchmarks. [GitHub Actions](.github/workflows/build.yml) builds and tests on Java 17.

## Docker

Build the JAR first, then build and run the image:

```sh
./mvnw clean verify
docker build -t pizzadronz .
docker run --rm -p 8080:8080 pizzadronz
```

In PowerShell, use `.\mvnw.cmd clean verify` for the first command. The image uses a Java 17 runtime and copies `target/pizzadronz.jar`. No exported image archive is needed. The same external-service limitations apply inside Docker.

## Limits and verification

The route search has no enforced move or expansion budget, despite a 2,000-move constant. Floating-point coordinates are used directly as search keys, and shortest-route optimality is not established for the proximity-based goal. Validation does not cover every malformed or null-field case. External calls have no configured timeouts, retries or cache. `/validateOrder` echoes order fields, including simulated card data: use synthetic inputs only.

The [verification record and reconciliation notes](docs/engineering.md) distinguish passing checks from unavailable dependencies and Docker checks. Assessment PDFs, macOS metadata, compiled outputs and the old Docker image export are excluded from the current project. Original Git history is preserved.
