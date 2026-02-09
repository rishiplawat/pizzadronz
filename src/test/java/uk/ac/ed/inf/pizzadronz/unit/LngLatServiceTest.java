package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Restaurant;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.constant.SystemConstants;
import uk.ac.ed.inf.pizzadronz.interfaces.DeliveryPathDataFetcherHandler;
import uk.ac.ed.inf.pizzadronz.services.LngLatService;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the LngLatService.
 */
public class LngLatServiceTest {

    private final uk.ac.ed.inf.pizzadronz.services.LngLatService lngLatService =
            new uk.ac.ed.inf.pizzadronz.services.LngLatService(null); // No external dependencies for unit tests

    /**
     * Tests the calculation of distance between two known points.
     */
    @Test
    void testDistanceTo_KnownPoints() {
        LngLat point1 = new LngLat(-3.192473, 55.946233);
        LngLat point2 = new LngLat(-3.192473, 55.942617);
        double distance = lngLatService.distanceTo(point1, point2);
        assertEquals(0.003616, distance, 1e-6, "Distance should match the calculated value");
    }

    /**
     * Tests the calculation of distance between identical points, which should return zero.
     */
    @Test
    void testDistanceTo_IdenticalPoints() {
        LngLat point1 = new LngLat(-3.192473, 55.946233);
        double distance = lngLatService.distanceTo(point1, point1);
        assertEquals(0, distance, "Distance between identical points should be zero");
    }

    /**
     * Tests that distanceTo is symmetric (distance A->B equals distance B->A).
     */
    @Test
    void testDistanceTo_IsSymmetric() {
        LngLat point1 = new LngLat(-3.192473, 55.946233);
        LngLat point2 = new LngLat(-3.184319, 55.942617);
        assertEquals(
                lngLatService.distanceTo(point1, point2),
                lngLatService.distanceTo(point2, point1),
                1e-12
        );
    }

    /**
     * Tests whether two close points are correctly identified as being close.
     */
    @Test
    void testIsCloseTo_ClosePoints() {
        LngLat position1 = new LngLat(-3.192473, 55.946233);
        LngLat position2 = new LngLat(-3.192473, 55.946117); // Close point
        assertTrue(lngLatService.isCloseTo(position1, position2), "Points within close distance should return true");
    }

    /**
     * Tests isCloseTo when the distance is exactly at the threshold boundary.
     */
    @Test
    void testIsCloseTo_ExactlyAtThreshold() {
        LngLat position1 = new LngLat(0.0, 0.0);
        double threshold = SystemConstants.DRONE_IS_CLOSE_DISTANCE;
        LngLat position2 = new LngLat(threshold, 0.0);
        assertFalse(lngLatService.isCloseTo(position1, position2));
    }


    /**
     * Tests whether two far points are correctly identified as not being close.
     */
    @Test
    void testIsCloseTo_FarPoints() {
        LngLat position1 = new LngLat(-3.192473, 55.946233);
        LngLat position2 = new LngLat(-3.200, 55.950); // Far point
        assertFalse(lngLatService.isCloseTo(position1, position2), "Points outside close distance should return false");
    }

    /**
     * Tests the calculation of the next position given a valid angle.
     */
    @Test
    void testNextPosition_ValidAngle() {
        LngLat start = new LngLat(-3.192473, 55.946233);
        LngLat result = lngLatService.nextPosition(start, 90); // 90 degrees (North)
        assertEquals(-3.192473, result.lng(), 1e-6, "Longitude should remain the same at 90 degrees");
        assertEquals(55.946383, result.lat(), 1e-6, "Latitude should increase at 90 degrees");
    }

    /**
     * Tests nextPosition moves east for angle 0 degrees.
     */
    @Test
    void testNextPosition_Angle0_ShouldMoveEast() {
        LngLat start = new LngLat(0.0, 0.0);
        LngLat result = lngLatService.nextPosition(start, 0);
        assertEquals(0.0, result.lat(), 1e-12);
        assertEquals(SystemConstants.DRONE_MOVE_DISTANCE, result.lng(), 1e-12);
    }

    /**
     * Tests nextPosition treats 360 degrees the same as 0 degrees.
     */
    @Test
    void testNextPosition_Angle360_ShouldMatchAngle0() {
        LngLat start = new LngLat(0.0, 0.0);
        LngLat result = lngLatService.nextPosition(start, 360);
        assertEquals(0.0, result.lat(), 1e-12);
        assertEquals(SystemConstants.DRONE_MOVE_DISTANCE, result.lng(), 1e-12);
    }

