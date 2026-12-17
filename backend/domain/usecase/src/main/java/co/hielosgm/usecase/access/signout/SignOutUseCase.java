package co.hielosgm.usecase.access.signout;

import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-003: a user closes the session; from then on its token no longer works (ADR-009).
 *
 * <p>It fills {@code revokedAt} of the session of the token, only if it is still open. Without a cookie,
 * with a text that is not a token, or with a session already closed, expired or unknown there is
 * nothing to close, and it still ends well: signing out never fails and tells nothing. It is not
 * audited, as the sign-in is not.
 */
@Transactional
public class SignOutUseCase {

    private final SessionTokenService tokensService;
    private final SessionRepository sessionsRepository;
    private final Clock clock;

    public SignOutUseCase(SessionTokenService tokensService, SessionRepository sessionsRepository, Clock clock) {
        this.tokensService = tokensService;
        this.sessionsRepository = sessionsRepository;
        this.clock = clock;
    }

    /**
     * Closes the session of the token, if it is open.
     *
     * @param command the token of the cookie, or {@code null} without a cookie
     * @return completes when the session is closed or there was nothing to close
     */
    public Mono<Void> execute(SignOutCommand command) {
        Instant now = Instant.now(clock);
        return tokensService.hashReceivedToken(command.token())
                .flatMap(token -> sessionsRepository.revokeIfOpen(token.hash(), now));
    }
}
