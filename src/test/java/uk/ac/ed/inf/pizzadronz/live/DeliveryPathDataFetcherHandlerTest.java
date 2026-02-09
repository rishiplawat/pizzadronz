package uk.ac.ed.inf.pizzadronz.live;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.springframework.web.client.RestTemplate;
import uk.ac.ed.inf.pizzadronz.data.Region;
import uk.ac.ed.inf.pizzadronz.services.DeliveryPathDataFetcherService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link DeliveryPathDataFetcherHandlerTest}.
 * These tests verify the interaction with the real external API to fetch no-fly zones and central area data.
 */
@Tag("live")
public class DeliveryPathDataFetcherHandlerTest {

    /**
     * Tests fetching no-fly zones from the real API.
     * This validates that the API returns a non-null and non-empty list of no-fly zones.
     */
    @Test
    void testFetchNoFlyZones_RealAPI() {
        RestTemplate restTemplate = new RestTemplate();
        DeliveryPathDataFetcherService service = new DeliveryPathDataFetcherService(restTemplate);

        List<Region> noFlyZones = service.fetchNoFlyZones();

        assertNotNull(noFlyZones, "No-fly zones should not be null");
        assertFalse(noFlyZones.isEmpty(), "No-fly zones should not be empty");
    }

    /**
     * Tests fetching the central area from the real API.
     * This validates that the API returns a non-null central area object.
     */
    @Test
    void testFetchCentralArea_RealAPI() {
        RestTemplate restTemplate = new RestTemplate();
        DeliveryPathDataFetcherService service = new DeliveryPathDataFetcherService(restTemplate);

        Region centralArea = service.fetchCentralArea();

        assertNotNull(centralArea, "Central Area should not be null");
    }
}
