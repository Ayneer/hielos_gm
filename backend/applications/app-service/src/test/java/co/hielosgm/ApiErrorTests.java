package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import idempotencyfixture.IdempotencyFixtureConfiguration;
import idempotencyfixture.StepGate;
import idempotencyfixture.entrypoint.api.sales.SalesHandler;
import idempotencyfixture.model.sales.gateways.service.SaleCheckpointService;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * NFR-UX-001: the running application answers every error with Problem Details and a stable code.
 *
 * <p>It uses the sample module {@code sales} of {@code idempotencyfixture}, which registers sales over
 * HTTP against a real PostgreSQL.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({PostgresTestConfiguration.class, IdempotencyFixtureConfiguration.class})
class ApiErrorTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String SALES = "/api/v1/fixture/sales";
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final String SALE = "{\"customer\":\"Ana\",\"amount\":12500.00}";
    private static final String OTHER_SALE = "{\"customer\":\"Ana\",\"amount\":99000.00}";

    @LocalServerPort
    private int port;

    @Autowired
    private StepGate gate;

    private WebTestClient client;

    @BeforeEach
    void createClient() {
        gate.reset();
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).responseTimeout(TIMEOUT).build();
    }

    @AfterEach
    void releaseHeldFlows() {
        gate.reset();
    }

    @Test
    @DisplayName("NFR-UX-001: a key reused with other data answers 409 with the code IDEMPOTENCY_KEY_REUSED")
    void reusedKeyAnswersConflict() {
        UUID key = UUID.randomUUID();
        send(key, SALE).expectStatus().isCreated();

        send(key, OTHER_SALE)
                .expectStatus().isEqualTo(409)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("IDEMPOTENCY_KEY_REUSED")
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.title").isEqualTo("Solicitud repetida con otros datos")
                .jsonPath("$.instance").isEqualTo(SALES);
    }

    @Test
    @DisplayName("NFR-UX-001: a request without the header Idempotency-Key answers 400 with the code INVALID_REQUEST")
    void missingHeaderAnswersBadRequest() {
        client.post().uri(SALES)
                .header(SalesHandler.ORGANIZATION_HEADER, ORGANIZATION.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(SALE)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("INVALID_REQUEST")
                .jsonPath("$.title").isEqualTo("Solicitud inválida");
    }

    @Test
    @DisplayName("NFR-UX-001: an unknown route answers 404 with the code RESOURCE_NOT_FOUND")
    void unknownRouteAnswersNotFound() {
        client.get().uri("/api/v1/route-that-does-not-exist")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code").isEqualTo("RESOURCE_NOT_FOUND")
                .jsonPath("$.title").isEqualTo("Recurso no encontrado");
    }

    @Test
    @DisplayName("NFR-UX-001: an unexpected error answers 500 with the code INTERNAL_ERROR and no internal detail")
    void unexpectedErrorAnswersInternalError() {
        gate.failOnceAt(SaleCheckpointService.SALE_SAVED);

        String body = send(UUID.randomUUID(), SALE)
                .expectStatus().isEqualTo(500)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        assertThat(body).contains("\"code\":\"INTERNAL_ERROR\"", "\"title\":\"Error inesperado\"")
                .doesNotContain("Planned failure", "Exception", "trace");
    }

    private WebTestClient.ResponseSpec send(UUID key, String body) {
        return client.post().uri(SALES)
                .header(IdempotencyKeyValue.HEADER, key.toString())
                .header(SalesHandler.ORGANIZATION_HEADER, ORGANIZATION.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange();
    }
}
