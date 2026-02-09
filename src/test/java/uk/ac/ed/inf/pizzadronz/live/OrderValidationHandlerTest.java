package uk.ac.ed.inf.pizzadronz.live;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for the OrderValidationService.
 * This test verifies that the real API fetches restaurants correctly using a live endpoint.
 */
@Tag("live")
public class OrderValidationHandlerTest {

    /**
     * Tests the fetchRestaurants method of OrderValidationService using the real API.
     * Ensures that:
     * 1. The returned restaurant list is not null.
     * 2. At least one restaurant is fetched from the API.
     */
    @Test
    void testFetchRestaurants_RealAPI() {
        // Use a real RestTemplate for making live API calls
        RestTemplate realRestTemplate = new RestTemplate();

        // Create an instance of the service with the real RestTemplate
        uk.ac.ed.inf.pizzadronz.services.OrderValidationService realService =
                new uk.ac.ed.inf.pizzadronz.services.OrderValidationService(realRestTemplate);

        // Call the fetchRestaurants method to fetch restaurants
        Restaurant[] restaurants = realService.fetchRestaurants();

        // Assert that the result is not null
        assertNotNull(restaurants, "Restaurants should not be null");

        // Assert that at least one restaurant is returned
        assertTrue(restaurants.length > 0, "There should be at least one restaurant fetched");
    }
}
