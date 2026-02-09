package uk.ac.ed.inf.pizzadronz.interfaces;

import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Region;

import java.util.List;
import java.util.Map;

/**
 * Implement the needed computations for handling LngLat positions and regions.
 */
public interface LngLatHandler {

    /**
     * Get the distance between two positions.
     *
     * @param startPosition is where the start is.
     * @param endPosition is where the end is.
     * @return the Euclidean distance between the positions.
     */
    double distanceTo(LngLat startPosition, LngLat endPosition);

    /**
     * Check if two positions are close (< than SystemConstants.DRONE_IS_CLOSE_DISTANCE).
     *
     * @param startPosition is the starting position.
     * @param otherPosition is the position to check.
     * @return true if the positions are close, false otherwise.
     */
    boolean isCloseTo(LngLat startPosition, LngLat otherPosition);

    /**
     * Check if the position is in the region (includes the border).
     *
     * @param position to check.
     * @param region as a closed polygon.
     * @return true if the position is inside the region (including the border), false otherwise.
     */
    boolean isInRegion(LngLat position, Region region);

    /**
     * Find the next position if an angle is applied to a startPosition.
     *
     * @param startPosition is where the start is.
     * @param angle is the angle to use in degrees.
     * @return the new position after the angle is applied.
     */
    LngLat nextPosition(LngLat startPosition, double angle);

    /**
     * Special handling shortcut for the central area. An implementation might add special improved
     * processing as the central region is always rectangular.
     *
     * @param point to be checked.
     * @param centralArea the central area.
     * @return true if the point is in the central area, false otherwise.
     */
    default boolean isInCentralArea(LngLat point, Region centralArea) {
        if (centralArea == null) {
            throw new IllegalArgumentException("The region is null");
        }

        return isInRegion(point, centralArea);
    }

    /**
     * Calculates the delivery path for the given order.
     *
     * @param order the order for which the path needs to be calculated.
     * @return a list of LngLat positions representing the path.
     */
    List<LngLat> calculateDeliveryPath(Order order);

    /**
     * Converts the calculated delivery path into GeoJSON format.
     *
     * @param validatedOrder the validated order for which the GeoJSON path is generated.
     * @return a map representing the GeoJSON format of the delivery path.
     */
    Map<String, Object> calculateDeliveryPathAsGeoJson(Order validatedOrder);
}
