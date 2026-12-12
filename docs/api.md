# HTTP API

Base URL: `http://localhost:8080`. POST requests use `Content-Type: application/json`. Coordinates use `{"lng": number, "lat": number}`. Distances are Euclidean coordinate degrees, not metres or geodesic distances.

## Endpoint summary

| Method | Path | Success response | University service needed? |
| --- | --- | --- | --- |
| GET | `/isAlive` | `200`, `true` | No |
| GET | `/uuid` | `200`, plain text `s2324495` | No |
| POST | `/distanceTo` | `200`, JSON number | No |
| POST | `/isCloseTo` | `200`, JSON boolean | No |
| POST | `/nextPosition` | `200`, coordinate object | No |
| POST | `/isInRegion` | `200`, JSON boolean | No |
| POST | `/validateOrder` | `200`, order with computed status and validation code, including invalid orders | Yes: restaurants |
| POST | `/calcDeliveryPath` | `200`, array of coordinate objects | Yes: restaurants, no-fly zones, central area |
| POST | `/calcDeliveryPathAsGeoJson` | `200`, GeoJSON object | Yes: restaurants, no-fly zones, central area |

`/uuid` retains the original coursework identifier for compatibility. It is a fixed string, not a generated UUID or request identifier. `/isAlive` does not check external dependencies.

## Distance and proximity

Both endpoints accept a pair:

```json
{
  "position1": { "lng": 0, "lat": 0 },
  "position2": { "lng": 3, "lat": 4 }
}
```

`/distanceTo` returns `5.0` for this [sample](../examples/distance.json). `/isCloseTo` returns `true` only when distance is **strictly less than `0.00015`**. For example, replacing the second position with `{"lng":0.0001,"lat":0}` returns `true`; `{"lng":0.00015,"lat":0}` returns `false`. These results were observed against the rebuilt JAR.

Missing or null `position1` or `position2` returns HTTP 400. The `LngLat` constructor checks longitude in `[-180,180]` and latitude in `[-90,90]`.

## Movement

POST `/nextPosition` with [next-position.json](../examples/next-position.json):

```json
{ "start": { "lng": 0, "lat": 0 }, "angle": 0 }
```

Observed response:

```json
{ "lng": 1.5E-4, "lat": 0.0 }
```

The step length is `0.00015`. Longitude changes by `step × cos(angle)` and latitude by `step × sin(angle)`, converting degrees to radians first. Zero points east; 90 points north. The HTTP model accepts any angle from 0 through 360, inclusive. This differs from route search, which chooses only multiples of 45 degrees. A null start or an angle outside the range returns HTTP 400.

## Point in region

POST `/isInRegion` with [region.json](../examples/region.json):

```json
{
  "position": { "lng": 0.5, "lat": 0.5 },
  "region": {
    "name": "example square",
    "vertices": [
      { "lng": 0, "lat": 0 },
      { "lng": 1, "lat": 0 },
      { "lng": 1, "lat": 1 },
      { "lng": 0, "lat": 1 },
      { "lng": 0, "lat": 0 }
    ]
  }
}
```

Observed response: HTTP 200, `true`. Edges and vertices count as inside. The controller requires at least four entries, an exactly repeated closing coordinate, a non-null position and vertices, and vertices that are not all identical. It does not reject every collinear or self-intersecting polygon. A missing/null region object currently causes HTTP 500; see [known limitations](engineering.md#known-limitations).

## Orders and delivery paths

[order.json](../examples/order.json) is a synthetic request using the menu names and prices from the offline integration tests. Its card number is deliberately all zeros: the implementation checks format, not real payment validity. Restaurant availability in a live service is not guaranteed.

```powershell
curl.exe -i -H "Content-Type: application/json" --data-binary "@examples/order.json" http://localhost:8080/validateOrder
curl.exe -i -H "Content-Type: application/json" --data-binary "@examples/order.json" http://localhost:8080/calcDeliveryPath
curl.exe -i -H "Content-Type: application/json" --data-binary "@examples/order.json" http://localhost:8080/calcDeliveryPathAsGeoJson
```

In Unix shells, use `curl` instead of `curl.exe`.

Validation returns the order fields with computed `orderStatus` and `orderValidationCode`; it excludes the internally associated restaurant. The response also contains the submitted card fields. Use synthetic data only. The following is an **illustrative projection** of the success fields, not the complete response:

```json
{ "orderStatus": "VALID", "orderValidationCode": "NO_ERROR" }
```

Validation short-circuits in this order:

1. A null order, card-information object, date or pizza array: `UNDEFINED`.
2. An empty pizza array: `EMPTY_ORDER`.
3. Card number format: exactly 16 ASCII digits, otherwise `CARD_NUMBER_INVALID`.
4. CVV format: exactly three ASCII digits, otherwise `CVV_INVALID`.
5. Expiry parsed as `MM/yy`, compared with the order month: `EXPIRY_DATE_INVALID` if expired or unparseable. It does not compare to today's date.
6. More than four pizzas: `MAX_PIZZA_COUNT_EXCEEDED`.
7. Pizza names must exist in the fetched menus: `PIZZA_NOT_DEFINED`. Matches spanning multiple restaurants: `PIZZA_FROM_MULTIPLE_RESTAURANTS`.
8. The associated restaurant must open on the order's weekday: `RESTAURANT_CLOSED`.
9. Item prices must match the menu: `PRICE_FOR_PIZZA_INVALID`.
10. Total must equal the pizza sum plus **100 pence** delivery: `TOTAL_INCORRECT`.

These outcomes return `orderStatus: "INVALID"` and HTTP **200** from `/validateOrder`. The route endpoints reject invalid orders with HTTP **400**. All three endpoints fetch restaurants before validation, so even invalid orders require the external service to be available.

A successful raw route is an array of `{"lng":...,"lat":...}` objects. It starts at the matched restaurant and ends within `< 0.00015` degrees of Appleton Tower (`-3.186874`, `55.944494`). The destination need not appear exactly. Hover moves, return flights and file exports are not added.

The GeoJSON response has this structure; the two coordinates below are **schematic**, not an observed or validated route:

```json
{
  "type": "FeatureCollection",
  "features": [{
    "type": "Feature",
    "geometry": {
      "type": "LineString",
      "coordinates": [[-3.187, 55.9445], [-3.186874, 55.944494]]
    },
    "properties": {}
  }]
}
```

GeoJSON uses `[longitude, latitude]` order. Full validation and route responses are exercised with mocked upstream data in the existing integration and system tests. The real university service could not be reached during publication verification.

## Errors

Malformed JSON, missing coordinate pairs, out-of-range coordinates or angles, and the polygon checks described above generally return HTTP 400. For example, POST `/distanceTo` with `{}` produced this response shape; the timestamp varies:

```json
{
  "timestamp": "2026-12-12T08:44:51.663+00:00",
  "status": 400,
  "error": "Bad Request",
  "path": "/distanceTo"
}
```

An outbound `RestClientException`, including the observed DNS failure, is mapped to HTTP 500 with plain text `External service error`. A failed route search throws a runtime exception and returns HTTP 500. There is no custom error object shared by every endpoint. Some malformed nested fields also produce HTTP 500; this is an implementation limitation, not a promised validation rule.
