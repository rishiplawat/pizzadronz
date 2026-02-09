package uk.ac.ed.inf.pizzadronz.services;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.constant.OrderValidationCode;
import uk.ac.ed.inf.pizzadronz.constant.SystemConstants;
import uk.ac.ed.inf.pizzadronz.data.CreditCardInformation;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;
import uk.ac.ed.inf.pizzadronz.interfaces.OrderValidationHandler;
import uk.ac.ed.inf.pizzadronz.data.Pizza;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;

/**
 * Service for validating orders. Implements the {@link OrderValidationHandler} interface.
 * Handles validation of credit card details, pizza items, restaurant information, and order consistency.
 */
@Service
public class OrderValidationService implements OrderValidationHandler {
    private final RestTemplate restTemplate;
    private static final String Restaurant_API = "https://ilp-rest-2024.azurewebsites.net/restaurants";

    public OrderValidationService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Validates an order based on credit card details, pizza information, and restaurant availability.
     */
    @Override
    public Order validateOrder(Order orderToValidate, Restaurant[] definedRestaurants) {
        if (orderToValidate == null) {
            return markInvalid(new Order(), OrderValidationCode.UNDEFINED);
        }
        if (!isDefined(orderToValidate)){
            return markInvalid(orderToValidate, OrderValidationCode.UNDEFINED);
        }
        if(isOrderEmpty(orderToValidate)){
            return markInvalid(orderToValidate, OrderValidationCode.EMPTY_ORDER);
        }
        if (!isValidCreditCard(orderToValidate.getCreditCardInformation())){
            return markInvalid(orderToValidate, OrderValidationCode.CARD_NUMBER_INVALID);
        }
        if(!isValidCVV(orderToValidate.getCreditCardInformation())){
            return markInvalid(orderToValidate, OrderValidationCode.CVV_INVALID);
        }
        if(!isValidExpiryDate(orderToValidate.getCreditCardInformation(), orderToValidate.getOrderDate())){
            return markInvalid(orderToValidate, OrderValidationCode.EXPIRY_DATE_INVALID);
        }
        if(!isPizzaCountValid(orderToValidate)){
            return markInvalid(orderToValidate, OrderValidationCode.MAX_PIZZA_COUNT_EXCEEDED);
        }
        Order result = validatePizzasAndSetAssociatedRestaurant(orderToValidate, definedRestaurants);
        if (result != null) {
            return result;
        }
        Restaurant associatedRestaurant = orderToValidate.getAssociatedRestaurant();
        if(!isRestaurantOpen(orderToValidate, associatedRestaurant)){
            return markInvalid(orderToValidate, OrderValidationCode.RESTAURANT_CLOSED);
        }
        if(!isPizzaPriceValid(orderToValidate, associatedRestaurant)){
            return markInvalid(orderToValidate, OrderValidationCode.PRICE_FOR_PIZZA_INVALID);
        }
        if (!isTotalCorrect(orderToValidate, associatedRestaurant)) {
            return markInvalid(orderToValidate, OrderValidationCode.TOTAL_INCORRECT);
        }
        orderToValidate.setOrderStatus(OrderStatus.VALID);
        orderToValidate.setOrderValidationCode(OrderValidationCode.NO_ERROR);
        return orderToValidate;
    }

    /**
     * Fetches the list of restaurants from an external API.
     *
     * @return An array of {@link Restaurant} objects.
     */
    public Restaurant[] fetchRestaurants() {
        return restTemplate.getForObject(Restaurant_API, Restaurant[].class);
    }

    /**
     * Validates the format of the credit card number (16 numeric digits).
     */
    private boolean isValidCreditCard(CreditCardInformation creditCardInformation) {
        String cardNumber = creditCardInformation.getCreditCardNumber();
        return cardNumber.matches("[0-9]{16}") && cardNumber.length() == 16;
    }

    /**
     * Validates the CVV format (3 numeric digits).
     */
    private boolean isValidCVV(CreditCardInformation creditCardInformation) {
        String CVV = creditCardInformation.getCvv();
        return CVV.matches("^[0-9]{3}$") && CVV.length() == 3;
    }

