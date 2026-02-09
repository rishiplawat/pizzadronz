package uk.ac.ed.inf.pizzadronz.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import uk.ac.ed.inf.pizzadronz.constant.OrderStatus;
import uk.ac.ed.inf.pizzadronz.data.*;
import uk.ac.ed.inf.pizzadronz.interfaces.LngLatHandler;
import uk.ac.ed.inf.pizzadronz.interfaces.OrderValidationHandler;
import uk.ac.ed.inf.pizzadronz.services.LngLatService;
import org.springframework.http.HttpStatus;
import uk.ac.ed.inf.pizzadronz.services.OrderValidationService;

import java.util.List;
import java.util.Map;

/**
 * REST controller for geospatial and order validation operations.
 */
@RestController
public class LngLatControllers {

    private final LngLatHandler lngLatHandler;
    private final OrderValidationHandler orderValidationHandler;

    public LngLatControllers(LngLatHandler lngLatHandler, OrderValidationHandler orderValidationHandler) {
        this.lngLatHandler = lngLatHandler;
        this.orderValidationHandler = orderValidationHandler;
    }

    /**
     * Verifies the service is alive.
     */
    @GetMapping("/isAlive")
    public boolean isAlive() {
        return true;
    }

    /**
     * Returns student ID
     */
    @GetMapping("/uuid")
    public String uuid() {
        return "s2324495";
    }

    /**
     * Calculates the Euclidean distance between two positions.
     */
    @PostMapping("/distanceTo")
    public Double calculateDistanceTo(@RequestBody LngLatPair request) {
        if (request.position1() == null || request.position2() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return lngLatHandler.distanceTo(request.position1(), request.position2());
    }

    /**
     * Checks if two positions are close to each other.
     */
    @PostMapping("/isCloseTo")
    public Boolean calculateCloseTo(@RequestBody LngLatPair request) {
        if (request.position1() == null || request.position2() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return lngLatHandler.isCloseTo(request.position1(), request.position2());
    }

    /**
     * Determines the next position given a start point and angle.
     */
    @PostMapping("/nextPosition")
    public LngLat nextPosition(@RequestBody Position request) {
        if (request.start() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return lngLatHandler.nextPosition(request.start(), request.angle());
    }

    /**
     * Verifies if a position is within a specified polygonal region.
     */
    @PostMapping("/isInRegion")
    public Boolean isInRegion(@RequestBody isInRegionRequest request) {
        List<LngLat> vertices = request.region().vertices();
        if (vertices == null || request.position() == null || vertices.size() < 4) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        // Ensure the polygon is closed and not degenerate
        if (!vertices.get(0).equals(vertices.get(vertices.size() - 1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        boolean allSame = vertices.stream().allMatch(v -> v.equals(vertices.get(0)));
        if (allSame) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return lngLatHandler.isInCentralArea(request.position(), request.region());
    }

    /**
     * Computes a delivery path for a valid order.
     */
    @PostMapping("/calcDeliveryPath")
    public List<LngLat> calculateDeliveryPath(@RequestBody Order order) {
        Restaurant[] restaurants = orderValidationHandler.fetchRestaurants();
        Order validatedOrder = orderValidationHandler.validateOrder(order, restaurants);

        if (!validatedOrder.getOrderStatus().equals(OrderStatus.VALID)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return lngLatHandler.calculateDeliveryPath(validatedOrder);
    }

    /**
     * Returns the delivery path for a valid order in GeoJSON format.
     */
    @PostMapping("/calcDeliveryPathAsGeoJson")
    public Map<String, Object> calcDeliveryPathAsGeoJson(@RequestBody Order order) {
        Restaurant[] restaurants = orderValidationHandler.fetchRestaurants();
        Order validatedOrder = orderValidationHandler.validateOrder(order, restaurants);

        if (!validatedOrder.getOrderStatus().equals(OrderStatus.VALID)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return lngLatHandler.calculateDeliveryPathAsGeoJson(validatedOrder);
    }
}
