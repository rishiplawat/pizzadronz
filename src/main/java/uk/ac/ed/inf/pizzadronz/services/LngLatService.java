package uk.ac.ed.inf.pizzadronz.services;

import org.springframework.stereotype.Service;
import uk.ac.ed.inf.pizzadronz.constant.SystemConstants;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Order;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.interfaces.DeliveryPathDataFetcherHandler;
import uk.ac.ed.inf.pizzadronz.interfaces.LngLatHandler;
import uk.ac.ed.inf.pizzadronz.utils.AStarAlgorithm;
import uk.ac.ed.inf.pizzadronz.utils.RayCastingAlgorithm;

import java.util.*;

/**
 * Implementation of LngLatHandler {@link LngLatHandler} for handling geospatial operations.
 * Uses injected DeliveryPathDataFetcher for fetching no-fly zones and central areas.
 */
@Service
public class LngLatService implements LngLatHandler {

    private final DeliveryPathDataFetcherHandler deliveryPathDataFetcherHandler;

    public LngLatService(DeliveryPathDataFetcherHandler deliveryPathDataFetcherHandler) {
        this.deliveryPathDataFetcherHandler = deliveryPathDataFetcherHandler;
    }

    @Override
    public double distanceTo(LngLat startPosition, LngLat endPosition) {
        // Calculates the straight-line distance between two positions.
        double latDiff = endPosition.lat() - startPosition.lat();
        double lngDiff = endPosition.lng() - startPosition.lng();
        return Math.sqrt(latDiff * latDiff + lngDiff * lngDiff);
    }

    @Override
    public boolean isCloseTo(LngLat startPosition, LngLat otherPosition) {
        // Determines if two positions are within the close threshold defined in SystemConstants.
        return distanceTo(startPosition, otherPosition) < SystemConstants.DRONE_IS_CLOSE_DISTANCE;
    }

    @Override
    public LngLat nextPosition(LngLat startPosition, double angle) {
        // Computes the next position based on the move distance and angle in degrees.
        double radians = Math.toRadians(angle);
        double newLat = startPosition.lat() + (SystemConstants.DRONE_MOVE_DISTANCE * Math.sin(radians));
        double newLng = startPosition.lng() + (SystemConstants.DRONE_MOVE_DISTANCE * Math.cos(radians));
        return new LngLat(newLng, newLat);
    }

    @Override
    public boolean isInRegion(LngLat position, Region region) {
        // Uses Ray Casting algorithm to check if the position is inside the region's polygon.
        return RayCastingAlgorithm.isPointInPolygon(position, region.vertices());
    }

    @Override
    public List<LngLat> calculateDeliveryPath(Order order) {
        // Fetches data for no-fly zones and central area to calculate a path using A* algorithm.
        List<Region> noFlyZones = deliveryPathDataFetcherHandler.fetchNoFlyZones();
        Region centralArea = deliveryPathDataFetcherHandler.fetchCentralArea();

        LngLat start = order.getAssociatedRestaurant().location();
        LngLat goal = new LngLat(SystemConstants.APPLETON_LNG, SystemConstants.APPLETON_LAT);

        AStarAlgorithm aStar = new AStarAlgorithm(this);
        return aStar.findPath(start, goal, noFlyZones, centralArea);
    }

    @Override
    public Map<String, Object> calculateDeliveryPathAsGeoJson(Order order) {
        // Converts the calculated delivery path into GeoJSON format for visualization.
        List<LngLat> path = calculateDeliveryPath(order);

        Map<String, Object> geoJson = new LinkedHashMap<>();
        geoJson.put("type", "FeatureCollection");

        Map<String, Object> feature = new LinkedHashMap<>();
        feature.put("type", "Feature");

        Map<String, Object> geometry = new LinkedHashMap<>();
        geometry.put("type", "LineString");

        // Convert the path to GeoJSON coordinates
        List<List<Double>> coordinates = new ArrayList<>();
        for (LngLat point : path) {
            coordinates.add(Arrays.asList(point.lng(), point.lat()));
        }
        geometry.put("coordinates", coordinates);

        feature.put("geometry", geometry);
        feature.put("properties", Collections.emptyMap());
        geoJson.put("features", List.of(feature));

        return geoJson;
    }
}
