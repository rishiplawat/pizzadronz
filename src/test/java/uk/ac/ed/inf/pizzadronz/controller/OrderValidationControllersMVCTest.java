package uk.ac.ed.inf.pizzadronz.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import uk.ac.ed.inf.pizzadronz.controllers.OrderValidationControllers;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;
import uk.ac.ed.inf.pizzadronz.interfaces.OrderValidationHandler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller-slice tests for {@link OrderValidationControllers}.
 */
@WebMvcTest(OrderValidationControllers.class)
class OrderValidationControllersMVCTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderValidationHandler orderValidationHandler;

    /**
     * Tests the /validateOrder endpoint rejects malformed JSON.
     */
    @Test
    void validateOrder_MalformedJson_ShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());
    }

    /**
     * Tests the /validateOrder endpoint accepts well-formed JSON and calls the handler wiring.
     */
    @Test
    void validateOrder_WellFormedJson_ShouldReturnOk() throws Exception {
        Restaurant[] restaurants = new Restaurant[0];
        Order validated = new Order();

        when(orderValidationHandler.fetchRestaurants()).thenReturn(restaurants);
        when(orderValidationHandler.validateOrder(any(Order.class), eq(restaurants))).thenReturn(validated);

        mockMvc.perform(post("/validateOrder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        verify(orderValidationHandler, times(1)).fetchRestaurants();
        verify(orderValidationHandler, times(1)).validateOrder(any(Order.class), eq(restaurants));
    }
}
