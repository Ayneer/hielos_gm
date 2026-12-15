package co.hielosgm.usecase.access;

import co.hielosgm.model.access.entity.PasswordResetToken;
import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.gateways.repository.PasswordResetTokenRepository;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.gateways.service.MailSenderService;
import co.hielosgm.model.access.gateways.service.PasswordTokenService;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.MailMessageValue;
import co.hielosgm.model.access.value.PersonNameValue;
import co.hielosgm.model.access.value.PublicUrlValue;
import co.hielosgm.model.shared.enums.SystemActor;
import co.hielosgm.usecase.audit.RecordAuditCommand;
import co.hielosgm.usecase.audit.RecordAuditUseCase;
import co.hielosgm.usecase.organization.CreateOrganizationUseCase;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: gives a new installation its administrator, who creates the password by a link sent to
 * the email.
 *
 * <p>If some user already has the role {@code ADMINISTRATOR}, nothing changes. Otherwise, in one
 * transaction, it creates the organization, the user without password, the role {@code ADMINISTRATOR}
 * for the whole organization and its assignment, the link (only the hash of its token is stored) and
 * the audit event, and last sends the email. If the email fails, everything is undone.
 */
@Transactional
public class ProvisionInitialAdministratorUseCase {

    private static final String AUDIT_ENTITY = "user";
    private static final String AUDIT_ACTION = "access.provision-initial-administrator";

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordResetTokenRepository links;
    private final PasswordTokenService tokens;
    private final MailSenderService mail;
    private final CreateOrganizationUseCase createOrganization;
    private final RecordAuditUseCase recordAudit;
    private final Clock clock;

    public ProvisionInitialAdministratorUseCase(UserRepository users, RoleRepository roles,
            PasswordResetTokenRepository links, PasswordTokenService tokens, MailSenderService mail,
            CreateOrganizationUseCase createOrganization, RecordAuditUseCase recordAudit, Clock clock) {
        this.users = users;
        this.roles = roles;
        this.links = links;
        this.tokens = tokens;
        this.mail = mail;
        this.createOrganization = createOrganization;
        this.recordAudit = recordAudit;
        this.clock = clock;
    }

    /**
     * Provisions the initial administrator, unless the installation already has one.
     *
     * @param command the name and email of the administrator and the public address of the application;
     *     only read when there is no administrator yet
     * @return what was done; fails with {@link IllegalArgumentException} when there is no administrator
     *     and the data are missing or invalid
     */
    public Mono<ProvisionInitialAdministratorResult> execute(ProvisionInitialAdministratorCommand command) {
        return users.existsAdministrator().flatMap(exists -> exists
                ? Mono.just(ProvisionInitialAdministratorResult.alreadyProvisioned())
                : Mono.defer(() -> provision(new PersonNameValue(command.name()),
                        new EmailAddressValue(command.email()), new PublicUrlValue(command.publicUrl()))));
    }

    /**
     * Writes everything in order and sends the email last; the data are already validated by their
     * value objects, before anything is written.
     */
    private Mono<ProvisionInitialAdministratorResult> provision(PersonNameValue name, EmailAddressValue email,
            PublicUrlValue publicUrl) {
        Instant now = Instant.now(clock);
        return createOrganization.execute()
                .flatMap(organization -> users.create(User.withoutPassword(organization.id(), name, email, now)))
                .flatMap(user -> roles.create(Role.administrator(user.organizationId()))
                        .flatMap(role -> roles.assignToOrganization(user.id(), role.id()))
                        .then(tokens.generate())
                        .flatMap(token -> links.save(PasswordResetToken.issue(user.id(), token, now))
                                .then(recordAudit.execute(RecordAuditCommand.creation(AUDIT_ENTITY,
                                        user.id().toString(), AUDIT_ACTION,
                                        Map.of("role", Role.ADMINISTRATOR, "status", user.status().name()),
                                        SystemActor.APPLICATION.id())))
                                .then(mail.send(MailMessageValue.createPasswordInvitation(user.name(), user.email(),
                                        token.createPasswordLink(publicUrl)))))
                        .thenReturn(ProvisionInitialAdministratorResult.provisioned(user.id())));
    }
}
