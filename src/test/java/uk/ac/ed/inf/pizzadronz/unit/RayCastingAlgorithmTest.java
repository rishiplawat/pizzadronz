package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.utils.RayCastingAlgorithm;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link RayCastingAlgorithm} point-in-polygon behaviour.
 */
class RayCastingAlgorithmTest {

    private static List<LngLat> square() {
        return List.of(
                new LngLat(0.0, 0.0),
                new LngLat(1.0, 0.0),
                new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0),
                new LngLat(0.0, 0.0)
        );
    }

    /**
     * Tests that a point strictly inside the polygon is reported as inside.
     */
    @Test
    void pointInside_ShouldReturnTrue() {
        assertTrue(RayCastingAlgorithm.isPointInPolygon(new LngLat(0.5, 0.5), square()));
    }

    /**
     * Tests that a point outside the polygon is reported as outside.
     */
    @Test
    void pointOutside_ShouldReturnFalse() {
        assertFalse(RayCastingAlgorithm.isPointInPolygon(new LngLat(2.0, 2.0), square()));
    }

    /**
     * Tests the boundary behaviour for a point on an edge.
     */
    @Test
    void pointOnEdge_ShouldReturnTrue() {
        assertTrue(RayCastingAlgorithm.isPointInPolygon(new LngLat(0.5, 0.0), square()));
    }

    /**
     * Tests the boundary behaviour for a point on a vertex.
     */
    @Test
    void pointOnVertex_ShouldReturnTrue() {
        assertTrue(RayCastingAlgorithm.isPointInPolygon(new LngLat(0.0, 0.0), square()));
    }
}
