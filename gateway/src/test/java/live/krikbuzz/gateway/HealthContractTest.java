package live.krikbuzz.gateway;

import static org.springframework.test.web.reactive.server.WebTestClient.bindToController;
import org.junit.jupiter.api.Test;

class HealthContractTest {
    @Test void healthContractReturnsOk() {
        bindToController(new HealthController()).build().get().uri("/api/health").exchange()
                .expectStatus().isOk().expectBody().json("{\"status\":\"ok\"}");
    }
}
