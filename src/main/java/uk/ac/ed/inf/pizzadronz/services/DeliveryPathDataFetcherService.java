package uk.ac.ed.inf.pizzadronz.services;

import org.springframework.stereotype.Service;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.interfaces.DeliveryPathDataFetcherHandler;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

/**
 * Implementation of {@link DeliveryPathDataFetcherHandler} that retrieves data from external APIs.
 */
@Service
public class DeliveryPathDataFetcherService implements DeliveryPathDataFetcherHandler {

    private final RestTemplate restTemplate;

    public DeliveryPathDataFetcherService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public List<Region> fetchNoFlyZones() {
        // Retrieve the list of no-fly zones from the external API
        String url = "https://ilp-rest-2024.azurewebsites.net/noFlyZones";
        return Arrays.asList(restTemplate.getForObject(url, Region[].class));
    }

    @Override
    public Region fetchCentralArea() {
        // Retrieve the central area region from the external API
        String url = "https://ilp-rest-2024.azurewebsites.net/centralArea";
        return restTemplate.getForObject(url, Region.class);
    }
}
