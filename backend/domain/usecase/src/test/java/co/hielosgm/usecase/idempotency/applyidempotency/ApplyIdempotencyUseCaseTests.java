package co.hielosgm.usecase.idempotency.applyidempotency;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.idempotency.value.IdempotencyKeyValue;
import co.hielosgm.model.idempotency.exception.IdempotencyKeyReusedException;
import co.hielosgm.model.idempotency.entity.IdempotencyRecord;
import co.hielosgm.model.idempotency.value.StoredOutcomeValue;
import co.hielosgm.model.idempotency.gateways.repository.IdempotencyRecordRepository;
import co.hielosgm.model.idempotency.gateways.service.RequestFingerprintService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * NFR-DATA-003: the use case runs an operation once per key and answers every retry with the
 * original result. Tested with doubles of its gateways, without database.
 */
class ApplyIdempotencyUseCaseTests {

    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final IdempotencyKeyValue KEY =
            new IdempotencyKeyValue(UUID.fromString("7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73"));
    private static final String OPERATION = "sales.register-sale";

    private final InMemoryRecords records = new InMemoryRecords();
    private final ApplyIdempotencyUseCase useCase = new ApplyIdempotencyUseCase(records, Object::toString);
    private final AtomicInteger runs = new AtomicInteger();

    @Test
    @DisplayName("NFR-DATA-003: the first request with a key runs the operation and saves its result")
    void firstRequestRunsAndSaves() {
        StepVerifier.create(useCase.execute(command("sale A"), String.class, () -> sale("OP-000001")))
                .expectNext("OP-000001")
                .verifyComplete();

        assertThat(runs).hasValue(1);
        assertThat(records.results).containsExactly(Optional.of("OP-000001"));
    }

    @Test
    @DisplayName("NFR-DATA-003: a retry with the same key and data returns the original result without running again")
    void retryReturnsOriginalResult() {
        useCase.execute(command("sale A"), String.class, () -> sale("OP-000001")).block();

        StepVerifier.create(useCase.execute(command("sale A"), String.class, () -> sale("OP-000002")))
                .expectNext("OP-000001")
                .verifyComplete();

        assertThat(runs).hasValue(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: an operation that returns nothing is saved as empty and its retry returns nothing")
    void emptyResultIsReplayedAsEmpty() {
        StepVerifier.create(useCase.execute(command("sale A"), String.class, this::nothing)).verifyComplete();

        StepVerifier.create(useCase.execute(command("sale A"), String.class, () -> sale("OP-000002")))
                .verifyComplete();

        assertThat(runs).hasValue(1);
        assertThat(records.results).containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("NFR-DATA-003: the same key with different data is rejected and the operation does not run")
    void sameKeyDifferentDataIsRejected() {
        useCase.execute(command("sale A"), String.class, () -> sale("OP-000001")).block();

        StepVerifier.create(useCase.execute(command("sale B"), String.class, () -> sale("OP-000002")))
                .expectError(IdempotencyKeyReusedException.class)
                .verify();

        assertThat(runs).hasValue(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: the same key in a different operation is rejected and the operation does not run")
    void sameKeyDifferentOperationIsRejected() {
        useCase.execute(command("sale A"), String.class, () -> sale("OP-000001")).block();
        ApplyIdempotencyCommand payment = new ApplyIdempotencyCommand(ORGANIZATION, KEY, "finance.register-payment",
                "sale A");

        StepVerifier.create(useCase.execute(payment, String.class, () -> sale("PAY-1")))
                .expectError(IdempotencyKeyReusedException.class)
                .verify();

        assertThat(runs).hasValue(1);
    }

    @Test
    @DisplayName("NFR-DATA-003: a failed operation saves no result and passes its error on")
    void failedOperationSavesNoResult() {
        StepVerifier.create(useCase.execute(command("sale A"), String.class,
                        () -> Mono.error(new IllegalStateException("no stock"))))
                .expectErrorMessage("no stock")
                .verify();

        assertThat(records.results).isEmpty();
    }

    @Test
    @DisplayName("NFR-DATA-003: the operation does not start until the key is claimed")
    void operationIsLazy() {
        useCase.execute(command("sale A"), String.class, () -> sale("OP-000001"));

        assertThat(runs).hasValue(0);
    }

    @Test
    @DisplayName("NFR-DATA-003: a key that was claimed but cannot be read is reported as an error")
    void claimedKeyWithoutRecordIsAnError() {
        IdempotencyRecordRepository lostRepository = new InMemoryRecords() {
            @Override
            public Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record) {
                return Mono.just(false);
            }
        };
        RequestFingerprintService fingerprintsService = Object::toString;

        StepVerifier.create(new ApplyIdempotencyUseCase(lostRepository, fingerprintsService)
                        .execute(command("sale A"), String.class, () -> sale("OP-000001")))
                .expectError(IllegalStateException.class)
                .verify();

        assertThat(runs).hasValue(0);
    }

    private static ApplyIdempotencyCommand command(String request) {
        return new ApplyIdempotencyCommand(ORGANIZATION, KEY, OPERATION, request);
    }

    private Mono<String> sale(String number) {
        return Mono.fromSupplier(() -> {
            runs.incrementAndGet();
            return number;
        });
    }

    private Mono<String> nothing() {
        return Mono.fromRunnable(runs::incrementAndGet);
    }

    /**
     * Keys and results kept in memory, like the table: one row per organization and key.
     */
    private static class InMemoryRecords implements IdempotencyRecordRepository {

        private final Map<List<Object>, IdempotencyRecord> claimed = new HashMap<>();
        private final Map<List<Object>, Optional<Object>> stored = new HashMap<>();
        private final List<Optional<Object>> results = new ArrayList<>();

        @Override
        public Mono<Boolean> saveKeyIfAbsent(IdempotencyRecord record) {
            return Mono.fromSupplier(() -> claimed.putIfAbsent(id(record), record) == null);
        }

        @Override
        public Mono<Void> saveResult(IdempotencyRecord record, Object result) {
            return Mono.fromRunnable(() -> {
                stored.put(id(record), Optional.ofNullable(result));
                results.add(Optional.ofNullable(result));
            });
        }

        @Override
        public <T> Mono<StoredOutcomeValue<T>> findStoredOutcome(IdempotencyRecord record, Class<T> resultType) {
            return Mono.justOrEmpty(claimed.get(id(record)))
                    .map(saved -> new StoredOutcomeValue<>(saved, stored.get(id(record)).map(resultType::cast)));
        }

        private static List<Object> id(IdempotencyRecord record) {
            return List.of(record.organizationId(), record.key());
        }
    }
}
