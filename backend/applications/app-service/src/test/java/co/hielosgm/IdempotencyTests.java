package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import idempotencyfixture.IdempotencyFixtureConfiguration;
import idempotencyfixture.StepGate;
import idempotencyfixture.entrypoint.api.sales.SalesHandler;
import idempotencyfixture.model.sales.gateways.service.SaleCheckpointService;
import idempotencyfixture.usecase.sales.registersale.RegisterSaleCommand;
import idempotencyfixture.usecase.sales.registersale.RegisterSaleUseCase;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * NFR-DATA-003: a request repeated with the same idempotency key produces one effect and returns the
 * original result.
 *
 * <p>The sample module {@code sales} of {@code idempotencyfixture} registers sales through the real
 * module {@code idempotency}, over HTTP and against a real PostgreSQL. Its table exists only in the
 * test migration of {@code db/idempotencyfixture}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({PostgresTestConfiguration.class, IdempotencyFixtureConfiguration.class})
class IdempotencyTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String SALES = "/api/v1/fixture/sales";
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String SALE = "{\"customer\":\"Ana\",\"amount\":12500.00}";
    private static final String OTHER_SALE = "{\"customer\":\"Ana\",\"amount\":99000.00}";

    @LocalServerPort
    private int port;

    @Autowired
    private DatabaseClient database;

    @Autowired
    private StepGate gate;

    @Autowired
    private RegisterSaleUseCase registerSaleUseCase;

    @Autowired
    private ApplyIdempotencyUseCase applyIdempotencyUseCase;

    private WebTestClient client;

    @BeforeEach
    void resetData() {
        gate.reset();
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).responseTimeout(TIMEOUT).build();
        run("TRUNCATE idempotency.idempotency_record");
        run("TRUNCATE " + IdempotencyFixtureConfiguration.SCHEMA + ".sale RESTART IDENTITY");
    }

    @AfterEach
    void releaseHeldFlows() {
        gate.reset();
    }

    @Test
    @DisplayName("NFR-DATA-003: two simultaneous sends of the same sale save one sale and get the same response")
    void simultaneousSendsSaveOneSale() throws Exception {
        UUID key = UUID.randomUUID();
        gate.holdAt(SaleCheckpointService.SALE_SAVED);

        CompletableFuture<EntityExchangeResult<String>> first = CompletableFuture.supplyAsync(() -> send(key, SALE));
        gate.whenReached(SaleCheckpointService.SALE_SAVED).block(TIMEOUT);
        CompletableFuture<EntityExchangeResult<String>> second = CompletableFuture.supplyAsync(() -> send(key, SALE));
        waitUntilKeyInsertIsBlocked();
        gate.release(SaleCheckpointService.SALE_SAVED);

        EntityExchangeResult<String> firstResult = first.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        EntityExchangeResult<String> secondResult = second.get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        assertThat(firstResult.getResponseBody()).contains("\"number\":\"OP-000001\"");
        assertThat(secondResult.getResponseBody()).isEqualTo(firstResult.getResponseBody());
        assertThat(count("sale")).isEqualTo(1);
        assertThat(keys()).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: a retry after the first response saves nothing new and returns the original response")
    void retryReturnsOriginalResponse() {
        UUID key = UUID.randomUUID();
        String original = created(send(key, SALE));

        String retry = created(send(key, SALE));

        assertThat(retry).isEqualTo(original).contains("\"amount\":12500.00");
        assertThat(count("sale")).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: the same key with a different sale is rejected and nothing new is saved")
    void sameKeyDifferentSaleIsRejected() {
        IdempotencyKeyValue key = new IdempotencyKeyValue(UUID.randomUUID());
        StepVerifier.create(registerSaleUseCase.execute(command(ORGANIZATION, key, "12500.00"))).expectNextCount(1)
                .expectComplete().verify(TIMEOUT);

        StepVerifier.create(registerSaleUseCase.execute(command(ORGANIZATION, key, "99000.00")))
                .expectError(IdempotencyKeyReusedException.class)
                .verify(TIMEOUT);

        assertThat(count("sale")).isEqualTo(1);
        assertThat(keys()).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: the same key with a different sale over HTTP saves nothing new")
    void sameKeyDifferentSaleOverHttpSavesNothing() {
        UUID key = UUID.randomUUID();
        created(send(key, SALE));

        EntityExchangeResult<String> rejected = send(key, OTHER_SALE);

        assertThat(rejected.getStatus().isError()).isTrue();
        assertThat(count("sale")).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: a sale that fails halfway leaves no key, and its retry registers the sale once")
    void failedSaleLeavesNoKey() {
        UUID key = UUID.randomUUID();
        gate.failOnceAt(SaleCheckpointService.SALE_SAVED);

        assertThat(send(key, SALE).getStatus().is5xxServerError()).isTrue();
        assertThat(count("sale")).isZero();
        assertThat(keys()).isZero();

        assertThat(created(send(key, SALE))).contains("\"number\":\"OP-000002\"");
        assertThat(count("sale")).isEqualTo(1);
        assertThat(keys()).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: an operation that returns nothing is saved once and its retry returns nothing")
    void emptyResultIsSavedOnce() {
        ApplyIdempotencyCommand command = new ApplyIdempotencyCommand(ORGANIZATION,
                new IdempotencyKeyValue(UUID.randomUUID()), "sales.close-day", "2026-12-09");
        AtomicInteger runs = new AtomicInteger();

        for (int attempt = 0; attempt < 2; attempt++) {
            StepVerifier.create(applyIdempotencyUseCase.execute(command, String.class,
                            () -> Mono.<String>fromRunnable(runs::incrementAndGet)))
                    .expectComplete()
                    .verify(TIMEOUT);
        }

        assertThat(runs).hasValue(1);
        assertThat(keys()).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: different keys are different attempts and save one sale each")
    void differentKeysSaveTwoSales() {
        created(send(UUID.randomUUID(), SALE));
        created(send(UUID.randomUUID(), SALE));

        assertThat(count("sale")).isEqualTo(2);
    }

    @Test
    @DisplayName("NFR-DATA-003: the same key in another organization is another attempt")
    void keysAreUniquePerOrganization() {
        IdempotencyKeyValue key = new IdempotencyKeyValue(UUID.randomUUID());

        StepVerifier.create(registerSaleUseCase.execute(command(ORGANIZATION, key, "12500.00"))
                        .zipWith(registerSaleUseCase.execute(command(OTHER_ORGANIZATION, key, "12500.00"))))
                .assertNext(both -> assertThat(both.getT1().number()).isNotEqualTo(both.getT2().number()))
                .expectComplete()
                .verify(TIMEOUT);

        assertThat(count("sale")).isEqualTo(2);
        assertThat(keys()).isEqualTo(2);
    }

    @Test
    @DisplayName("NFR-DATA-003: a request without the header Idempotency-Key is rejected with 400 and saves nothing")
    void missingKeyIsRejected() {
        client.post().uri(SALES)
                .header(SalesHandler.ORGANIZATION_HEADER, ORGANIZATION.toString())
                .header("Content-Type", "application/json")
                .bodyValue(SALE)
                .exchange()
                .expectStatus().isBadRequest();

        assertThat(count("sale")).isZero();
    }

    @Test
    @DisplayName("NFR-DATA-003: a key that is not a UUID is rejected with 400 and saves nothing")
    void invalidKeyIsRejected() {
        client.post().uri(SALES)
                .header(IdempotencyKeyValue.HEADER, "not-a-uuid")
                .header(SalesHandler.ORGANIZATION_HEADER, ORGANIZATION.toString())
                .header("Content-Type", "application/json")
                .bodyValue(SALE)
                .exchange()
                .expectStatus().isBadRequest();

        assertThat(count("sale")).isZero();
    }

    private EntityExchangeResult<String> send(UUID key, String body) {
        return client.post().uri(SALES)
                .header(IdempotencyKeyValue.HEADER, key.toString())
                .header(SalesHandler.ORGANIZATION_HEADER, ORGANIZATION.toString())
                .header("Content-Type", "application/json")
                .bodyValue(body)
                .exchange()
                .expectBody(String.class)
                .returnResult();
    }

    private static String created(EntityExchangeResult<String> result) {
        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        return result.getResponseBody();
    }

    private static RegisterSaleCommand command(UUID organization, IdempotencyKeyValue key, String amount) {
        return new RegisterSaleCommand(organization, key, "Ana", new BigDecimal(amount));
    }

    /**
     * Waits until the second request is waiting for the lock that the first one holds on the key.
     */
    private void waitUntilKeyInsertIsBlocked() throws InterruptedException {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Long blocked = database.sql("SELECT count(*) AS blocked FROM pg_stat_activity"
                            + " WHERE wait_event_type = 'Lock'"
                            + " AND query LIKE 'INSERT INTO idempotency.idempotency_record%'")
                    .map((row, metadata) -> row.get("blocked", Long.class))
                    .one()
                    .block(TIMEOUT);
            if (blocked != null && blocked == 1) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("The second request never waited for the key of the first one");
    }

    private long count(String table) {
        return database.sql("SELECT count(*) AS total FROM " + IdempotencyFixtureConfiguration.SCHEMA + "." + table)
                .map((row, metadata) -> row.get("total", Long.class))
                .one()
                .block(TIMEOUT);
    }

    private long keys() {
        return database.sql("SELECT count(*) AS total FROM idempotency.idempotency_record")
                .map((row, metadata) -> row.get("total", Long.class))
                .one()
                .block(TIMEOUT);
    }

    private void run(String sql) {
        database.sql(sql).then().block(TIMEOUT);
    }
}
