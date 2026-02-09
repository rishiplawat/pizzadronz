package uk.ac.ed.inf.pizzadronz.performance;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import uk.ac.ed.inf.pizzadronz.data.LngLat;
import uk.ac.ed.inf.pizzadronz.data.LngLatPair;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Performance-style test ensuring the service stays responsive under concurrent load.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ConcurrentRequestsTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String baseUrl(String endpoint) {
        return "http://localhost:" + port + endpoint;
    }

    /**
     * Tests that many concurrent requests complete successfully within a time limit.
     */
    @Test
    void concurrentRequests_ShouldAllSucceed() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            int threads = 8;
            int requests = 40;
            ExecutorService executor = Executors.newFixedThreadPool(threads);
            try {
                List<CompletableFuture<Void>> futures = new ArrayList<>();
                for (int i = 0; i < requests; i++) {
                    CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                        ResponseEntity<String> isAlive = restTemplate.getForEntity(baseUrl("/isAlive"), String.class);
                        assertThat(isAlive.getStatusCode()).isEqualTo(HttpStatus.OK);
                        assertThat(isAlive.getBody()).isEqualTo("true");

                        LngLatPair pair = new LngLatPair(
                                new LngLat(-3.192473, 55.946233),
                                new LngLat(-3.192473, 55.942617)
                        );
                        ResponseEntity<Double> distance = restTemplate.postForEntity(baseUrl("/distanceTo"), pair, Double.class);
                        assertThat(distance.getStatusCode()).isEqualTo(HttpStatus.OK);
                        assertThat(distance.getBody())
                                .isNotNull()
                                .isCloseTo(0.003616000000000952, within(1e-6));
                    }, executor);
                    futures.add(future);
                }

                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            } finally {
                executor.shutdownNow();
            }
        });
    }
}
