package co.hielosgm.usecase.access.requestpasswordrecovery;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.value.PublicUrlValue;
import java.time.Clock;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-002: sends a new password link to a user who forgot the password, or whose first link
 * expired.
 *
 * <p>If the email belongs to a user, in one transaction it revokes the unused links of the user, stores
 * the new link (only the hash of its token) and last sends the email; if the email fails, the link is
 * not kept. If the email belongs to nobody, nothing happens, and the caller answers the same, so the
 * answer never tells which emails have an account.
 */
@Transactional
public class RequestPasswordRecoveryUseCase {

    private final UserRepository usersRepository;
    private final PasswordResetTokenRepository tokensRepository;
    private final PasswordTokenService tokensService;
    private final MailSenderService mailSenderService;
    private final PublicUrlValue publicUrlValue;
    private final Clock clock;

    public RequestPasswordRecoveryUseCase(UserRepository usersRepository, PasswordResetTokenRepository tokensRepository,
            PasswordTokenService tokensService, MailSenderService mailSenderService, PublicUrlValue publicUrlValue,
            Clock clock) {
        this.usersRepository = usersRepository;
        this.tokensRepository = tokensRepository;
        this.tokensService = tokensService;
        this.mailSenderService = mailSenderService;
        this.publicUrlValue = publicUrlValue;
        this.clock = clock;
    }

    /**
     * Sends a new link to the user of the email, if there is one.
     *
     * @param command the email address that asks for the link
     * @return completes the same whether the email has an account or not; fails if the email cannot be
     *     sent
     */
    public Mono<Void> execute(RequestPasswordRecoveryCommand command) {
        Instant now = Instant.now(clock);
        return usersRepository.findByEmail(command.email())
                .flatMap(user -> tokensRepository.revokeUnusedTokensOfUser(user.id(), now)
                        .then(tokensService.generateToken())
                        .flatMap(token -> tokensRepository.save(PasswordResetToken.issue(user.id(), token, now))
                                .then(mailSenderService.send(MailMessageValue.createPasswordRecovery(user.name(),
                                        user.email(), token.buildResetPasswordLink(publicUrlValue))))));
    }
}
