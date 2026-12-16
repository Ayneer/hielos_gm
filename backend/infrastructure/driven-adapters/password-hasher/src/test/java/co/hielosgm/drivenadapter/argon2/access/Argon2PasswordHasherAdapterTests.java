package co.hielosgm.drivenadapter.argon2.access;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.value.RawPasswordValue;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

/**
 * NFR-SEC-001: passwords are stored as Argon2id hashes with the parameters of ADR-003.
 */
class Argon2PasswordHasherAdapterTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String SECRET = "S3cret-Value!";
    /** Argon2id, version 19, 19 MiB, 2 iterations, 1 thread, 16-byte salt and 32-byte hash in Base64. */
    private static final String ADR_003_FORMAT =
            "^\\$argon2id\\$v=19\\$m=19456,t=2,p=1\\$[A-Za-z0-9+/]{22}\\$[A-Za-z0-9+/]{43}$";

    private Argon2PasswordHasherAdapter adapter;

    @BeforeEach
    void createAdapter() {
        adapter = new Argon2PasswordHasherAdapter();
    }

    @Test
    @DisplayName("NFR-SEC-001: the hash is Argon2id with the parameters of ADR-003 and does not contain the password")
    void hashUsesAdrParameters() {
        String hash = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);

        assertThat(hash).matches(ADR_003_FORMAT).doesNotContain(SECRET);
    }

    @Test
    @DisplayName("NFR-SEC-001: the same password gives a different hash each time, because of the salt")
    void saltMakesEachHashDifferent() {
        String first = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);
        String second = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);

        assertThat(first).isNotEqualTo(second);
        assertThat(adapter.passwordMatchesHash(RawPasswordValue.of(SECRET), first).block(TIMEOUT)).isTrue();
        assertThat(adapter.passwordMatchesHash(RawPasswordValue.of(SECRET), second).block(TIMEOUT)).isTrue();
    }

    @Test
    @DisplayName("NFR-SEC-001: only the right password matches its hash")
    void onlyTheRightPasswordMatches() {
        String hash = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);

        assertThat(adapter.passwordMatchesHash(RawPasswordValue.of("S3cret-Value?"), hash).block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(RawPasswordValue.of("s3cret-value!"), hash).block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(RawPasswordValue.of(SECRET + " "), hash).block(TIMEOUT)).isFalse();
    }

    @Test
    @DisplayName("NFR-SEC-001: a missing, empty, damaged or non-Argon2 hash never matches")
    void invalidHashesNeverMatch() {
        String hash = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);
        String damaged = hash.substring(0, hash.length() - 4) + "AAAA";
        String bcrypt = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

        RawPasswordValue password = RawPasswordValue.of(SECRET);
        assertThat(adapter.passwordMatchesHash(password, null).block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(password, "").block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(password, damaged).block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(password, "$argon2id$not-a-hash").block(TIMEOUT)).isFalse();
        assertThat(adapter.passwordMatchesHash(password, bcrypt).block(TIMEOUT)).isFalse();
    }

    @Test
    @DisplayName("NFR-SEC-001: hashing or checking without a password is rejected")
    void missingPasswordIsRejected() {
        StepVerifier.create(adapter.hashPassword(null))
                .expectError(IllegalArgumentException.class)
                .verify(TIMEOUT);
        StepVerifier.create(adapter.passwordMatchesHash(null, "$argon2id$v=19$m=19456,t=2,p=1$AAAA$AAAA"))
                .expectError(IllegalArgumentException.class)
                .verify(TIMEOUT);
    }

    @Test
    @DisplayName("NFR-SEC-001: hashing runs off the event loop, so a non-blocking caller is not blocked")
    void hashingDoesNotBlockNonBlockingThreads() {
        Mono<Boolean> flow = Mono.defer(() -> adapter.hashPassword(RawPasswordValue.of(SECRET)))
                .flatMap(hash -> adapter.passwordMatchesHash(RawPasswordValue.of(SECRET), hash))
                .subscribeOn(Schedulers.parallel());

        StepVerifier.create(flow)
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    @DisplayName("NFR-SEC-001: hashing and checking a password take less than one second each, enough for a login")
    void hashingIsFastEnoughForALogin() {
        String warmUp = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);
        adapter.passwordMatchesHash(RawPasswordValue.of(SECRET), warmUp).block(TIMEOUT);

        long start = System.nanoTime();
        String hash = adapter.hashPassword(RawPasswordValue.of(SECRET)).block(TIMEOUT);
        Duration hashing = Duration.ofNanos(System.nanoTime() - start);
        start = System.nanoTime();
        adapter.passwordMatchesHash(RawPasswordValue.of(SECRET), hash).block(TIMEOUT);
        Duration checking = Duration.ofNanos(System.nanoTime() - start);

        assertThat(hashing).isLessThan(Duration.ofSeconds(1));
        assertThat(checking).isLessThan(Duration.ofSeconds(1));
    }
}
