package co.hielosgm.usecase.access.findcurrentsession;

import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.exception.SessionInvalidException;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-003: finds the working session of a request by the token of its cookie (ADR-009).
 *
 * <p>The token is looked up by its SHA-256 hash. The session works only while it is open, before its 24
 * hours end, and while its user can still sign in. Without a cookie, with a text that is not a token or
 * with any session that does not work, it fails with the same {@link SessionInvalidException}. It only
 * reads; it never renews the session.
 */
@Transactional(readOnly = true)
public class FindCurrentSessionUseCase {

    private final SessionTokenService tokensService;
    private final SessionRepository sessionsRepository;
    private final UserRepository usersRepository;
    private final RoleRepository rolesRepository;
    private final Clock clock;

    public FindCurrentSessionUseCase(SessionTokenService tokensService, SessionRepository sessionsRepository,
            UserRepository usersRepository, RoleRepository rolesRepository, Clock clock) {
        this.tokensService = tokensService;
        this.sessionsRepository = sessionsRepository;
        this.usersRepository = usersRepository;
        this.rolesRepository = rolesRepository;
        this.clock = clock;
    }

    /**
     * Returns the user, the roles and the expiry of the session of the token.
     *
     * @param query the token of the cookie, or {@code null} without a cookie
     * @return the working session; fails with {@link SessionInvalidException} when there is none
     */
    public Mono<FindCurrentSessionResult> execute(FindCurrentSessionQuery query) {
        Instant now = Instant.now(clock);
        return tokensService.hashReceivedToken(query.token())
                .flatMap(token -> sessionsRepository.findByTokenHash(token.hash()))
                .filter(session -> session.isActiveAt(now))
                .flatMap(this::withUserAndRoles)
                .switchIfEmpty(Mono.error(SessionInvalidException::new));
    }

    /**
     * The session with its user, only if the user can still sign in, and the user's active roles.
     */
    private Mono<FindCurrentSessionResult> withUserAndRoles(Session session) {
        return usersRepository.findById(session.userId())
                .filter(User::canSignIn)
                .flatMap(user -> rolesRepository.findActiveAssignmentsOfUser(user.id())
                        .collectList()
                        .map(roles -> new FindCurrentSessionResult(user, roles, session.expiresAt())));
    }
}
