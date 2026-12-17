package co.hielosgm.usecase.access.requestpasswordrecovery;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.access.value.PublicUrlValue;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-002: a user who forgot the password, or whose first link expired, asks for a new link by
 * email; the answer never tells whether the email has an account. Tested with doubles of the
 * gateways, without database.
 */
class RequestPasswordRecoveryUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "b".repeat(64);
    private static final String PUBLIC_URL = "https://app.hielosgm.co";
    private static final EmailAddressValue EMAIL = new EmailAddressValue("ana@hielosgm.co");

    private final List<String> steps = new ArrayList<>();
    private final List<PasswordResetToken> links = new ArrayList<>();
    private final List<MailMessageValue> mails = new ArrayList<>();
    private User stored;
    private RuntimeException mailFailure;

    private final UserRepository usersRepository = new UserRepository() {
        @Override
        public Mono<Boolean> existsAdministrator() {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }

        @Override
        public Mono<User> create(User user) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }

        @Override
        public Mono<User> findByEmail(EmailAddressValue email) {
            return Mono.justOrEmpty(stored).filter(user -> user.email().equals(email));
        }

        @Override
        public Mono<User> findById(UUID id) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }

        @Override
        public Mono<Void> updatePasswordHashAndStatus(User user) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }
    };

    private final PasswordResetTokenRepository tokensRepository = new PasswordResetTokenRepository() {
        @Override
        public Mono<Void> save(PasswordResetToken token) {
            return Mono.fromRunnable(() -> {
                steps.add("link");
                links.add(token);
            });
        }

        @Override
        public Mono<PasswordResetToken> findByTokenHash(String tokenHash) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }

        @Override
        public Mono<PasswordResetToken> markUsedIfUnused(PasswordResetToken used) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }

        @Override
        public Mono<Void> revokeUnusedTokensOfUser(UUID userId, Instant at) {
            return Mono.fromRunnable(() -> steps.add("revoke " + userId + " " + at));
        }
    };

    private final PasswordTokenService tokensService = new PasswordTokenService() {
        @Override
        public Mono<PasswordLinkTokenValue> generateToken() {
            return Mono.fromSupplier(() -> PasswordLinkTokenValue.of(TOKEN, HASH));
        }

        @Override
        public Mono<PasswordLinkTokenValue> hashReceivedToken(String token) {
            return Mono.error(new UnsupportedOperationException("not used to recover a password"));
        }
    };

    private final MailSenderService mailSenderService = message -> Mono.defer(() -> {
        steps.add("mail");
        return mailFailure == null ? Mono.fromRunnable(() -> mails.add(message)) : Mono.error(mailFailure);
    });

    private final RequestPasswordRecoveryUseCase useCase = new RequestPasswordRecoveryUseCase(usersRepository,
            tokensRepository, tokensService, mailSenderService, new PublicUrlValue(PUBLIC_URL + "/"),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-002: a user who asks for it gets a new link by email, stored by its hash for 30 minutes")
    void userGetsNewLink() {
        givenUser(UserStatus.ACTIVE);

        StepVerifier.create(useCase.execute(new RequestPasswordRecoveryCommand(EMAIL))).verifyComplete();

        assertThat(links).singleElement().satisfies(link -> {
            assertThat(link.userId()).isEqualTo(USER);
            assertThat(link.tokenHash()).isEqualTo(HASH).isNotEqualTo(TOKEN);
            assertThat(link.expiresAt()).isEqualTo(NOW.plus(PasswordResetToken.VALIDITY));
            assertThat(link.usedAt()).isNull();
        });
        assertThat(mails).singleElement().satisfies(mail -> {
            assertThat(mail.to()).isEqualTo(EMAIL);
            assertThat(mail.subject()).isEqualTo("Restablece tu contraseña de Hielos G&M");
            assertThat(mail.body()).contains("Hola, Ana Gómez")
                    .contains(PUBLIC_URL + "/auth/reset-password?token=" + TOKEN)
                    .doesNotContain(HASH);
        });
    }

    @Test
    @DisplayName("FR-ACC-002: the new link revokes the unused links before it is stored, and the email goes last")
    void newLinkRevokesOldOnes() {
        givenUser(UserStatus.ACTIVE);

        useCase.execute(new RequestPasswordRecoveryCommand(EMAIL)).block();

        assertThat(steps).containsExactly("revoke " + USER + " " + NOW, "link", "mail");
    }

    @Test
    @DisplayName("FR-ACC-002: a user who never created the password, as the initial administrator, gets a new link")
    void pendingUserGetsNewLink() {
        givenUser(UserStatus.PENDING_PASSWORD);

        StepVerifier.create(useCase.execute(new RequestPasswordRecoveryCommand(EMAIL))).verifyComplete();

        assertThat(links).hasSize(1);
        assertThat(mails).hasSize(1);
    }

    @Test
    @DisplayName("FR-ACC-002: an email without account ends the same way and sends nothing")
    void unknownEmailSendsNothing() {
        givenUser(UserStatus.ACTIVE);

        RequestPasswordRecoveryCommand unknown =
                new RequestPasswordRecoveryCommand(new EmailAddressValue("otro@hielosgm.co"));

        StepVerifier.create(useCase.execute(unknown)).verifyComplete();

        assertThat(steps).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-002: if the email fails, the request fails so the link is not kept")
    void failedEmailFails() {
        givenUser(UserStatus.ACTIVE);
        mailFailure = new IllegalStateException("mail server down");

        StepVerifier.create(useCase.execute(new RequestPasswordRecoveryCommand(EMAIL)))
                .verifyErrorMessage("mail server down");
    }

    private void givenUser(UserStatus status) {
        stored = new User(USER, ORGANIZATION, new PersonNameValue("Ana Gómez"), EMAIL,
                status == UserStatus.ACTIVE ? "$argon2id$v=19$m=19456,t=2,p=1$c2FsdA$aGFzaA" : null, status,
                NOW.minus(Duration.ofDays(1)));
    }
}
