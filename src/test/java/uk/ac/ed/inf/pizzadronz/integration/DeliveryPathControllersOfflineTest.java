package uk.ac.ed.inf.pizzadronz.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.data.CreditCardInformation;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Pizza;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Offline integration tests for delivery-path endpoints using stubbed external API responses.
 */
@SpringBootTest
@AutoConfigureMockMvc
class DeliveryPathControllersOfflineTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RestTemplate restTemplate;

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
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenReturn(STUB_RESTAURANTS);
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/centralArea"), eq(Region.class)))
                .thenReturn(STUB_CENTRAL_AREA);
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenReturn(new Region[]{STUB_NO_FLY_ZONE});
    }

    private static Order validOrder() {
        Order order = new Order(
                "ORDER_OFFLINE_1",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
        order.setOrderStatus(OrderStatus.VALID);
        order.setAssociatedRestaurant(STUB_RESTAURANTS[0]);
        return order;
    }

    private static Order invalidOrder_InvalidCardNumber() {
        Order order = validOrder();
        order.setCreditCardInformation(new CreditCardInformation("1234", "03/26", "081"));
        return order;
    }

    /**
     * Tests /calcDeliveryPath returns a non-empty list of points for a valid order.
     */
    @Test
    void calcDeliveryPath_ValidOrder_ShouldReturnNonEmptyPath() throws Exception {
        stubExternalApis();

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").isNumber())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$[0].lng").exists())
                .andExpect(jsonPath("$[0].lat").exists());
    }

    /**
     * Tests /calcDeliveryPath returns HTTP 400 for an order that fails validation.
     */
    @Test
    void calcDeliveryPath_InvalidOrder_ShouldReturn400() throws Exception {
        stubExternalApis();

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOrder_InvalidCardNumber())))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests /calcDeliveryPathAsGeoJson returns GeoJSON FeatureCollection for a valid order.
     */
    @Test
    void calcDeliveryPathAsGeoJson_ValidOrder_ShouldReturnFeatureCollection() throws Exception {
        stubExternalApis();

        mockMvc.perform(post("/calcDeliveryPathAsGeoJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("FeatureCollection"))
                .andExpect(jsonPath("$.features.length()").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.features[0].type").value("Feature"))
                .andExpect(jsonPath("$.features[0].geometry.type").value("LineString"))
                .andExpect(jsonPath("$.features[0].geometry.coordinates.length()").value(org.hamcrest.Matchers.greaterThan(1)));
    }

    /**
     * Tests /calcDeliveryPathAsGeoJson returns HTTP 400 for an order that fails validation.
     */
    @Test
    void calcDeliveryPathAsGeoJson_InvalidOrder_ShouldReturn400() throws Exception {
        stubExternalApis();

        mockMvc.perform(post("/calcDeliveryPathAsGeoJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidOrder_InvalidCardNumber())))
                .andExpect(status().isBadRequest());
    }
}
