package co.hielosgm.drivenadapter.securerandom.access;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.value.SessionTokenValue;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ACC-001: the token of a session has 256 random bits, travels in a cookie and is stored only by its
 * SHA-256 hash (ADR-009).
 */
class SecureRandomSessionTokenAdapterTests {

    private final SecureRandomSessionTokenAdapter adapter = new SecureRandomSessionTokenAdapter();

    @Test
    @DisplayName("FR-ACC-001: the session token has 256 random bits written in URL-safe Base64 without padding")
    void tokenHas256BitsInUrlSafeBase64() {
        SessionTokenValue token = adapter.generateToken().block();

        assertThat(token).isNotNull();
        assertThat(token.value()).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(Base64.getUrlDecoder().decode(token.value()))
                .hasSize(SecureRandomSessionTokenAdapter.TOKEN_BYTES).hasSize(32);
    }

    @Test
    @DisplayName("FR-ACC-001: the hash is the SHA-256 of the session token, in lower-case hexadecimal")
    void hashIsSha256OfTheToken() throws NoSuchAlgorithmException {
        SessionTokenValue token = adapter.generateToken().block();

        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.value().getBytes(StandardCharsets.US_ASCII));
        assertThat(token.hash()).isEqualTo(HexFormat.of().formatHex(digest)).isNotEqualTo(token.value());
    }

    @Test
    @DisplayName("FR-ACC-001: every session token is different")
    void everyTokenIsDifferent() {
        Set<String> values = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            values.add(adapter.generateToken().block().value());
        }

        assertThat(values).hasSize(100);
    }

    @Test
    @DisplayName("FR-ACC-001: the session token is made off the event loop, on boundedElastic")
    void runsOnBoundedElastic() {
        StepVerifier.create(adapter.generateToken().map(token -> Thread.currentThread().getName()))
                .assertNext(thread -> assertThat(thread).startsWith("boundedElastic"))
                .verifyComplete();
    }
}
