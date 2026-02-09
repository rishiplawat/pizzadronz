package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.interfaces.LngLatHandler;
import uk.ac.ed.inf.pizzadronz.utils.AStarAlgorithm;
import uk.ac.ed.inf.pizzadronz.utils.RayCastingAlgorithm;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link AStarAlgorithm} helper methods and path behaviour.
 */
class AStarAlgorithmTest {

    private static double distance(LngLat a, LngLat b) {
        double latDiff = b.lat() - a.lat();
        double lngDiff = b.lng() - a.lng();
        return Math.sqrt(latDiff * latDiff + lngDiff * lngDiff);
    }

    private static final LngLatHandler HANDLER = new LngLatHandler() {
        @Override
        public double distanceTo(LngLat startPosition, LngLat endPosition) {
            double latDiff = endPosition.lat() - startPosition.lat();
            double lngDiff = endPosition.lng() - startPosition.lng();
            return Math.sqrt(latDiff * latDiff + lngDiff * lngDiff);
        }

        @Override
        public boolean isCloseTo(LngLat startPosition, LngLat otherPosition) {
            return distanceTo(startPosition, otherPosition) < 0.00015;
        }

        @Override
        public boolean isInRegion(LngLat position, Region region) {
            return RayCastingAlgorithm.isPointInPolygon(position, region.vertices());
        }

        @Override
        public LngLat nextPosition(LngLat startPosition, double angle) {
            double radians = Math.toRadians(angle);
            double newLat = startPosition.lat() + (0.00015 * Math.sin(radians));
            double newLng = startPosition.lng() + (0.00015 * Math.cos(radians));
            return new LngLat(newLng, newLat);
        }

        @Override
        public List<LngLat> calculateDeliveryPath(Order order) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Map<String, Object> calculateDeliveryPathAsGeoJson(Order validatedOrder) {
            throw new UnsupportedOperationException();
        }
    };

    private final AStarAlgorithm aStar = new AStarAlgorithm(HANDLER);

