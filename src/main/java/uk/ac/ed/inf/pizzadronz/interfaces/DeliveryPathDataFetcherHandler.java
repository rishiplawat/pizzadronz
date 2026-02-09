package uk.ac.ed.inf.pizzadronz.interfaces;

import uk.ac.ed.inf.pizzadronz.data.Region;

import java.util.List;

/**
 * Defines methods for fetching data required to calculate delivery paths,
 * including no-fly zones and the central area.
 */
public interface DeliveryPathDataFetcherHandler {

    /**
     * Fetches the list of no-fly zones.
     *
     * @return a list of {@link Region} objects representing no-fly zones.
     */
    List<Region> fetchNoFlyZones();

    /**
     * Fetches the central area.
     *
     * @return a {@link Region} object representing the central area.
     */
    Region fetchCentralArea();
}
