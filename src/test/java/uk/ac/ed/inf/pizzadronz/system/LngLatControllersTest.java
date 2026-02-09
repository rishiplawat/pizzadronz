package uk.ac.ed.inf.pizzadronz.system;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.constant.SystemConstants;
import uk.ac.ed.inf.pizzadronz.data.*;
import uk.ac.ed.inf.pizzadronz.utils.RayCastingAlgorithm;


import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;


/**
 * System tests for LngLatControllers endpoints.
 *
 * These tests validate the behavior of the endpoints in a running Spring Boot
 * application with all layers (controller, service, and repository) interacting.
 *
 * The application is started with a random port for these tests to simulate real requests.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class LngLatControllersTest {


    @LocalServerPort
    private int port;


    @Autowired
    private TestRestTemplate restTemplate;

    @MockBean
    private RestTemplate externalRestTemplate;

    private static final Restaurant[] STUB_RESTAURANTS = new Restaurant[]{
            new Restaurant(
                    "Test Restaurant",
                    new LngLat(-3.19401741027832, 55.9439069661694),
                    new DayOfWeek[]{DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                    new Pizza[]{
                            new Pizza("R4: Proper Pizza", 1400),
                            new Pizza("R4: Pineapple & Ham & Cheese", 900)
                    }
            )
    };

    private static final Region STUB_CENTRAL_AREA = new Region("central", List.of(
            new LngLat(-3.192473, 55.946233),
            new LngLat(-3.192473, 55.942617),
            new LngLat(-3.184319, 55.942617),
            new LngLat(-3.184319, 55.946233),
            new LngLat(-3.192473, 55.946233)
    ));

    private static final Region STUB_NO_FLY_ZONE = new Region("NFZ", List.of(
            new LngLat(-3.190, 55.9449),
            new LngLat(-3.190, 55.9447),
            new LngLat(-3.1898, 55.9447),
            new LngLat(-3.1898, 55.9449),
            new LngLat(-3.190, 55.9449)
    ));

    private void stubExternalApis() {
        when(externalRestTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenReturn(STUB_RESTAURANTS);
        when(externalRestTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/centralArea"), eq(Region.class)))
                .thenReturn(STUB_CENTRAL_AREA);
        when(externalRestTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenReturn(new Region[]{STUB_NO_FLY_ZONE});
    }


    /**
     * Constructs the base URL for a given endpoint.
     *
     * @param endpoint The endpoint to call.
     * @return The full URL.
     */
    private String baseUrl(String endpoint) {
        return "http://localhost:" + port + endpoint;
    }


    /**
     * Tests the /isAlive endpoint to ensure the service is running.
     */
    @Test
    void testIsAlive() {
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl("/isAlive"), String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("true");
    }


    /**
     * Tests the /uuid endpoint to validate the developer's unique identifier.
     */
    @Test
    void testUuid() {
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl("/uuid"), String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("s2324495");
    }


    /**
     * Tests the /distanceTo endpoint for calculating the distance between two points.
     */
    @Test
    void testCalculateDistanceTo() {
        LngLatPair request = new LngLatPair(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617)
        );


        ResponseEntity<Double> response = restTemplate.postForEntity(baseUrl("/distanceTo"), request, Double.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().isEqualTo(0.003616000000000952);
    }


    /**
     * Tests the /distanceTo endpoint with null values in the request body.
     */
    @Test
    void testCalculateDistanceToNullValues() {
        LngLatPair request = new LngLatPair(null, null);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/distanceTo"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Bad Request");
    }


    /**
     * Tests the /isCloseTo endpoint for verifying proximity between two points.
     */
    @Test
    void testCalculateCloseTo() {
        LngLatPair request = new LngLatPair(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.946117)
        );


        ResponseEntity<Boolean> response = restTemplate.postForEntity(baseUrl("/isCloseTo"), request, Boolean.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isTrue();
    }


    /**
     * Tests the /isCloseTo endpoint with null values in the request body.
     */
    @Test
    void testCalculateCloseToNullValues() {
        LngLatPair request = new LngLatPair(
                null,
                null
        );


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isCloseTo"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /nextPosition endpoint for calculating the next position given a start and an angle.
     */
    @Test
    void testNextPosition() {
        Position request = new Position(
                new LngLat(-3.192473, 55.946233),
                90
        );


        ResponseEntity<LngLat> response = restTemplate.postForEntity(baseUrl("/nextPosition"), request, LngLat.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().lng()).isEqualTo(-3.192473);
        assertThat(response.getBody().lat()).isEqualTo(55.946383);
    }


    /**
     * Tests the /nextPosition endpoint with a null start position in the request.
     */
    @Test
    void testNextPosition_StartNull() {
        Position request = new Position(null, 0);


        ResponseEntity<LngLat> response = restTemplate.postForEntity(baseUrl("/nextPosition"), request, LngLat.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /isInRegion endpoint with a valid request.
     */
    @Test
    void testIsInRegion_ValidRequest() {
        Region region = new Region("TestRegion", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233) // Closing the polygon
        ));
        isInRegionRequest request = new isInRegionRequest(new LngLat(-3.186000, 55.944000), region);


        ResponseEntity<Boolean> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, Boolean.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isTrue();
    }


    /**
     * Tests the /isInRegion endpoint with null vertices in the region.
     */
    @Test
    void testIsInRegion_NullVertices() {
        Region region = new Region("TestRegion", null);
        isInRegionRequest request = new isInRegionRequest(new LngLat(-3.186000, 55.944000), region);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /isInRegion endpoint with a null position in the request.
     */
    @Test
    void testIsInRegion_NullPosition() {
        Region region = new Region("TestRegion", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233) // Closing the polygon
        ));
        isInRegionRequest request = new isInRegionRequest(null, region);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /isInRegion endpoint with insufficient vertices in the region.
     */
    @Test
    void testIsInRegion_InsufficientVertices() {
        Region region = new Region("TestRegion", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617)
        ));
        isInRegionRequest request = new isInRegionRequest(new LngLat(-3.186000, 55.944000), region);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /isInRegion endpoint with a non-closed polygon.
     */
    @Test
    void testIsInRegion_NonClosedPolygon() {
        Region region = new Region("TestRegion", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233) // Missing the closing vertex
        ));
        isInRegionRequest request = new isInRegionRequest(new LngLat(-3.186000, 55.944000), region);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /isInRegion endpoint with all identical vertices in the region.
     */
    @Test
    void testIsInRegion_AllVerticesIdentical() {
        Region region = new Region("TestRegion", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.946233)
        ));
        isInRegionRequest request = new isInRegionRequest(new LngLat(-3.186000, 55.944000), region);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/isInRegion"), request, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /calcDeliveryPath endpoint with an invalid order.
     */
    @Test
    void testCalcDeliveryPath_InvalidOrder() {
        stubExternalApis();
        Order invalidOrder = new Order();
        invalidOrder.setOrderStatus(OrderStatus.INVALID);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/calcDeliveryPath"), invalidOrder, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /calcDeliveryPathAsGeoJson endpoint with an invalid order.
     */
    @Test
    void testCalcDeliveryPathAsGeoJson_InvalidOrder() {
        stubExternalApis();
        Order invalidOrder = new Order();
        invalidOrder.setOrderStatus(OrderStatus.INVALID);


        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl("/calcDeliveryPathAsGeoJson"), invalidOrder, String.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }


    /**
     * Tests the /calcDeliveryPath endpoint with a valid order.
     */
    @Test
    void testCalcDeliveryPath_ValidOrder() {
        stubExternalApis();
        // Define a valid order with all necessary fields
        Order validOrder = new Order(
                "ORDER123",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
        validOrder.setOrderStatus(OrderStatus.VALID);
        validOrder.setAssociatedRestaurant(new Restaurant(
                "Test Restaurant",
                new LngLat(-3.19401741027832, 55.9439069661694),
                new DayOfWeek[]{DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                }
        ));


        // Send the request and validate the response
        ResponseEntity<List> response = restTemplate.exchange(
                baseUrl("/calcDeliveryPath"),
                HttpMethod.POST,
                new HttpEntity<>(validOrder),
                List.class
        );


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotEmpty();
    }


    /**
     * Tests the /calcDeliveryPathAsGeoJson endpoint with a valid order.
     */
    @Test
    void testCalcDeliveryPathAsGeoJson_ValidOrder() {
        stubExternalApis();
        // Define a valid order
        Order validOrder = new Order(
                "ORDER456",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
        validOrder.setOrderStatus(OrderStatus.VALID);
        validOrder.setAssociatedRestaurant(new Restaurant(
                "Test Restaurant",
                new LngLat(-3.19401741027832, 55.9439069661694),
                new DayOfWeek[]{DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                }
        ));


        // Send the request and validate the response
        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl("/calcDeliveryPathAsGeoJson"),
                HttpMethod.POST,
                new HttpEntity<>(validOrder),
                Map.class
        );


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody())
                .containsEntry("type", "FeatureCollection")
                .containsKey("features");
    }

    /**
     * Tests that /calcDeliveryPathAsGeoJson completes within the defined time threshold (60 seconds).
     */
    @Test
    void testCalcDeliveryPathAsGeoJson_CompletesUnder60Seconds() {
        stubExternalApis();

        Order validOrder = new Order(
                "ORDER_PERF_1",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
        validOrder.setOrderStatus(OrderStatus.VALID);
        validOrder.setAssociatedRestaurant(STUB_RESTAURANTS[0]);

        ResponseEntity<Map> response = assertTimeoutPreemptively(Duration.ofSeconds(60), () ->
                restTemplate.exchange(
                        baseUrl("/calcDeliveryPathAsGeoJson"),
                        HttpMethod.POST,
                        new HttpEntity<>(validOrder),
                        Map.class
                )
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
    }

    /**
     * Tests that the computed delivery path avoids entering or crossing a no-fly zone.
     */
    @Test
    void testCalcDeliveryPath_PathAvoidsNoFlyZone() {
        stubExternalApis();

        Order validOrder = new Order(
                "ORDER_NFZ_1",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
        validOrder.setOrderStatus(OrderStatus.VALID);
        validOrder.setAssociatedRestaurant(STUB_RESTAURANTS[0]);

        ResponseEntity<List> response = restTemplate.exchange(
                baseUrl("/calcDeliveryPath"),
                HttpMethod.POST,
                new HttpEntity<>(validOrder),
                List.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull().isNotEmpty();

        List<LngLat> path = toLngLatPath(response.getBody());
        assertThat(path).isNotEmpty();

        LngLat goal = new LngLat(SystemConstants.APPLETON_LNG, SystemConstants.APPLETON_LAT);
        LngLat last = path.get(path.size() - 1);
        assertThat(distance(last, goal))
                .as("last point should be close to Appleton Tower")
                .isLessThan(SystemConstants.DRONE_IS_CLOSE_DISTANCE);

        for (LngLat point : path) {
            assertThat(RayCastingAlgorithm.isPointInPolygon(point, STUB_NO_FLY_ZONE.vertices()))
                    .as("point should not be inside no-fly zone: %s", point)
                    .isFalse();
        }

        for (int i = 0; i < path.size() - 1; i++) {
            LngLat a = path.get(i);
            LngLat b = path.get(i + 1);
            assertThat(distance(a, b))
                    .as("each move should be one drone step")
                    .isCloseTo(SystemConstants.DRONE_MOVE_DISTANCE, within(1e-10));
            assertThat(segmentIntersectsPolygon(a, b, STUB_NO_FLY_ZONE.vertices()))
                    .as("segment should not intersect no-fly zone: %s -> %s", a, b)
                    .isFalse();
        }
    }

    private static List<LngLat> toLngLatPath(List<?> raw) {
        List<LngLat> path = new ArrayList<>();
        for (Object item : raw) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) item;
            double lng = ((Number) map.get("lng")).doubleValue();
            double lat = ((Number) map.get("lat")).doubleValue();
            path.add(new LngLat(lng, lat));
        }
        return path;
    }

    private static boolean segmentIntersectsPolygon(LngLat a, LngLat b, List<LngLat> vertices) {
        int n = vertices.size();
        for (int i = 0; i < n - 1; i++) {
            LngLat p = vertices.get(i);
            LngLat q = vertices.get(i + 1);
            if (segmentsIntersect(a, b, p, q)) {
                return true;
            }
        }
        return false;
    }

    private static boolean segmentsIntersect(LngLat p1, LngLat q1, LngLat p2, LngLat q2) {
        int o1 = orientation(p1, q1, p2);
        int o2 = orientation(p1, q1, q2);
        int o3 = orientation(p2, q2, p1);
        int o4 = orientation(p2, q2, q1);

        if (o1 != o2 && o3 != o4) return true;

        if (o1 == 0 && isOnSegment(p1, p2, q1)) return true;
        if (o2 == 0 && isOnSegment(p1, q2, q1)) return true;
        if (o3 == 0 && isOnSegment(p2, p1, q2)) return true;
        if (o4 == 0 && isOnSegment(p2, q1, q2)) return true;

        return false;
    }

    private static int orientation(LngLat p, LngLat q, LngLat r) {
        double val = (q.lat() - p.lat()) * (r.lng() - q.lng()) -
                (q.lng() - p.lng()) * (r.lat() - q.lat());
        if (Math.abs(val) < 1e-10) return 0;
        return (val > 0) ? 1 : -1;
    }

    private static boolean isOnSegment(LngLat p, LngLat q, LngLat r) {
        return q.lng() <= Math.max(p.lng(), r.lng()) && q.lng() >= Math.min(p.lng(), r.lng()) &&
                q.lat() <= Math.max(p.lat(), r.lat()) && q.lat() >= Math.min(p.lat(), r.lat());
    }

    private static double distance(LngLat a, LngLat b) {
        double lngDiff = b.lng() - a.lng();
        double latDiff = b.lat() - a.lat();
        return Math.sqrt(lngDiff * lngDiff + latDiff * latDiff);
    }
}
