package uk.ac.ed.inf.pizzadronz.utils;

import uk.ac.ed.inf.pizzadronz.data.LngLat;

import java.util.List;

/**
 * Utility class for point-in-polygon detection using the Ray Casting algorithm.
 */
public class RayCastingAlgorithm {

    /**
     * Checks if a point lies exactly on the edge of a polygon.
     *
     * @param point   The point to check.
     * @param vertex1 One endpoint of the polygon edge.
     * @param vertex2 The other endpoint of the polygon edge.
     * @return True if the point is on the edge, false otherwise.
     */
    private static boolean isPointOnEdge(LngLat point, LngLat vertex1, LngLat vertex2) {
        double minLng = Math.min(vertex1.lng(), vertex2.lng());
        double maxLng = Math.max(vertex1.lng(), vertex2.lng());
        double minLat = Math.min(vertex1.lat(), vertex2.lat());
        double maxLat = Math.max(vertex1.lat(), vertex2.lat());

        // Check if the point is within the bounding box of the edge
        if (point.lng() >= minLng && point.lng() <= maxLng && point.lat() >= minLat && point.lat() <= maxLat) {
            double crossProduct = (point.lat() - vertex1.lat()) * (vertex2.lng() - vertex1.lng()) -
                    (point.lng() - vertex1.lng()) * (vertex2.lat() - vertex1.lat());

            // Check if the cross product is close to zero (point is on the line)
            return Math.abs(crossProduct) < 1e-10;
        }
        return false;
    }

    /**
     * Determines if a point is inside a polygon using the Ray Casting algorithm.
     *
     * @param point   The point to check.
     * @param polygon The list of vertices defining the polygon.
     * @return True if the point is inside the polygon, false otherwise.
     */
    public static boolean isPointInPolygon(LngLat point, List<LngLat> polygon) {
        boolean isInside = false;
        int n = polygon.size();

        // Check if the point lies on any edge of the polygon
        for (int i = 0, j = n - 1; i < n; j = i++) {
            LngLat vertex1 = polygon.get(i);
            LngLat vertex2 = polygon.get(j);
            if (isPointOnEdge(point, vertex1, vertex2)) {
                return true;
            }
        }

        // Perform the Ray Casting algorithm
        for (int i = 0, j = n - 1; i < n; j = i++) {
            LngLat vertex1 = polygon.get(i);
            LngLat vertex2 = polygon.get(j);

            // Check if the ray intersects with the polygon edge
            boolean pointIsBetweenEdgeYRange = (vertex1.lat() > point.lat()) != (vertex2.lat() > point.lat());

            if (pointIsBetweenEdgeYRange) {
                double intersectionX = vertex1.lng() + (point.lat() - vertex1.lat()) * (vertex2.lng() - vertex1.lng()) / (vertex2.lat() - vertex1.lat());

                if (point.lng() < intersectionX) {
                    isInside = !isInside; // Flip the isInside flag
                }
            }
        }
        return isInside;
    }
}
