package uk.ac.ed.inf.pizzadronz.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for validating orders in the /validateOrder endpoint.
 * This class ensures that all orders retrieved from an external Azure service are validated correctly.
 */
@Tag("live")
@SpringBootTest
@AutoConfigureMockMvc
public class OrderValidationControllersTest {

    @Autowired
    private MockMvc mockMvc; // MockMvc for testing the /validateOrder endpoint

    @Autowired
    private ObjectMapper objectMapper; // ObjectMapper for handling JSON serialization and deserialization

    private final RestTemplate restTemplate = new RestTemplate(); // RestTemplate for interacting with the Azure service

    private final String OrdersEndpoint = "https://ilp-rest-2024.azurewebsites.net/orders"; // Endpoint to fetch all orders

    /**
     * Removes the computed fields "orderStatus" and "orderValidationCode" from the given order object.
     * These fields are excluded as they are expected to be computed during validation.
     *
     * @param order The order object to modify.
     * @return The modified order object without "OrderStatus" and "OrderValidationCode".
     */
    private ObjectNode removeField(ObjectNode order) {
        order.remove("orderStatus");
        order.remove("orderValidationCode");
        return order;
    }

    /**
     * Validates all orders fetched from the Azure /orders endpoint.
     * For each order:
     * 1. Removes "OrderStatus" and "OrderValidationCode" fields.
     * 2. Sends the modified order to the /validateOrder endpoint for validation.
     * 3. Compares the validation result with the original order.
     * 4. Ensures the validated order matches the original order (which includes computed fields).
     *
     * @throws Exception if any validation or HTTP request fails.
     */
    @Test
    void validateAllOrders() throws Exception {
        // Fetch all orders from the Azure /orders endpoint
        RequestEntity<Void> request = RequestEntity.method(HttpMethod.GET, URI.create(OrdersEndpoint))
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();

        ResponseEntity<String> response = restTemplate.exchange(request, String.class);

        // Assert that the request was successful
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();

        String responseBody = response.getBody();
        assertThat(responseBody).isNotNull(); // Ensure the response body is not null

        // Parse the response body into a JSON array
        JsonNode orders = objectMapper.readTree(responseBody);
        assertThat(orders.isArray()).isTrue(); // Ensure the response is an array

        int count = 0; // Counter for the number of validated orders

        // Iterate through each order in the JSON array
        for (JsonNode order : orders) {
            ObjectNode originalOrder = (ObjectNode) order.deepCopy(); // Keep a copy of the original order
            ObjectNode modifiedOrder = removeField((ObjectNode) originalOrder.deepCopy()); // Remove computed fields for request body

            count++; // Increment the counter

            // Send the modified order to the /validateOrder endpoint for validation
            String validatedResponse = mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(modifiedOrder.toString()))
                    .andExpect(status().isOk()) // Assert that the response status is OK (200)
                    .andReturn().getResponse().getContentAsString();

            // Parse the validated response into a JSON object
            JsonNode validatedOrder = objectMapper.readTree(validatedResponse);

            // Ensure the validated order matches the original order
            assertThat(validatedOrder).isEqualTo(originalOrder);
        }

        // Print the total number of validated orders
        System.out.println("The total number of orders that are validated: " + count);
    }
}
