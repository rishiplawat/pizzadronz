package uk.ac.ed.inf.pizzadronz.data;

import org.springframework.lang.NonNull;

/**
 * Defines 2 points with longitude @lng and latitude @lat.
 * @param position1 is the first position of the drone
 * @param position2 is the second position of the drone
 */
public record LngLatPair(@NonNull LngLat position1, @NonNull LngLat position2) {

}