    /**
     * Checks if the credit card expiry date is valid and not expired.
     */
    private boolean isValidExpiryDate(CreditCardInformation creditCardInformation, LocalDate orderDate) {
        String expiryDate = creditCardInformation.getCreditCardExpiry();
        if (expiryDate == null) {
            return false;
        }
        try {
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MM/yy");
            LocalDate expiry = LocalDate.parse(expiryDate + "/01", java.time.format.DateTimeFormatter.ofPattern("MM/yy/dd"));
            return !expiry.isBefore(orderDate.withDayOfMonth(1));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Ensures the order total matches the calculated sum of pizzas and delivery fee.
     */
    private boolean isTotalCorrect(Order order, Restaurant restaurant) {
        Pizza[] pizzas = order.getPizzasInOrder();
        int total_sum = 0;
        for (Pizza pizza : pizzas) {
            for (Pizza menuItem : restaurant.menu()) {
                if (menuItem.name().equals(pizza.name())) {
                    total_sum += pizza.priceInPence();
                    break;
                }
            }
        }
        //add the delivery fee of 100 pence -> 1 pound
        total_sum += SystemConstants.ORDER_CHARGE_IN_PENCE;
        return total_sum == order.getPriceTotalInPence();
    }

    /**
     * Validates the pizzas in the order and associates the order with a single restaurant.
     *
     * @return null if valid, or an invalid order.
     */
    private Order validatePizzasAndSetAssociatedRestaurant(Order order, Restaurant[] restaurants) {
        HashSet<Restaurant> associatedRestaurants = new HashSet<>();
        for (Pizza pizza : order.getPizzasInOrder()) {
            boolean pizzaFound = false;
            for (Restaurant restaurant : restaurants) {
                if (Arrays.stream(restaurant.menu()).anyMatch(menuItem -> menuItem.name().equals(pizza.name()))) {
                    associatedRestaurants.add(restaurant);
                    pizzaFound = true;
                }
            }
            if (!pizzaFound) {
                return markInvalid(order, OrderValidationCode.PIZZA_NOT_DEFINED);
            }
        }
        if (associatedRestaurants.size() > 1) {
            return markInvalid(order, OrderValidationCode.PIZZA_FROM_MULTIPLE_RESTAURANTS);
        }
        if (associatedRestaurants.size() == 1) {
            Restaurant associatedRestaurant = associatedRestaurants.iterator().next();
            order.setAssociatedRestaurant(associatedRestaurant);
            return null;
        }
        return markInvalid(order, OrderValidationCode.PIZZA_NOT_DEFINED);
    }

    /**
     * Checks if the restaurant is open on the order date and supports the pizzas.
     *
     */
    private boolean isRestaurantOpen(Order order, Restaurant restaurant) {
        LocalDate orderDate = order.getOrderDate();
        DayOfWeek orderDay = orderDate.getDayOfWeek();

        if (isPizzaValidForRestaurant(order, restaurant) && Arrays.asList(restaurant.openingDays()).contains(orderDay)) {
            return true;
        }
        return false;
    }

    /**
     * Ensures all pizzas in the order are available in the restaurant's menu.
     */
    private boolean isPizzaValidForRestaurant(Order order, Restaurant restaurant) {
        Pizza[] pizzas = order.getPizzasInOrder();
        for (Pizza pizza : pizzas) {
            boolean found = Arrays.stream(restaurant.menu()).anyMatch(menuItem -> menuItem.name().equals(pizza.name()));
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * Validates if the pizza count does not exceed the maximum allowed.
     */
    private boolean isPizzaCountValid(Order order){
        Pizza[] pizzas = order.getPizzasInOrder();
        return pizzas != null && pizzas.length <= SystemConstants.MAX_PIZZAS_PER_ORDER;
    }

    /**
     * Checks if the order contains any pizzas.
     */
    private boolean isOrderEmpty(Order order) {
        Pizza[] pizzas = order.getPizzasInOrder();
        return pizzas == null || pizzas.length == 0;
    }

    /**
     * Checks if the price of the pizza in the order is equal to the restaurant menu
     */
    private boolean isPizzaPriceValid(Order order, Restaurant restaurant) {
        for (Pizza pizza : order.getPizzasInOrder()) {
            for (Pizza menuItem : restaurant.menu()) {
                if (menuItem.name().equals(pizza.name()) &&
                        menuItem.priceInPence() != pizza.priceInPence()) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Checks if the order is well-defined and not missing key details.
     */
    private boolean isDefined(Order order) {
        return order != null &&
                order.getCreditCardInformation() != null &&
                order.getOrderDate() != null &&
                order.getPizzasInOrder() != null;
    }

    /**
     * Marks the order as invalid with the given validation code.
     */
    private Order markInvalid(Order order, OrderValidationCode code) {
        if (order != null) {
            order.setOrderStatus(OrderStatus.INVALID);
            order.setOrderValidationCode(code);
        }
        return order;
    }
}
