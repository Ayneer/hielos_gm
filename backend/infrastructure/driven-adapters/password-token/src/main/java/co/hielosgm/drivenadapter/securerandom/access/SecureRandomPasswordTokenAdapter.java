package co.hielosgm.drivenadapter.securerandom.access;

import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * FR-ACC-009: makes the token of a password link with 256 bits of {@link SecureRandom}, in URL-safe
 * Base64 without padding, and its SHA-256 hash in hexadecimal (ADR-006).
 *
 * <p>A random token of 256 bits cannot be guessed, so a fast hash is enough to store it; a slow hash
 * such as Argon2 is for passwords, which people choose. {@code SecureRandom} reads the system random
 * source, so the token is made on the boundedElastic scheduler, never on the event loop.
 */
@Component
public class SecureRandomPasswordTokenAdapter implements PasswordTokenService {

    /** Random bytes of each token: 256 bits. */
    static final int TOKEN_BYTES = 32;

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final SecureRandom random = new SecureRandom();

    @Override
    public Mono<PasswordLinkTokenValue> generate() {
        return Mono.fromCallable(this::newToken).subscribeOn(Schedulers.boundedElastic());
    }

    private PasswordLinkTokenValue newToken() throws NoSuchAlgorithmException {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String value = ENCODER.encodeToString(bytes);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
        return PasswordLinkTokenValue.of(value, HexFormat.of().formatHex(digest));
    }
}
