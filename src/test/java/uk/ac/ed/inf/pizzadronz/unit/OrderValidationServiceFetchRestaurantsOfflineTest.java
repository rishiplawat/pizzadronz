package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Pizza;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;
import uk.ac.ed.inf.pizzadronz.services.OrderValidationService;

import java.time.DayOfWeek;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Offline unit tests for {@link OrderValidationService#fetchRestaurants()} using a mocked {@link RestTemplate}.
 */
class OrderValidationServiceFetchRestaurantsOfflineTest {

    /**
     * Tests fetching restaurants returns the mocked response array.
     */
    @Test
    void fetchRestaurants_ShouldReturnRestaurantsFromExternalResponse() {
        RestTemplate restTemplate = Mockito.mock(RestTemplate.class);
        OrderValidationService service = new OrderValidationService(restTemplate);

        Restaurant[] restaurants = new Restaurant[]{
                new Restaurant(
                        "Test Restaurant",
                        new LngLat(0.0, 0.0),
                        new DayOfWeek[]{DayOfWeek.MONDAY},
                        new Pizza[]{new Pizza("Pizza", 1000)}
                )
        };

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/restaurants"), eq(Restaurant[].class)))
                .thenReturn(restaurants);

        Restaurant[] fetched = service.fetchRestaurants();
        assertNotNull(fetched);
        assertEquals(1, fetched.length);
        assertEquals("Test Restaurant", fetched[0].name());
    }
}
