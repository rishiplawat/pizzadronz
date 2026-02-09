package uk.ac.ed.inf.pizzadronz.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.constant.OrderValidationCode;
import uk.ac.ed.inf.pizzadronz.controllers.LngLatControllers;
import uk.ac.ed.inf.pizzadronz.data.*;
import uk.ac.ed.inf.pizzadronz.interfaces.OrderValidationHandler;
import uk.ac.ed.inf.pizzadronz.services.LngLatService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for LngLatControllers.
 * This class uses MockMvc to simulate HTTP requests to the controller endpoints
 * and tests the responses and interactions with mocked dependencies.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@WebMvcTest(LngLatControllers.class)
class LngLatControllersMVCTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LngLatService lngLatService;

    @MockBean
    private OrderValidationHandler orderValidationHandler;


    /**
     * Tests the /isAlive endpoint to verify the service is running.
     */
    @Test
    void isAlive_ShouldReturnTrue() throws Exception {
        mockMvc.perform(get("/isAlive"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    /**
     * Tests the /uuid endpoint to verify the returned UUID (Student ID).
     */
    @Test
    void uuid_ShouldReturnStudentId() throws Exception {
        mockMvc.perform(get("/uuid"))
                .andExpect(status().isOk())
                .andExpect(content().string("s2324495"));
    }

    /**
     * Tests the /distanceTo endpoint for calculating distance between two points.
     */
    @Test
    void calculateDistanceTo_ShouldReturnDistance() throws Exception {
        when(lngLatService.distanceTo(any(), any())).thenReturn(0.003616);

        mockMvc.perform(post("/distanceTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createDistanceToRequestJson()))
                .andExpect(status().isOk())
                .andExpect(content().string("0.003616"));

        verify(lngLatService, times(1)).distanceTo(any(), any());
    }

    /**
     * Tests the /distanceTo endpoint rejects malformed JSON.
     */
    @Test
    void calculateDistanceTo_MalformedJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/distanceTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /distanceTo endpoint rejects type-mismatched fields.
     */
    @Test
    void calculateDistanceTo_TypeMismatch_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/distanceTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position1\":{\"lng\":\"not-a-number\",\"lat\":55.946233},\"position2\":{\"lng\":-3.192473,\"lat\":55.942617}}"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /distanceTo endpoint with null values.
     * Expects a bad request response.
     */
    @Test
    void calculateDistanceTo_NullValues_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/distanceTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position1\": null, \"position2\": null }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isCloseTo endpoint to verify proximity check between two points.
     */
    @Test
    void calculateCloseTo_ShouldReturnTrue() throws Exception {
        when(lngLatService.isCloseTo(any(), any())).thenReturn(true);

        mockMvc.perform(post("/isCloseTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createIsCloseToRequestJson()))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        verify(lngLatService, times(1)).isCloseTo(any(), any());
    }

    /**
     * Tests the /isCloseTo endpoint with null values.
     * Expects a bad request response.
     */
    @Test
    void calculateCloseTo_NullValues_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/isCloseTo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position1\": null, \"position2\": null }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /nextPosition endpoint for calculating the next position based on an angle.
     */
    @Test
    void nextPosition_ShouldReturnNextPosition() throws Exception {
        LngLat mockResult = new LngLat(-3.192473, 55.946383);
        when(lngLatService.nextPosition(any(), eq(90.0))).thenReturn(mockResult);

        mockMvc.perform(post("/nextPosition")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createNextPositionRequestJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lng").value(-3.192473))
                .andExpect(jsonPath("$.lat").value(55.946383));

        verify(lngLatService, times(1)).nextPosition(any(), eq(90.0));
    }

    /**
     * Tests the /nextPosition endpoint with a null start position.
     * Expects a bad request response.
     */
    @Test
    void nextPosition_NullStart_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/nextPosition")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"start\": null, \"angle\": 90 }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /nextPosition endpoint rejects an invalid angle.
     */
    @Test
    void nextPosition_InvalidAngle_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/nextPosition")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"start\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"angle\": -10 }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isInRegion endpoint with valid inputs.
     */
    @Test
    void isInRegion_ShouldReturnTrue() throws Exception {
        when(lngLatService.isInCentralArea(any(), any())).thenReturn(true);

        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createIsInRegionRequestJson()))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        verify(lngLatService, times(1)).isInCentralArea(any(), any());
    }


    /**
     * Tests the /isInRegion endpoint to ensure a bad request is returned when the region vertices are null.
     */
    @Test
    void isInRegion_NullVertices_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"region\": { \"vertices\": null } }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isInRegion endpoint to ensure a bad request is returned when the position is null.
     */
    @Test
    void isInRegion_NullPosition_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position\": null, \"region\": { \"vertices\": [ {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.942617}, {\"lng\": -3.184319, \"lat\": 55.942617}, {\"lng\": -3.184319, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.946233} ] } }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isInRegion endpoint to ensure a bad request is returned when the region has insufficient vertices.
     */
    @Test
    void isInRegion_InsufficientVertices_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"region\": { \"vertices\": [ {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.942617}, {\"lng\": -3.184319, \"lat\": 55.942617} ] } }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isInRegion endpoint to ensure a bad request is returned when all vertices of the region are identical.
     */
    @Test
    void isInRegion_AllVerticesIdentical_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"position\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"region\": { \"vertices\": [ {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.946233} ] } }"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /isInRegion endpoint to ensure a bad request is returned when the polygon is not closed.
     */
    @Test
    void isInRegion_NonClosedPolygon_ShouldReturnBadRequest() throws Exception {
        String nonClosedPolygonRequestJson = "{ " +
                "\"position\": {\"lng\": -3.186000, \"lat\": 55.944000}, " +
                "\"region\": { \"vertices\": [ " +
                "{\"lng\": -3.192473, \"lat\": 55.946233}, " +
                "{\"lng\": -3.192473, \"lat\": 55.942617}, " +
                "{\"lng\": -3.184319, \"lat\": 55.942617}, " +
                "{\"lng\": -3.184319, \"lat\": 55.946233} " + // Missing the closing vertex
                "] } }";

        mockMvc.perform(post("/isInRegion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nonClosedPolygonRequestJson))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /calcDeliveryPath endpoint to ensure a valid path is returned for a valid order within a no-fly zone.
     */
    @Test
    void testCalculateDeliveryPath_ValidOrderWithNoFlyZone() throws Exception {
        List<LngLat> mockPath = List.of(
                new LngLat(-3.19401741027832, 55.9439069661694),
                new LngLat(-3.192473, 55.946233)
        );

        Order validOrder = createValidOrder();

        Restaurant[] restaurants = new Restaurant[]{validOrder.getAssociatedRestaurant()};
        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(), eq(restaurants))).thenReturn(validOrder);
        when(lngLatService.calculateDeliveryPath(any())).thenReturn(mockPath);

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lng").value(-3.19401741027832))
                .andExpect(jsonPath("$[0].lat").value(55.9439069661694))
                .andExpect(jsonPath("$[1].lng").value(-3.192473))
                .andExpect(jsonPath("$[1].lat").value(55.946233));

        verify(orderValidationHandler).fetchRestaurants();
        verify(orderValidationHandler).validateOrder(any(), eq(restaurants));
        verify(lngLatService).calculateDeliveryPath(any());
    }

    /**
     * Tests the /calcDeliveryPathAsGeoJson endpoint to ensure GeoJSON data is returned for a valid order.
     */
    @Test
    void testCalculateDeliveryPathAsGeoJson_ValidOrder() throws Exception {
        Map<String, Object> mockGeoJson = Map.of(
                "type", "FeatureCollection",
                "features", List.of(Map.of(
                        "type", "Feature",
                        "geometry", Map.of(
                                "type", "LineString",
                                "coordinates", List.of(
                                        List.of(-3.192473, 55.946233),
                                        List.of(-3.192473, 55.942617)
                                )
                        )
                ))
        );

        Order validOrder = createValidOrder();

        Restaurant[] restaurants = new Restaurant[]{validOrder.getAssociatedRestaurant()};
        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(), eq(restaurants))).thenReturn(validOrder);
        when(lngLatService.calculateDeliveryPathAsGeoJson(any())).thenReturn(mockGeoJson);

        mockMvc.perform(post("/calcDeliveryPathAsGeoJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("FeatureCollection"))
                .andExpect(jsonPath("$.features[0].geometry.type").value("LineString"))
                .andExpect(jsonPath("$.features[0].geometry.coordinates[0][0]").value(-3.192473))
                .andExpect(jsonPath("$.features[0].geometry.coordinates[0][1]").value(55.946233))
                .andExpect(jsonPath("$.features[0].geometry.coordinates[0][2]").doesNotExist());

        verify(orderValidationHandler).fetchRestaurants();
        verify(orderValidationHandler).validateOrder(any(), eq(restaurants));
        verify(lngLatService).calculateDeliveryPathAsGeoJson(any());
    }

    /**
     * Tests the /calcDeliveryPath endpoint to ensure a valid delivery path is returned for a valid order.
     */
    @Test
    void calculateDeliveryPath_WithValidOrder_ShouldReturnPath() throws Exception {
        List<LngLat> mockPath = createSamplePath();
        Order validOrder = createValidOrder();
        Restaurant[] restaurants = new Restaurant[]{validOrder.getAssociatedRestaurant()};
        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(), eq(restaurants))).thenReturn(validOrder);
        when(lngLatService.calculateDeliveryPath(any())).thenReturn(mockPath);

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lng").value(-3.192473))
                .andExpect(jsonPath("$[0].lat").value(55.946233))
                .andExpect(jsonPath("$[1].lng").value(-3.192473))
                .andExpect(jsonPath("$[1].lat").value(55.942617));

        verify(orderValidationHandler).fetchRestaurants();
        verify(orderValidationHandler).validateOrder(any(), eq(restaurants));
        verify(lngLatService).calculateDeliveryPath(any());
    }

    /**
     * Tests the /calcDeliveryPath endpoint to ensure a bad request is returned for an invalid order.
     */
    @Test
    void calculateDeliveryPath_WithInvalidOrder_ShouldReturnBadRequest() throws Exception {
        Restaurant[] restaurants = new Restaurant[0];
        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(), eq(restaurants))).thenReturn(createInvalidOrder());

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createInvalidOrder())))
                .andExpect(status().isBadRequest());

        verify(orderValidationHandler).fetchRestaurants();
        verify(orderValidationHandler).validateOrder(any(), eq(restaurants));
        verify(lngLatService, never()).calculateDeliveryPath(any());
    }

    /**
     * Tests the /calcDeliveryPathAsGeoJson endpoint to ensure a bad request is returned for an invalid order.
     */
    @Test
    void calculateDeliveryPathAsGeoJson_WithInvalidOrder_ShouldReturnBadRequest() throws Exception {
        Restaurant[] restaurants = new Restaurant[0];
        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(), eq(restaurants))).thenReturn(createInvalidOrder());

        mockMvc.perform(post("/calcDeliveryPathAsGeoJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createInvalidOrder())))
                .andExpect(status().isBadRequest());

        verify(orderValidationHandler).fetchRestaurants();
        verify(orderValidationHandler).validateOrder(any(), eq(restaurants));
        verify(lngLatService, never()).calculateDeliveryPathAsGeoJson(any());
    }

    /**
     * Creates a valid order object for testing purposes.
     *
     * @return a valid Order object
     */
    private Order createValidOrder() {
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
        validOrder.setOrderValidationCode(OrderValidationCode.NO_ERROR);
        validOrder.setAssociatedRestaurant(new Restaurant(
                "Test Restaurant",
                new LngLat(-3.192473, 55.946233),
                null,
                null
        ));
        return validOrder;
    }

    /**
     * Creates an invalid order object for testing purposes.
     *
     * @return an invalid Order object
     */
    private Order createInvalidOrder() {
        Order invalidOrder = new Order();
        invalidOrder.setOrderStatus(OrderStatus.INVALID);
        invalidOrder.setOrderValidationCode(OrderValidationCode.UNDEFINED);
        return invalidOrder;
    }

    /**
     * Creates a JSON request string for calculating the distance between two positions.
     *
     * @return a JSON string representing the request
     */
    private String createDistanceToRequestJson() {
        return "{ \"position1\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"position2\": {\"lng\": -3.192473, \"lat\": 55.942617} }";
    }

    /**
     * Creates a JSON request string for checking if two positions are close.
     *
     * @return a JSON string representing the request
     */
    private String createIsCloseToRequestJson() {
        return "{ \"position1\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"position2\": {\"lng\": -3.192473, \"lat\": 55.946117} }";
    }

    /**
     * Creates a JSON request string for calculating the next position based on a starting point and an angle.
     *
     * @return a JSON string representing the request
     */
    private String createNextPositionRequestJson() {
        return "{ \"start\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"angle\": 90 }";
    }

    /**
     * Creates a JSON request string for checking if a position is within a specified region.
     *
     * @return a JSON string representing the request
     */
    private String createIsInRegionRequestJson() {
        return "{ \"position\": {\"lng\": -3.192473, \"lat\": 55.946233}, \"region\": { \"vertices\": [ {\"lng\": -3.192473, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.942617}, {\"lng\": -3.184319, \"lat\": 55.942617}, {\"lng\": -3.184319, \"lat\": 55.946233}, {\"lng\": -3.192473, \"lat\": 55.946233} ] } }";
    }

    /**
     * Creates a sample path with mock LngLat coordinates for testing purposes.
     *
     * @return a list of LngLat objects representing a sample path
     */
    private List<LngLat> createSamplePath() {
        return List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617)
        );
    }

    /**
     * Creates a sample GeoJSON object for testing purposes.
     *
     * @return a map representing a mock GeoJSON object
     */
    private Map<String, Object> createSampleGeoJson() {
        return Map.of(
                "type", "FeatureCollection",
                "features", List.of(Map.of("geometry", "mockGeometry"))
        );
    }
}
