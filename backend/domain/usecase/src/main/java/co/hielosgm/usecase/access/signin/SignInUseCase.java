package co.hielosgm.usecase.access.signin;

import co.hielosgm.model.access.entity.Session;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.exception.InvalidCredentialsException;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.PasswordHasherService;
import co.hielosgm.model.access.gateways.service.SessionTokenService;
import co.hielosgm.model.access.value.NewPasswordValue;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-001: a user signs in with email and password and opens a session of 24 hours (ADR-009).
 *
 * <p>Only an active user whose password matches the stored Argon2id hash signs in. An email without
 * account, a wrong password or a user who cannot sign in are rejected with the same
 * {@link InvalidCredentialsException}, and the password is always checked against a hash, a fixed one
 * when there is no user or no password, so neither the answer nor its time tells which emails have an
 * account. A password longer than any stored one is rejected without hashing it. The session keeps
 * only the hash of its token; the sign-in is not audited, because it changes no record of the business.
 */
@Transactional
public class SignInUseCase {

    /**
     * Argon2id hash, with the parameters of ADR-003, of a fixed text; it is checked when there is no
     * user or no password, so that the rejection takes as long as a wrong password. It only equalizes
     * the time: even if a typed password matched it, there is no user to sign in, so the sign-in is
     * still rejected.
     */
    static final String UNKNOWN_USER_PASSWORD_HASH =
            "$argon2id$v=19$m=19456,t=2,p=1$B5UpVV34yv7mghDHpyTdLg$T0oxj2VUdkVLX896s0XoIb6X3rfqAjAVFhfcMTAnWCA";

    private final UserRepository usersRepository;
    private final RoleRepository rolesRepository;
    private final SessionRepository sessionsRepository;
    private final PasswordHasherService passwordHasherService;
    private final SessionTokenService tokensService;
    private final Clock clock;

    public SignInUseCase(UserRepository usersRepository, RoleRepository rolesRepository,
            SessionRepository sessionsRepository, PasswordHasherService passwordHasherService,
            SessionTokenService tokensService, Clock clock) {
        this.usersRepository = usersRepository;
        this.rolesRepository = rolesRepository;
        this.sessionsRepository = sessionsRepository;
        this.passwordHasherService = passwordHasherService;
        this.tokensService = tokensService;
        this.clock = clock;
    }

    /**
     * Checks the email and the password and opens a session for the user.
     *
     * @param command the typed email and password
     * @return the user, the user's roles and the new session; fails with
     *     {@link InvalidCredentialsException}, without a session, when the user cannot sign in
     */
    public Mono<SignInResult> execute(SignInCommand command) {
        if (command.password().value().length() > NewPasswordValue.MAX_LENGTH) {
            return Mono.error(InvalidCredentialsException::new);
        }
        return usersRepository.findByEmail(command.email())
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(user -> passwordHasherService.passwordMatchesHash(command.password(), hashToCheck(user))
                        .filter(Boolean.TRUE::equals)
                        .flatMap(matches -> Mono.justOrEmpty(user))
                        .filter(signingUser -> signingUser.canSignIn()))
                .switchIfEmpty(Mono.error(InvalidCredentialsException::new))
                .flatMap(this::openSession);
    }

    /**
     * The hash to check the password against: the one of the user, or the fixed one when there is no
     * user or no password.
     */
    private static String hashToCheck(Optional<User> user) {
        return user.map(User::passwordHash).orElse(UNKNOWN_USER_PASSWORD_HASH);
    }

    /**
     * Saves a new session with the hash of a new token, and returns it with the roles of the user.
     */
    private Mono<SignInResult> openSession(User user) {
        Instant now = Instant.now(clock);
        return tokensService.generateToken()
                .flatMap(token -> sessionsRepository.create(Session.openFor(user.id(), token, now))
                        .flatMap(session -> rolesRepository.findActiveAssignmentsOfUser(user.id())
                                .collectList()
                                .map(roles -> new SignInResult(user, roles, token, session.expiresAt()))));
    }
}