    /**
     * Tests whether a point inside a valid polygon region is correctly identified as being inside.
     */
    @Test
    void testIsInRegion_PointInsideValidPolygon() {
        LngLat position = new LngLat(-3.186000, 55.944000);
        Region region = new Region("central", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233) // Closing polygon
        ));
        assertTrue(lngLatService.isInRegion(position, region), "Point should be inside the valid polygon region");
    }

    /**
     * Tests whether a point outside a valid polygon region is correctly identified as being outside.
     */
    @Test
    void testIsInRegion_PointOutsideValidPolygon() {
        LngLat position = new LngLat(-3.186000, 55.950000); // Point clearly outside
        Region region = new Region("central", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233) // Closing polygon
        ));
        assertFalse(lngLatService.isInRegion(position, region), "Point outside the valid polygon region should return false");
    }

    /**
     * Tests whether a point far outside the polygon region is correctly identified as being outside.
     */
    @Test
    void testIsInRegion_PointFarOutsidePolygon() {
        LngLat position = new LngLat(100.234, 78.222); // Far away
        Region region = new Region("central", List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233),
                new LngLat(-3.192473, 55.946233) // Closing polygon
        ));
        assertFalse(lngLatService.isInRegion(position, region), "Point far outside the polygon should return false");
    }

    /**
     * Tests the boundary behaviour for a point on the polygon boundary.
     */
    @Test
    void testIsInRegion_PointOnBoundary_ShouldReturnTrue() {
        Region region = new Region("square", List.of(
                new LngLat(0.0, 0.0),
                new LngLat(1.0, 0.0),
                new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0),
                new LngLat(0.0, 0.0)
        ));

        LngLat onEdge = new LngLat(0.5, 0.0);
        assertTrue(lngLatService.isInRegion(onEdge, region));
    }

    /**
     * Tests GeoJSON output formatting for a known deterministic path.
     */
    @Test
    void testCalculateDeliveryPathAsGeoJson_BuildsExpectedGeoJson() {
        List<LngLat> knownPath = List.of(
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617)
        );

        LngLatService service = new LngLatService(null) {
            @Override
            public List<LngLat> calculateDeliveryPath(Order order) {
                return knownPath;
            }
        };

        Map<String, Object> geoJson = service.calculateDeliveryPathAsGeoJson(new Order());

        assertEquals("FeatureCollection", geoJson.get("type"));
        assertTrue(geoJson.containsKey("features"));

        List<?> features = (List<?>) geoJson.get("features");
        assertEquals(1, features.size());

        Map<?, ?> feature = (Map<?, ?>) features.get(0);
        assertEquals("Feature", feature.get("type"));

        Map<?, ?> geometry = (Map<?, ?>) feature.get("geometry");
        assertEquals("LineString", geometry.get("type"));

        List<?> coordinates = (List<?>) geometry.get("coordinates");
        assertEquals(2, coordinates.size());
        assertEquals(List.of(-3.192473, 55.946233), coordinates.get(0));
        assertEquals(List.of(-3.192473, 55.942617), coordinates.get(1));
    }

    /**
     * Tests calculateDeliveryPath uses the external fetcher handler for required data.
     */
    @Test
    void testCalculateDeliveryPath_InvokesExternalFetchers() {
        DeliveryPathDataFetcherHandler fetcher = Mockito.mock(DeliveryPathDataFetcherHandler.class);

        Region centralArea = new Region("central", List.of(
                new LngLat(-10.0, 50.0),
                new LngLat(10.0, 50.0),
                new LngLat(10.0, 60.0),
                new LngLat(-10.0, 60.0),
                new LngLat(-10.0, 50.0)
        ));

        when(fetcher.fetchNoFlyZones()).thenReturn(List.of());
        when(fetcher.fetchCentralArea()).thenReturn(centralArea);

        LngLatService service = new LngLatService(fetcher);

        Order order = new Order();
        order.setAssociatedRestaurant(new Restaurant("R", new LngLat(SystemConstants.APPLETON_LNG, SystemConstants.APPLETON_LAT), null, null));

        List<LngLat> path = service.calculateDeliveryPath(order);

        assertFalse(path.isEmpty());
        verify(fetcher, times(1)).fetchNoFlyZones();
        verify(fetcher, times(1)).fetchCentralArea();
    }
}
