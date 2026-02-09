package uk.ac.ed.inf.pizzadronz.data;

import java.util.List;

/**
 * Defines a region input
 * @param position is the lat and lng of the point to be checked
 * @param region is the details of the region with its name and vertices
 */

public record isInRegionRequest(LngLat position, Region region) {

}
