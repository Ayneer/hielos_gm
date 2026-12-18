package co.hielosgm.usecase.access.provisioninitialadministrator;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.shared.enums.RoleScope;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.value.PasswordLinkTokenValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.organization.entity.Organization;
import co.hielosgm.model.shared.enums.SystemActor;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.organization.createorganization.CreateOrganizationUseCase;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ACC-009: a new installation gets an administrator with name and email, without a password, and
 * a link to create it is sent to that email. Tested with doubles of the gateways, without database.
 */
class ProvisionInitialAdministratorUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-15T15:00:00Z");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ROLE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final String TOKEN = "q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw";
    private static final String HASH = "b".repeat(64);
    private static final String PUBLIC_URL = "https://app.hielosgm.co";

    private final List<String> steps = new ArrayList<>();
    private final List<User> users = new ArrayList<>();
    private final List<Role> roles = new ArrayList<>();
    private final List<PasswordResetToken> links = new ArrayList<>();
    private final List<AuditEntry> events = new ArrayList<>();
    private final List<MailMessageValue> mails = new ArrayList<>();
    private boolean administratorExists;
    private RuntimeException mailFailure;

    private final UserRepository usersRepository = new UserRepository() {
        @Override
        public Mono<Boolean> existsAdministrator() {
            return Mono.fromSupplier(() -> administratorExists);
        }

        @Override
        public Mono<User> create(User user) {
            return Mono.fromSupplier(() -> {
                steps.add("user");
                users.add(user);
                return new User(USER, user.organizationId(), user.name(), user.email(), user.passwordHash(),
                        user.status(), user.createdAt());
            });
        }

        @Override
        public Mono<User> findByEmail(EmailAddressValue email) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }

        @Override
        public Mono<User> findById(UUID id) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }

        @Override
        public Mono<Void> updatePasswordHashAndStatus(User user) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }
    };

    private final RoleRepository rolesRepository = new RoleRepository() {
        @Override
        public Mono<Role> create(Role role) {
            return Mono.fromSupplier(() -> {
                steps.add("role");
                roles.add(role);
                return new Role(ROLE, role.organizationId(), role.name(), role.scope());
            });
        }

        @Override
        public Mono<Void> assignToOrganization(UUID userId, UUID roleId) {
            return Mono.fromRunnable(() -> steps.add("assign " + userId + " " + roleId));
        }

        @Override
        public Flux<RoleAssignmentValue> findActiveAssignmentsOfUser(UUID userId) {
            return Flux.error(new UnsupportedOperationException("not used to provision the administrator"));
        }
    };

    private final PasswordResetTokenRepository tokensRepository = new PasswordResetTokenRepository() {
        @Override
        public Mono<Void> save(PasswordResetToken link) {
            return Mono.fromRunnable(() -> {
                steps.add("link");
                links.add(link);
            });
        }

        @Override
        public Mono<PasswordResetToken> findByTokenHash(String tokenHash) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }

        @Override
        public Mono<PasswordResetToken> markUsedIfUnused(PasswordResetToken used) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }

        @Override
        public Mono<Void> revokeUnusedTokensOfUser(UUID userId, Instant at) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }
    };

    private final PasswordTokenService tokensService = new PasswordTokenService() {
        @Override
        public Mono<PasswordLinkTokenValue> generateToken() {
            return Mono.fromSupplier(() -> PasswordLinkTokenValue.of(TOKEN, HASH));
        }

        @Override
        public Mono<PasswordLinkTokenValue> hashReceivedToken(String token) {
            return Mono.error(new UnsupportedOperationException("not used to provision"));
        }
    };
    private final MailSenderService mailSenderService = message -> Mono.defer(() -> {
        steps.add("mail");
        return mailFailure == null ? Mono.fromRunnable(() -> mails.add(message)) : Mono.error(mailFailure);
    });

    private final ProvisionInitialAdministratorUseCase useCase = new ProvisionInitialAdministratorUseCase(
            usersRepository, rolesRepository, tokensRepository, tokensService, mailSenderService,
            new CreateOrganizationUseCase(() -> Mono.fromSupplier(() -> {
                steps.add("organization");
                return new Organization(ORGANIZATION, null);
            })),
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> {
                steps.add("audit");
                events.add(entry);
            }), Clock.fixed(NOW, ZoneOffset.UTC)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("FR-ACC-009: a new installation creates the administrator with name and email, without password")
    void newInstallationCreatesAdministrator() {
        StepVerifier.create(useCase.execute(command(" Ana Gómez ", " Admin@HielosGM.co ")))
                .expectNext(ProvisionInitialAdministratorResult.provisioned(USER))
                .verifyComplete();

        assertThat(users).singleElement().satisfies(user -> {
            assertThat(user.organizationId()).isEqualTo(ORGANIZATION);
            assertThat(user.name().value()).isEqualTo("Ana Gómez");
            assertThat(user.email().value()).isEqualTo("admin@hielosgm.co");
            assertThat(user.passwordHash()).isNull();
            assertThat(user.status()).isEqualTo(UserStatus.PENDING_PASSWORD);
            assertThat(user.canSignIn()).isFalse();
            assertThat(user.createdAt()).isEqualTo(NOW);
        });
    }

    @Test
    @DisplayName("FR-ACC-009: the administrator gets the role ADMINISTRATOR for the whole organization")
    void administratorGetsTheRole() {
        useCase.execute(command("Ana", "admin@hielosgm.co")).block();

        assertThat(roles).singleElement().satisfies(role -> {
            assertThat(role.organizationId()).isEqualTo(ORGANIZATION);
            assertThat(role.name()).isEqualTo(Role.ADMINISTRATOR);
            assertThat(role.scope()).isEqualTo(RoleScope.ORGANIZATION);
        });
        assertThat(steps).contains("assign " + USER + " " + ROLE);
    }

    @Test
    @DisplayName("FR-ACC-009: a link to create the password is stored by its hash and expires in 30 minutes")
    void linkIsStoredByItsHash() {
        useCase.execute(command("Ana", "admin@hielosgm.co")).block();

        assertThat(links).singleElement().satisfies(link -> {
            assertThat(link.userId()).isEqualTo(USER);
            assertThat(link.tokenHash()).isEqualTo(HASH).isNotEqualTo(TOKEN);
            assertThat(link.expiresAt()).isEqualTo(NOW.plus(PasswordResetToken.VALIDITY));
            assertThat(link.usedAt()).isNull();
        });
    }

    @Test
    @DisplayName("FR-ACC-009: the link is sent to the email of the administrator, in Spanish")
    void linkIsSentByEmail() {
        useCase.execute(command("Ana Gómez", "admin@hielosgm.co")).block();

        assertThat(mails).singleElement().satisfies(mail -> {
            assertThat(mail.to().value()).isEqualTo("admin@hielosgm.co");
            assertThat(mail.subject()).isEqualTo("Crea tu contraseña de Hielos G&M");
            assertThat(mail.body()).contains("Hola, Ana Gómez")
                    .contains(PUBLIC_URL + "/auth/create-password?token=" + TOKEN)
                    .contains("30 minutos")
                    .doesNotContain(HASH);
        });
    }

    @Test
    @DisplayName("FR-ACC-009: a final slash of the public address does not double the slash of the link")
    void publicUrlWithFinalSlash() {
        useCase.execute(new ProvisionInitialAdministratorCommand("Ana", "admin@hielosgm.co", PUBLIC_URL + "/"))
                .block();

        assertThat(mails.getFirst().body()).contains(PUBLIC_URL + "/auth/create-password?token=");
    }

    @Test
    @DisplayName("FR-ACC-009: the provisioning is audited by the system actor, without the email or the token")
    void provisioningIsAudited() {
        useCase.execute(command("Ana", "admin@hielosgm.co")).block();

        assertThat(events).singleElement().satisfies(event -> {
            assertThat(event.entityType()).isEqualTo("user");
            assertThat(event.entityId()).isEqualTo(USER.toString());
            assertThat(event.action()).isEqualTo("access.provision-initial-administrator");
            assertThat(event.previousValue()).isEmpty();
            assertThat(event.newValue()).isEqualTo(Map.of("role", "ADMINISTRATOR", "status", "PENDING_PASSWORD"));
            assertThat(event.createdBy()).isEqualTo(SystemActor.APPLICATION.id());
            assertThat(event.createdAt()).isEqualTo(NOW);
            assertThat(event.reason()).isNull();
        });
    }

    @Test
    @DisplayName("FR-ACC-009: the email is sent last, after everything else is written")
    void emailIsSentLast() {
        useCase.execute(command("Ana", "admin@hielosgm.co")).block();

        assertThat(steps).containsExactly("organization", "user", "role", "assign " + USER + " " + ROLE, "link",
                "audit", "mail");
    }

    @Test
    @DisplayName("FR-ACC-009: an installation that already has an administrator is left as it is")
    void existingAdministratorIsKept() {
        administratorExists = true;

        StepVerifier.create(useCase.execute(command(null, null)))
                .expectNext(ProvisionInitialAdministratorResult.alreadyProvisioned())
                .verifyComplete();

        assertThat(steps).isEmpty();
        assertThat(mails).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-009: a failed email fails the provisioning, so its transaction is undone")
    void failedEmailFailsProvisioning() {
        mailFailure = new IllegalStateException("mail server down");

        StepVerifier.create(useCase.execute(command("Ana", "admin@hielosgm.co")))
                .expectErrorMessage("mail server down")
                .verify();
    }

    @ParameterizedTest(name = "FR-ACC-009: name \"{0}\" is rejected")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("FR-ACC-009: a new installation without the name of the administrator is rejected")
    void rejectsMissingName(String name) {
        StepVerifier.create(useCase.execute(command(name, "admin@hielosgm.co")))
                .expectError(IllegalArgumentException.class)
                .verify();

        assertThat(steps).isEmpty();
    }

    @ParameterizedTest(name = "FR-ACC-009: email \"{0}\" is rejected")
    @NullAndEmptySource
    @ValueSource(strings = {"admin", "admin@hielosgm"})
    @DisplayName("FR-ACC-009: a new installation without a valid email is rejected")
    void rejectsInvalidEmail(String email) {
        StepVerifier.create(useCase.execute(command("Ana", email)))
                .expectError(IllegalArgumentException.class)
                .verify();

        assertThat(steps).isEmpty();
    }

    @Test
    @DisplayName("FR-ACC-009: the public address of dev, http://localhost:4200, builds the link")
    void httpPublicUrlOfDev() {
        useCase.execute(new ProvisionInitialAdministratorCommand("Ana", "admin@hielosgm.co", "http://localhost:4200"))
                .block();

        assertThat(mails.getFirst().body()).contains("http://localhost:4200/auth/create-password?token=" + TOKEN);
    }

    @ParameterizedTest(name = "FR-ACC-009: public address \"{0}\" is rejected")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "app.hielosgm.co", "ftp://app.hielosgm.co", "https://", "https://app hielos",
        "https:///path", "https://app.hielosgm.co?x=1", "https://app.hielosgm.co#start"})
    @DisplayName("FR-ACC-009: a new installation without a valid public address for the link is rejected")
    void rejectsInvalidPublicUrl(String publicUrl) {
        StepVerifier.create(useCase.execute(new ProvisionInitialAdministratorCommand("Ana", "admin@hielosgm.co",
                        publicUrl)))
                .expectError(IllegalArgumentException.class)
                .verify();

        assertThat(steps).isEmpty();
    }

    private static ProvisionInitialAdministratorCommand command(String name, String email) {
        return new ProvisionInitialAdministratorCommand(name, email, PUBLIC_URL);
    }
}
