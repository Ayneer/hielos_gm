package co.hielosgm.usecase.access.provisioninitialadministrator;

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
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.organization.createorganization.CreateOrganizationUseCase;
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

    private final UserRepository usersRepository;
    private final RoleRepository rolesRepository;
    private final PasswordResetTokenRepository tokensRepository;
    private final PasswordTokenService tokensService;
    private final MailSenderService mailSenderService;
    private final CreateOrganizationUseCase createOrganizationUseCase;
    private final RecordAuditUseCase recordAuditUseCase;
    private final Clock clock;

    public ProvisionInitialAdministratorUseCase(UserRepository usersRepository, RoleRepository rolesRepository,
            PasswordResetTokenRepository tokensRepository, PasswordTokenService tokensService,
            MailSenderService mailSenderService, CreateOrganizationUseCase createOrganizationUseCase,
            RecordAuditUseCase recordAuditUseCase, Clock clock) {
        this.usersRepository = usersRepository;
        this.rolesRepository = rolesRepository;
        this.tokensRepository = tokensRepository;
        this.tokensService = tokensService;
        this.mailSenderService = mailSenderService;
        this.createOrganizationUseCase = createOrganizationUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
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
        return usersRepository.existsAdministrator().flatMap(exists -> exists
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
        return createOrganizationUseCase.execute()
                .flatMap(organization -> usersRepository.create(
                        User.withoutPassword(organization.id(), name, email, now)))
                .flatMap(user -> rolesRepository.create(Role.administrator(user.organizationId()))
                        .flatMap(role -> rolesRepository.assignToOrganization(user.id(), role.id()))
                        .then(tokensService.generateToken())
                        .flatMap(token -> tokensRepository.save(PasswordResetToken.issue(user.id(), token, now))
                                .then(recordAuditUseCase.execute(RecordAuditCommand.forCreatedRecord(AUDIT_ENTITY,
                                        user.id().toString(), AUDIT_ACTION,
                                        Map.of("role", Role.ADMINISTRATOR, "status", user.status().name()),
                                        SystemActor.APPLICATION.id())))
                                .then(mailSenderService.send(MailMessageValue.createPasswordInvitation(user.name(),
                                        user.email(), token.buildCreatePasswordLink(publicUrl)))))
                        .thenReturn(ProvisionInitialAdministratorResult.provisioned(user.id())));
    }
}
