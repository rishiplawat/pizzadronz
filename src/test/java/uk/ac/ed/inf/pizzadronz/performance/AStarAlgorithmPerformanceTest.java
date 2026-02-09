package uk.ac.ed.inf.pizzadronz.performance;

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
 * Performance tests for {@link AStarAlgorithm} with an explicit time threshold.
 */
class AStarAlgorithmPerformanceTest {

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

    /**
     * Tests that findPath completes under the chosen time threshold and reaches the goal.
     */
    @Test
    void findPath_ShouldCompleteUnderOneSecond() {
        AStarAlgorithm aStar = new AStarAlgorithm(HANDLER);

        Region largeCentralArea = new Region("central", List.of(
                new LngLat(-1.0, -1.0),
                new LngLat(1.0, -1.0),
                new LngLat(1.0, 1.0),
                new LngLat(-1.0, 1.0),
                new LngLat(-1.0, -1.0)
        ));

        LngLat start = new LngLat(0.0, 0.0);
        LngLat goal = new LngLat(0.00030, 0.0);

        List<LngLat> path = assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                () -> aStar.findPath(start, goal, List.of(), largeCentralArea)
        );

        assertFalse(path.isEmpty());
        assertTrue(HANDLER.isCloseTo(path.get(path.size() - 1), goal));
    }
}
