package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.services.DeliveryPathDataFetcherService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Offline unit tests for {@link DeliveryPathDataFetcherService} using a mocked {@link RestTemplate}.
 */
class DeliveryPathDataFetcherServiceOfflineTest {

    /**
     * Tests fetching no-fly zones returns the mocked array as a list.
     */
    @Test
    void fetchNoFlyZones_ShouldReturnListFromExternalResponse() {
        RestTemplate restTemplate = Mockito.mock(RestTemplate.class);
        DeliveryPathDataFetcherService service = new DeliveryPathDataFetcherService(restTemplate);

        Region zone = new Region("Z", List.of(
                new LngLat(0.0, 0.0),
                new LngLat(1.0, 0.0),
                new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0),
                new LngLat(0.0, 0.0)
        ));

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenReturn(new Region[]{zone});

        List<Region> zones = service.fetchNoFlyZones();
        assertNotNull(zones);
        assertEquals(1, zones.size());
        assertEquals("Z", zones.get(0).name());
    }

    /**
     * Tests fetching central area returns the mocked region.
     */
    @Test
    void fetchCentralArea_ShouldReturnRegionFromExternalResponse() {
        RestTemplate restTemplate = Mockito.mock(RestTemplate.class);
        DeliveryPathDataFetcherService service = new DeliveryPathDataFetcherService(restTemplate);

        Region central = new Region("central", List.of(
                new LngLat(0.0, 0.0),
                new LngLat(1.0, 0.0),
                new LngLat(1.0, 1.0),
                new LngLat(0.0, 1.0),
                new LngLat(0.0, 0.0)
        ));

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/centralArea"), eq(Region.class)))
                .thenReturn(central);

        Region fetched = service.fetchCentralArea();
        assertNotNull(fetched);
        assertEquals("central", fetched.name());
    }

    /**
     * Tests failure behaviour when the external no-fly-zones call throws.
     */
    @Test
    void fetchNoFlyZones_WhenExternalCallFails_ShouldThrow() {
        RestTemplate restTemplate = Mockito.mock(RestTemplate.class);
        DeliveryPathDataFetcherService service = new DeliveryPathDataFetcherService(restTemplate);

        when(restTemplate.getForObject(eq("https://ilp-rest-2024.azurewebsites.net/noFlyZones"), eq(Region[].class)))
                .thenThrow(new RestClientException("down"));

        assertThrows(RestClientException.class, service::fetchNoFlyZones);
    }
}
