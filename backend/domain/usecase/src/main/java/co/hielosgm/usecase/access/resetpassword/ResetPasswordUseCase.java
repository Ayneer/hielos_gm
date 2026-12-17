package co.hielosgm.usecase.access.resetpassword;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.exception.PasswordLinkInvalidException;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.SessionRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.PasswordHasherService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.NewPasswordValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: a user creates or resets the password with a link sent by email
 * (FR-ACC-009 or the
 * recovery).
 *
 * <p>
 * The link serves once and only within 30 minutes. In one transaction it marks
 * the link as used,
 * saves only the hash of the password, activates the user, revokes the other
 * unused links of the user
 * and, when the state changed, records the audit event. FR-ACC-003: in the same
 * transaction it closes
 * every open session of the user, so whoever used the old password is left out.
 * A link that does not
 * exist, was used or expired, or a password that breaks the rules, changes
 * nothing.
 */
@Transactional
public class ResetPasswordUseCase {

    private static final String AUDIT_ENTITY = "user";
    private static final String AUDIT_ACTION = "access.reset-password";
    private static final String STATUS = "status";

    private final PasswordTokenService tokensService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository usersRepository;
    private final SessionRepository sessionsRepository;
    private final PasswordHasherService passwordHasherService;
    private final RecordAuditUseCase recordAuditUseCase;
    private final Clock clock;

    public ResetPasswordUseCase(PasswordTokenService tokensService,
            PasswordResetTokenRepository passwordResetTokenRepository, UserRepository usersRepository,
            SessionRepository sessionsRepository, PasswordHasherService passwordHasherService,
            RecordAuditUseCase recordAuditUseCase, Clock clock) {
        this.tokensService = tokensService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.usersRepository = usersRepository;
        this.sessionsRepository = sessionsRepository;
        this.passwordHasherService = passwordHasherService;
        this.recordAuditUseCase = recordAuditUseCase;
        this.clock = clock;
    }

    /**
     * Sets the password of the user of the link.
     *
     * @param command the token of the link and the typed password
     * @return completes when the password is saved; fails with
     *         {@link co.hielosgm.model.access.exception.PasswordLinkInvalidException},
     *         {@link co.hielosgm.model.access.exception.PasswordLinkExpiredException}
     *         or
     *         {@link co.hielosgm.model.access.exception.PasswordTooWeakException},
     *         without changes
     */
    public Mono<Void> execute(ResetPasswordCommand command) {
        Instant now = Instant.now(clock);
        return tokensService.hashReceivedToken(command.token())
                .flatMap(receivedToken -> passwordResetTokenRepository.findByTokenHash(receivedToken.hash()))
                .switchIfEmpty(Mono.error(PasswordLinkInvalidException::new))
                .map(link -> link.markUsedIfStillValid(now))
                .flatMap(link -> markLinkUsedAndSavePassword(link, NewPasswordValue.of(command.password()), now));
    }

    /**
     * Marks the link as used, before anyone else, and then saves the password of
     * its user.
     */
    private Mono<Void> markLinkUsedAndSavePassword(PasswordResetToken link, NewPasswordValue password, Instant now) {
        return passwordResetTokenRepository.markUsedIfUnused(link)
                .switchIfEmpty(Mono.error(PasswordLinkInvalidException::new))
                .then(usersRepository.findById(link.userId()))
                .flatMap(user -> passwordHasherService.hashPassword(password.password())
                        .map(user::activateWithPasswordHash)
                        .flatMap(updated -> usersRepository.updatePasswordHashAndStatus(updated)
                                .then(passwordResetTokenRepository.revokeUnusedTokensOfUser(updated.id(), now))
                                .then(sessionsRepository.revokeOpenSessionsOfUser(updated.id(), now))
                                .then(auditStatusChangeIfAny(user, updated))));
    }

    /**
     * Records the change of state of the user, only when there is one: the password
     * itself is never
     * audited.
     */
    private Mono<Void> auditStatusChangeIfAny(User before, User after) {
        return Mono.just(after)
                .filter(user -> user.status() != before.status())
                .flatMap(user -> recordAuditUseCase.execute(RecordAuditCommand.forChangedRecord(AUDIT_ENTITY,
                        user.id().toString(), AUDIT_ACTION, Map.of(STATUS, before.status().name()),
                        Map.of(STATUS, user.status().name()), user.id())));
    }
}
