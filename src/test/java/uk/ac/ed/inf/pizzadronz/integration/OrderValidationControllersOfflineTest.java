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
import uk.ac.ed.inf.pizzadronz.data.CreditCardInformation;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Pizza;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Offline integration tests for {@code /validateOrder} using stubbed restaurants data.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrderValidationControllersOfflineTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RestTemplate restTemplate;

    private void stubRestaurants() {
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
    }

    /**
     * Tests /validateOrder returns VALID and NO_ERROR for a valid order when restaurants are stubbed.
     */
    @Test
    void validateOrder_ValidOrder_ShouldReturnValid() throws Exception {
        stubRestaurants();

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

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("VALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("NO_ERROR"));
    }

    /**
     * Tests /validateOrder returns PIZZA_NOT_DEFINED for an order containing a pizza not on the stubbed menu.
     */
    @Test
    void validateOrder_PizzaNotDefined_ShouldReturnInvalidWithCode() throws Exception {
        stubRestaurants();

        Order order = new Order(
                "ORDER124",
                LocalDate.of(2025, 1, 15),
                1100,
                new Pizza[]{new Pizza("Not On Menu", 1000)},
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("PIZZA_NOT_DEFINED"));
    }

    /**
     * Tests /validateOrder returns CARD_NUMBER_INVALID for an invalid card number.
     */
    @Test
    void validateOrder_CardNumberInvalid_ShouldReturnInvalidWithCode() throws Exception {
        stubRestaurants();

        Order order = new Order(
                "ORDER125",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("1234", "03/26", "081")
        );

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("CARD_NUMBER_INVALID"));
    }

    /**
     * Tests /validateOrder returns CVV_INVALID for an invalid CVV.
     */
    @Test
    void validateOrder_CvvInvalid_ShouldReturnInvalidWithCode() throws Exception {
        stubRestaurants();

        Order order = new Order(
                "ORDER126",
                LocalDate.of(2025, 1, 15),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "12")
        );

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("CVV_INVALID"));
    }

    /**
     * Tests /validateOrder returns TOTAL_INCORRECT when totals do not match item sum + delivery charge.
     */
    @Test
    void validateOrder_TotalIncorrect_ShouldReturnInvalidWithCode() throws Exception {
        stubRestaurants();

        Order order = new Order(
                "ORDER127",
                LocalDate.of(2025, 1, 15),
                2401,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("TOTAL_INCORRECT"));
    }

    /**
     * Tests /validateOrder returns RESTAURANT_CLOSED when order date is on a closed day.
     */
    @Test
    void validateOrder_RestaurantClosed_ShouldReturnInvalidWithCode() throws Exception {
        stubRestaurants();

        Order order = new Order(
                "ORDER128",
                LocalDate.of(2025, 1, 16),
                2400,
                new Pizza[]{
                        new Pizza("R4: Proper Pizza", 1400),
                        new Pizza("R4: Pineapple & Ham & Cheese", 900)
                },
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("RESTAURANT_CLOSED"));
    }

    /**
     * Tests /validateOrder returns UNDEFINED when required fields are missing.
     */
    @Test
    void validateOrder_MissingRequiredFields_ShouldReturnUndefined() throws Exception {
        stubRestaurants();

        Order order = new Order();
        order.setOrderNo("ORDER_MISSING");
        order.setOrderDate(LocalDate.of(2025, 1, 15));
        order.setPriceTotalInPence(2400);
        order.setPizzasInOrder(new Pizza[]{
                new Pizza("R4: Proper Pizza", 1400),
                new Pizza("R4: Pineapple & Ham & Cheese", 900)
        });
        order.setCreditCardInformation(null);

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(order)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                .andExpect(jsonPath("$.orderValidationCode").value("UNDEFINED"));
    }
}
