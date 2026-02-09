package uk.ac.ed.inf.pizzadronz.data;

import java.util.List;
/**
 * Defines the name of the region and the vertices it has
 * @param name is the name given to the region (optional)
 * @param vertices refers to the number of
 */
public record Region (String name, List<LngLat> vertices ) {

}
