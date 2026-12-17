package co.hielosgm.drivenadapter.securerandom.access;

import co.hielosgm.model.access.gateways.service.SessionTokenService;
import co.hielosgm.model.access.value.SessionTokenValue;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * FR-ACC-001: makes the token of a session with 256 bits of {@link SecureRandom}, in URL-safe Base64
 * without padding, and its SHA-256 hash in hexadecimal (ADR-009), like the tokens of the password
 * links. FR-ACC-003: reads the token that comes back in the cookie with the same hash.
 *
 * <p>A random token of 256 bits cannot be guessed, so a fast hash is enough to store it.
 * {@code SecureRandom} reads the system random source, so the token is made on the boundedElastic
 * scheduler, never on the event loop.
 */
@Component
public class SecureRandomSessionTokenAdapter implements SessionTokenService {

    /** Random bytes of each token: 256 bits. */
    static final int TOKEN_BYTES = 32;

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    /** Form of a token of this application: 43 characters of URL-safe Base64 without padding. */
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final SecureRandom random = new SecureRandom();

    @Override
    public Mono<SessionTokenValue> generateToken() {
        return Mono.fromCallable(this::generateRandomToken).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * FR-ACC-003: hashes the token that came back in the cookie, so that its session can be looked up by
     * the hash. A text without the form of a token is read as nothing, as a token without session.
     */
    @Override
    public Mono<SessionTokenValue> hashReceivedToken(String token) {
        return Mono.justOrEmpty(token)
                .filter(text -> FORMAT.matcher(text).matches())
                .flatMap(text -> Mono.fromCallable(() -> toTokenWithSha256Hash(text))
                        .subscribeOn(Schedulers.boundedElastic()));
    }

    private SessionTokenValue generateRandomToken() throws NoSuchAlgorithmException {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return toTokenWithSha256Hash(ENCODER.encodeToString(bytes));
    }

    private static SessionTokenValue toTokenWithSha256Hash(String value) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
        return SessionTokenValue.of(value, HexFormat.of().formatHex(digest));
    }
}
