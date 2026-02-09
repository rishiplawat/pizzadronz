package uk.ac.ed.inf.pizzadronz.controllers;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;
import uk.ac.ed.inf.pizzadronz.interfaces.OrderValidationHandler;

/**
 * Controller for validating orders.
 */
@RestController
public class OrderValidationControllers {

    private final OrderValidationHandler orderValidationHandler;

    public OrderValidationControllers(OrderValidationHandler orderValidationHandler) {
        this.orderValidationHandler = orderValidationHandler;
    }

    /**
     * Validates the given order and returns the result.
     */
    @PostMapping("/validateOrder")
    public Order validateOrder(@RequestBody Order order) {
        Restaurant[] restaurants = orderValidationHandler.fetchRestaurants();
        return orderValidationHandler.validateOrder(order, restaurants);
    }
}
