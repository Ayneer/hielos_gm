package co.hielosgm.drivenadapter.securerandom.access;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * FR-ACC-009: the token of a link has 256 random bits, travels safely in a URL and is stored only by
 * its SHA-256 hash.
 */
class SecureRandomPasswordTokenAdapterTests {

    private final SecureRandomPasswordTokenAdapter adapter = new SecureRandomPasswordTokenAdapter();

    @Test
    @DisplayName("FR-ACC-009: the token has 256 random bits written in URL-safe Base64 without padding")
    void tokenHas256BitsInUrlSafeBase64() {
        PasswordLinkTokenValue token = adapter.generate().block();

        assertThat(token).isNotNull();
        assertThat(token.value()).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(Base64.getUrlDecoder().decode(token.value())).hasSize(SecureRandomPasswordTokenAdapter.TOKEN_BYTES)
                .hasSize(32);
    }

    @Test
    @DisplayName("FR-ACC-009: the hash is the SHA-256 of the token, in lower-case hexadecimal")
    void hashIsSha256OfTheToken() throws NoSuchAlgorithmException {
        PasswordLinkTokenValue token = adapter.generate().block();

        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.value().getBytes(StandardCharsets.US_ASCII));
        assertThat(token.hash()).isEqualTo(HexFormat.of().formatHex(digest)).isNotEqualTo(token.value());
    }

    @Test
    @DisplayName("FR-ACC-009: every token is different")
    void everyTokenIsDifferent() {
        Set<String> values = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            values.add(adapter.generate().block().value());
        }

        assertThat(values).hasSize(100);
    }

    @Test
    @DisplayName("FR-ACC-009: the token is made off the event loop, on boundedElastic")
    void runsOnBoundedElastic() {
        StepVerifier.create(adapter.generate().map(token -> Thread.currentThread().getName()))
                .assertNext(thread -> assertThat(thread).startsWith("boundedElastic"))
                .verifyComplete();
    }
}
