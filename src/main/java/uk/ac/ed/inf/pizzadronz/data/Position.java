package uk.ac.ed.inf.pizzadronz.data;

/**
 * Defines a point and given angle
 * @param start is the current position of the drone
 * @param angle is the angle
 */

public record Position(LngLat start, double angle ) {
    public Position{
        if (angle < 0 || angle > 360){
            throw new IllegalArgumentException("Angle must be between 0 and 360 degrees");
        }
    }
}