    /**
     * Tests line-segment intersection for a crossing case.
     */
    @Test
    void doLineSegmentsIntersect_Crossing_ShouldReturnTrue() {
        assertTrue(aStar.doLineSegmentsIntersect(
                new LngLat(0.0, 0.0), new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0), new LngLat(1.0, 0.0)
        ));
    }

    /**
     * Tests line-segment intersection for a parallel non-intersecting case.
     */
    @Test
    void doLineSegmentsIntersect_Parallel_ShouldReturnFalse() {
        assertFalse(aStar.doLineSegmentsIntersect(
                new LngLat(0.0, 0.0), new LngLat(1.0, 0.0),
                new LngLat(0.0, 1.0), new LngLat(1.0, 1.0)
        ));
    }

    /**
     * Tests line-segment intersection for a collinear overlapping case.
     */
    @Test
    void doLineSegmentsIntersect_CollinearOverlapping_ShouldReturnTrue() {
        assertTrue(aStar.doLineSegmentsIntersect(
                new LngLat(0.0, 0.0), new LngLat(2.0, 0.0),
                new LngLat(1.0, 0.0), new LngLat(3.0, 0.0)
        ));
    }

    /**
     * Tests line-segment intersection when segments touch at a shared endpoint.
     */
    @Test
    void doLineSegmentsIntersect_TouchingAtEndpoint_ShouldReturnTrue() {
        assertTrue(aStar.doLineSegmentsIntersect(
                new LngLat(0.0, 0.0), new LngLat(1.0, 1.0),
                new LngLat(1.0, 1.0), new LngLat(2.0, 0.0)
        ));
    }

    /**
     * Tests the no-fly-zone membership check for an inside and an outside point.
     */
    @Test
    void isInNoFlyZone_PointInsideZone_ShouldReturnTrue() {
        Region zone = new Region("Z", List.of(
                new LngLat(0.0, 0.0),
                new LngLat(1.0, 0.0),
                new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0),
                new LngLat(0.0, 0.0)
        ));

        assertTrue(aStar.isInNoFlyZone(new LngLat(0.5, 0.5), List.of(zone)));
        assertFalse(aStar.isInNoFlyZone(new LngLat(2.0, 2.0), List.of(zone)));
    }

    /**
     * Tests that a path is found around a blocking no-fly zone and still reaches the goal.
     */
    @Test
    void findPath_WithObstacle_ShouldAvoidNoFlyZoneAndReachGoal() {
        Region central = new Region("central", List.of(
                new LngLat(-1.0, -1.0),
                new LngLat(1.0, -1.0),
                new LngLat(1.0, 1.0),
                new LngLat(-1.0, 1.0),
                new LngLat(-1.0, -1.0)
        ));

        Region blockingZone = new Region("BLOCK", List.of(
                new LngLat(0.00015, -0.00010),
                new LngLat(0.00030, -0.00010),
                new LngLat(0.00030, 0.00010),
                new LngLat(0.00015, 0.00010),
                new LngLat(0.00015, -0.00010)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goal = new LngLat(0.00045, 0.0);

        List<LngLat> path = aStar.findPath(start, goal, List.of(blockingZone), central);
        assertFalse(path.isEmpty());

        LngLat last = path.get(path.size() - 1);
        assertTrue(HANDLER.isCloseTo(last, goal));

        for (LngLat point : path) {
            assertFalse(HANDLER.isInRegion(point, blockingZone), "Point should not be inside no-fly zone");
        }

        for (int i = 0; i < path.size() - 1; i++) {
            LngLat a = path.get(i);
            LngLat b = path.get(i + 1);
            assertEquals(0.00015, distance(a, b), 1e-10, "Each step should be one move distance");
            for (int e = 0; e < blockingZone.vertices().size() - 1; e++) {
                LngLat p = blockingZone.vertices().get(e);
                LngLat q = blockingZone.vertices().get(e + 1);
                assertFalse(aStar.doLineSegmentsIntersect(a, b, p, q), "Segment should not intersect no-fly zone");
            }
        }
    }

    /**
     * Tests that a start inside a tiny central region does not allow reaching a far goal.
     */
    @Test
    void findPath_StartInsideCentral_GoalOutside_ShouldNotLeaveCentral() {
        Region central = new Region("central", List.of(
                new LngLat(-0.00005, -0.00005),
                new LngLat(0.00005, -0.00005),
                new LngLat(0.00005, 0.00005),
                new LngLat(-0.00005, 0.00005),
                new LngLat(-0.00005, -0.00005)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goalOutside = new LngLat(0.001, 0.001);

        assertTimeoutPreemptively(
                Duration.ofMillis(250),
                () -> assertThrows(RuntimeException.class, () -> aStar.findPath(start, goalOutside, List.of(), central))
        );
    }

    /**
     * Tests that if the start is already within "isCloseTo" distance of the goal, the path is immediately complete.
     */
    @Test
    void findPath_StartAlreadyCloseToGoal_ShouldReturnSinglePointPath() {
        Region central = new Region("central", List.of(
                new LngLat(-1.0, -1.0),
                new LngLat(1.0, -1.0),
                new LngLat(1.0, 1.0),
                new LngLat(-1.0, 1.0),
                new LngLat(-1.0, -1.0)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goalVeryClose = new LngLat(0.00010, 0.0); // < 0.00015

        List<LngLat> path = aStar.findPath(start, goalVeryClose, List.of(), central);
        assertEquals(List.of(start), path);
    }

    /**
     * Tests that when the goal is exactly one move away, the path contains the direct neighbor step.
     */
    @Test
    void findPath_GoalExactlyOneMoveAway_ShouldReturnTwoPointPath() {
        Region central = new Region("central", List.of(
                new LngLat(-1.0, -1.0),
                new LngLat(1.0, -1.0),
                new LngLat(1.0, 1.0),
                new LngLat(-1.0, 1.0),
                new LngLat(-1.0, -1.0)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goal = new LngLat(0.00015, 0.0); // exactly one move east

        List<LngLat> path = aStar.findPath(start, goal, List.of(), central);
        assertEquals(2, path.size());
        assertEquals(start, path.get(0));
        assertEquals(goal, path.get(1));
    }

    /**
     * Tests that moving from outside central area to a goal inside the central area is allowed.
     */
    @Test
    void findPath_StartOutsideCentral_GoalInsideCentral_ShouldReachGoalInsideCentral() {
        Region central = new Region("central", List.of(
                new LngLat(0.00100, -0.00100),
                new LngLat(0.00300, -0.00100),
                new LngLat(0.00300, 0.00100),
                new LngLat(0.00100, 0.00100),
                new LngLat(0.00100, -0.00100)
        ));

        LngLat start = new LngLat(0.0, 0.0); // outside central
        LngLat goal = new LngLat(0.00210, 0.0); // inside central

        List<LngLat> path = aStar.findPath(start, goal, List.of(), central);
        assertFalse(path.isEmpty());

        LngLat last = path.get(path.size() - 1);
        assertTrue(HANDLER.isCloseTo(last, goal));
        assertTrue(HANDLER.isInRegion(last, central), "Last step should remain inside central area");
    }

    /**
     * Tests that the algorithm is deterministic for a fixed setup.
     */
    @Test
    void findPath_DeterministicForFixedSetup() {
        Region central = new Region("central", List.of(
                new LngLat(-1.0, -1.0),
                new LngLat(1.0, -1.0),
                new LngLat(1.0, 1.0),
                new LngLat(-1.0, 1.0),
                new LngLat(-1.0, -1.0)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goal = new LngLat(0.00045, 0.00015);

        List<LngLat> p1 = aStar.findPath(start, goal, List.of(), central);
        List<LngLat> p2 = aStar.findPath(start, goal, List.of(), central);

        assertEquals(p1, p2);
    }
}
