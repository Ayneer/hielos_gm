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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.test.StepVerifier;

/**
 * FR-ACC-009: the token of a link has 256 random bits, travels safely in a URL and is stored only by
 * its SHA-256 hash. FR-ACC-002: a token that comes back in a link is read with the same hash.
 */
class SecureRandomPasswordTokenAdapterTests {

    private final SecureRandomPasswordTokenAdapter adapter = new SecureRandomPasswordTokenAdapter();

    @Test
    @DisplayName("FR-ACC-009: the token has 256 random bits written in URL-safe Base64 without padding")
    void tokenHas256BitsInUrlSafeBase64() {
        PasswordLinkTokenValue token = adapter.generateToken().block();

        assertThat(token).isNotNull();
        assertThat(token.value()).hasSize(43).matches("[A-Za-z0-9_-]+");
        assertThat(Base64.getUrlDecoder().decode(token.value())).hasSize(SecureRandomPasswordTokenAdapter.TOKEN_BYTES)
                .hasSize(32);
    }

    @Test
    @DisplayName("FR-ACC-009: the hash is the SHA-256 of the token, in lower-case hexadecimal")
    void hashIsSha256OfTheToken() throws NoSuchAlgorithmException {
        PasswordLinkTokenValue token = adapter.generateToken().block();

        byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.value().getBytes(StandardCharsets.US_ASCII));
        assertThat(token.hash()).isEqualTo(HexFormat.of().formatHex(digest)).isNotEqualTo(token.value());
    }

    @Test
    @DisplayName("FR-ACC-009: every token is different")
    void everyTokenIsDifferent() {
        Set<String> values = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            values.add(adapter.generateToken().block().value());
        }

        assertThat(values).hasSize(100);
    }

    @Test
    @DisplayName("FR-ACC-009: the token is made off the event loop, on boundedElastic")
    void runsOnBoundedElastic() {
        StepVerifier.create(adapter.generateToken().map(token -> Thread.currentThread().getName()))
                .assertNext(thread -> assertThat(thread).startsWith("boundedElastic"))
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ACC-002: a token that arrives in a link is read with the same hash with which it was stored")
    void readKeepsTheHashOfTheToken() {
        PasswordLinkTokenValue generated = adapter.generateToken().block();

        StepVerifier.create(adapter.hashReceivedToken(generated.value()))
                .assertNext(read -> {
                    assertThat(read.value()).isEqualTo(generated.value());
                    assertThat(read.hash()).isEqualTo(generated.hash());
                })
                .verifyComplete();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"short", "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkX",
        "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXwZ", "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUk+w",
        "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUk w"})
    @DisplayName("FR-ACC-002: a text that cannot be a token of the application is read as nothing")
    void readRejectsMalformedToken(String text) {
        StepVerifier.create(adapter.hashReceivedToken(text)).verifyComplete();
    }

    @Test
    @DisplayName("FR-ACC-002: the token is read off the event loop, on boundedElastic")
    void readRunsOnBoundedElastic() {
        StepVerifier.create(adapter.hashReceivedToken("q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw")
                        .map(token -> Thread.currentThread().getName()))
                .assertNext(thread -> assertThat(thread).startsWith("boundedElastic"))
                .verifyComplete();
    }
}
