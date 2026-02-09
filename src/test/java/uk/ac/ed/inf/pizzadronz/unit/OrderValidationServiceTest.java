package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.constant.OrderValidationCode;
import uk.ac.ed.inf.pizzadronz.constant.SystemConstants;
import uk.ac.ed.inf.pizzadronz.data.*;

import java.time.LocalDate;
import java.time.DayOfWeek;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the OrderValidationService class.
 */
public class OrderValidationServiceTest {
    private uk.ac.ed.inf.pizzadronz.services.OrderValidationService orderValidationService;

    @Mock
    private RestTemplate restTemplate;

    /**
     * Initializes the mock dependencies and test setup before each test execution.
     */
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        restTemplate = mock(RestTemplate.class);
        orderValidationService = new uk.ac.ed.inf.pizzadronz.services.OrderValidationService(restTemplate);
    }

    /**
     * Tests validation of a valid order.
     */
    @Test
    void testValidateOrder_ValidOrder() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.VALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.NO_ERROR, validatedOrder.getOrderValidationCode());
        assertNotNull(validatedOrder.getAssociatedRestaurant());
        assertEquals(restaurant, validatedOrder.getAssociatedRestaurant());
    }

    /**
     * Tests validation of an order with an invalid card number.
     */
    @Test
    void testValidateOrder_InvalidCardNumber() {
        Restaurant restaurant = createMockRestaurant();
        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("1234", "03/26", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.CARD_NUMBER_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with an invalid CVV.
     */
    @Test
    void testValidateOrder_InvalidCVV() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "03/26", "12"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.CVV_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with an expired card.
     */
    @Test
    void testValidateOrder_ExpiredCard() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "01/20", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EXPIRY_DATE_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order that exceeds the maximum allowed pizza count.
     */
    @Test
    void testValidateOrder_MaxPizzaCountExceeded() {
        Restaurant restaurant = createMockRestaurant();

        Pizza[] pizzas = new Pizza[6]; // Exceed max limit
        for (int i = 0; i < pizzas.length; i++) {
            pizzas[i] = new Pizza("Margarita", 1000);
        }
        Order order = createMockOrder(6100, pizzas);

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.MAX_PIZZA_COUNT_EXCEEDED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order placed when the restaurant is closed.
     */
    @Test
    void testValidateOrder_RestaurantClosed() {
        Restaurant restaurant = createMockRestaurant();
        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setOrderDate(LocalDate.of(2025, 1, 15)); // Wednesday

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.RESTAURANT_CLOSED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with pizzas from multiple restaurants.
     */
    @Test
    void testValidateOrder_MultipleRestaurantPizzas() {
        Restaurant restaurant1 = createMockRestaurant();
        Restaurant restaurant2 = new Restaurant(
                "Sora Lella Vegan Restaurant",
                new LngLat(-3.20254147052765, 55.9432847375794),
                new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY},
                new Pizza[]{new Pizza("Meat Lover", 1400)}
        );

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 100),
                new Pizza("Meat Lover", 1400)
        });

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant1, restaurant2});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.PIZZA_FROM_MULTIPLE_RESTAURANTS, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with an incorrect total price.
     */
    @Test
    void testValidateOrder_IncorrectTotalPrice() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2400, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.TOTAL_INCORRECT, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with a pizza not defined in the restaurant's menu.
     */
    @Test
    void testValidateOrder_PizzaNotDefined() {
        Restaurant restaurant = createMockRestaurant();
        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Meat Lover", 1400)
        });

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.PIZZA_NOT_DEFINED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an order with an invalid price for a pizza.
     */
    @Test
    void testValidateOrder_PriceForPizzaInvalid() {
        Restaurant restaurant = createMockRestaurant();
        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1200),
                new Pizza("Calzone", 1400)
        });

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.PRICE_FOR_PIZZA_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests validation of an empty order.
     */
    @Test
    void testValidateOrder_EmptyOrder() {
        Restaurant restaurant = createMockRestaurant();
        Order order = createMockOrder(2500, new Pizza[]{});

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EMPTY_ORDER, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests that a nonsense/injection-like card number is handled as invalid input.
     */
    @Test
    void testValidateOrder_NonsenseCardNumber_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("DROP TABLE ORDERS;", "03/26", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.CARD_NUMBER_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests that a non-numeric CVV is handled as invalid input.
     */
    @Test
    void testValidateOrder_NonsenseCvv_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "03/26", "1a3"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.CVV_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests that a malformed expiry date string is rejected.
     */
    @Test
    void testValidateOrder_MalformedExpiryDate_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "not-a-date", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EXPIRY_DATE_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests null order input triggers the UNDEFINED validation branch.
     */
    @Test
    void testValidateOrder_NullOrder_ShouldBeUndefined() {
        Order validatedOrder = orderValidationService.validateOrder(null, new Restaurant[]{createMockRestaurant()});
        assertNotNull(validatedOrder);
        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.UNDEFINED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests null credit card information triggers the UNDEFINED validation branch.
     */
    @Test
    void testValidateOrder_NullCreditCardInformation_ShouldBeUndefined() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(null);

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.UNDEFINED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests null order date triggers the UNDEFINED validation branch.
     */
    @Test
    void testValidateOrder_NullOrderDate_ShouldBeUndefined() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setOrderDate(null);

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.UNDEFINED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests null pizzas array triggers the UNDEFINED validation branch.
     */
    @Test
    void testValidateOrder_NullPizzasArray_ShouldBeUndefined() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setPizzasInOrder(null);

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.UNDEFINED, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests null expiry date is rejected as EXPIRY_DATE_INVALID.
     */
    @Test
    void testValidateOrder_NullExpiryDate_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", null, "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EXPIRY_DATE_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests expiry date in the wrong format is rejected.
     */
    @Test
    void testValidateOrder_ExpiryWrongFormat_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "2026-03", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EXPIRY_DATE_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests expiry date with an invalid month is rejected.
     */
    @Test
    void testValidateOrder_ExpiryInvalidMonth_ShouldBeInvalid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setCreditCardInformation(new CreditCardInformation("4190065019976286", "13/99", "081"));

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.INVALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.EXPIRY_DATE_INVALID, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests an order with pizza count exactly at the maximum limit is accepted.
     */
    @Test
    void testValidateOrder_PizzaCountExactlyMax_ShouldBeValid() {
        Restaurant restaurant = createMockRestaurant();

        Pizza[] pizzas = new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400),
                new Pizza("Calzone", 1400)
        };
        int total = 1000 + 1000 + 1400 + 1400 + SystemConstants.ORDER_CHARGE_IN_PENCE;
        assertEquals(SystemConstants.MAX_PIZZAS_PER_ORDER, pizzas.length);

        Order order = createMockOrder(total, pizzas);

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.VALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.NO_ERROR, validatedOrder.getOrderValidationCode());
    }

    /**
     * Tests an order on an open day is accepted (restaurant open).
     */
    @Test
    void testValidateOrder_RestaurantOpenDay_ShouldBeValid() {
        Restaurant restaurant = createMockRestaurant();

        Order order = createMockOrder(2500, new Pizza[]{
                new Pizza("Margarita", 1000),
                new Pizza("Calzone", 1400)
        });
        order.setOrderDate(LocalDate.of(2025, 1, 17)); // Friday

        Order validatedOrder = orderValidationService.validateOrder(order, new Restaurant[]{restaurant});

        assertEquals(OrderStatus.VALID, validatedOrder.getOrderStatus());
        assertEquals(OrderValidationCode.NO_ERROR, validatedOrder.getOrderValidationCode());
    }

    /**
     * Creates a mock restaurant for testing purposes.
     *
     * @return a Restaurant object
     */
    private Restaurant createMockRestaurant() {
        return new Restaurant(
                "Civerinos Slice",
                new LngLat(-3.19128692150116, 55.9455351525177),
                new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                new Pizza[]{
                        new Pizza("Margarita", 1000),
                        new Pizza("Calzone", 1400)
                }
        );
    }

    /**
     * Creates a mock order for testing purposes.
     *
     * @param totalPrice the total price of the order
     * @param pizzas     the pizzas in the order
     * @return an Order object
     */
    private Order createMockOrder(int totalPrice, Pizza[] pizzas) {
        return new Order(
                "12345",
                LocalDate.of(2025, 1, 18),
                totalPrice,
                pizzas,
                new CreditCardInformation("4190065019976286", "03/26", "081")
        );
    }
}
