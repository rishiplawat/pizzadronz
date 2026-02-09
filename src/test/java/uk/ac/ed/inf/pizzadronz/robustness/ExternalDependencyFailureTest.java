package uk.ac.ed.inf.pizzadronz.robustness;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Robustness tests for controlled failure behaviour when external dependencies are unavailable.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ExternalDependencyFailureTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RestTemplate restTemplate;

    /**
     * Tests /validateOrder returns a server error when restaurants API call fails.
     */
    @Test
    void validateOrder_WhenRestaurantsApiFails_ShouldReturn5xx() throws Exception {
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenThrow(new RestClientException("restaurants down"));

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().is5xxServerError());
    }

    /**
     * Tests /calcDeliveryPath returns a server error when noFlyZones API call fails.
     */
    @Test
    void calcDeliveryPath_WhenNoFlyZonesApiFails_ShouldReturn5xx() throws Exception {
        Restaurant[] restaurants = new Restaurant[]{
                new Restaurant(
                        "Test Restaurant",
                        new LngLat(-3.19401741027832, 55.9439069661694),
                        new DayOfWeek[]{DayOfWeek.WEDNESDAY},
                        new Pizza[]{
                                new Pizza("R4: Proper Pizza", 1400),
                                new Pizza("R4: Pineapple & Ham & Cheese", 900)
                        }
                )
        };
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenReturn(restaurants);

        Region centralArea = new Region("central", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233)
        ));
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/centralArea"), eq(Region.class)))
                .thenReturn(centralArea);

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenThrow(new RestClientException("noFlyZones down"));

        Order order = new Order(
                "ORDER123",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );

        mockMvc.perform(post("/calcDeliveryPath")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().is5xxServerError());
    }

    /**
     * Tests /calcDeliveryPathAsGeoJson returns a server error when centralArea API call fails.
     */
    @Test
    void calcDeliveryPathAsGeoJson_WhenCentralAreaApiFails_ShouldReturn5xx() throws Exception {
        Restaurant[] restaurants = new Restaurant[]{
                new Restaurant(
                        "Test Restaurant",
                        new LngLat(-3.19401741027832, 55.9439069661694),
                        new DayOfWeek[]{DayOfWeek.WEDNESDAY},
                        new Pizza[]{
                                new Pizza("R4: Proper Pizza", 1400),
                                new Pizza("R4: Pineapple & Ham & Cheese", 900)
                        }
                )
        };
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenReturn(restaurants);

        Region zone = new Region("Z", List.of(
                new LngLat(-3.190, 55.9449),
                new LngLat(-3.190, 55.9447),
                new LngLat(-3.1898, 55.9447),
                new LngLat(-3.1898, 55.9449),
                new LngLat(-3.190, 55.9449)
        ));
        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenReturn(new Region[]{zone});

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/centralArea"), eq(Region.class)))
                .thenThrow(new RestClientException("centralArea down"));

        Order order = new Order(
                "ORDER123",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );

        mockMvc.perform(post("/calcDeliveryPathAsGeoJson")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().is5xxServerError());
    }
}
