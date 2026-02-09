package uk.ac.ed.inf.pizzadronz.data;

/**
 * Defines a point using longitude @lng and latitude @lat.
 * Adds validation to ensure latitude is between -90 and 90, and longitude is between -180 and 180.
 * @param lng is the longitude
 * @param lat is the latitude
 */
public record LngLat(double lng, double lat) {
    public LngLat {
        if (lat < -90 || lat > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (lng < -180 || lng > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
    }
}
