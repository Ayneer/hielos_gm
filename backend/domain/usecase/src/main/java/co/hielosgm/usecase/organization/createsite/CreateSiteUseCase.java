package co.hielosgm.usecase.organization.createsite;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: only the administrator creates sites.
 *
 * <p>First it checks the permission, then the name. In one transaction it claims the idempotency key,
 * saves the active site and records the audit event with the user of the session; a retry with the
 * same key gets the same site without creating another one (NFR-DATA-003). A name that the
 * organization already has, without regard to capital letters, saves nothing.
 */
@Transactional
public class CreateSiteUseCase {

    /** FR-ORG-003: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String OPERATION = "organization.create-site";
    static final String AUDIT_ENTITY = "site";
    static final String NAME = "name";

    private final SiteRepository sitesRepository;
    private final ApplyIdempotencyUseCase applyIdempotencyUseCase;
    private final RecordAuditUseCase recordAuditUseCase;

    public CreateSiteUseCase(SiteRepository sitesRepository, ApplyIdempotencyUseCase applyIdempotencyUseCase,
            RecordAuditUseCase recordAuditUseCase) {
        this.sitesRepository = sitesRepository;
        this.applyIdempotencyUseCase = applyIdempotencyUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Creates the site once per idempotency key.
     *
     * @return the site; {@code AccessDeniedException} if the requester is not the administrator,
     *     {@code SiteNameInvalidException} or {@code SiteNameTakenException} for a wrong name
     */
    public Mono<CreateSiteResult> execute(CreateSiteCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            SiteNameValue name = new SiteNameValue(command.name());
            ApplyIdempotencyCommand idempotency = new ApplyIdempotencyCommand(requester.organizationId(),
                    command.key(), OPERATION, Map.of(NAME, name.value()));
            return applyIdempotencyUseCase.execute(idempotency, CreateSiteResult.class,
                    () -> create(requester, name));
        });
    }

    private Mono<CreateSiteResult> create(RequesterValue requester, SiteNameValue name) {
        return sitesRepository.create(Site.create(requester.organizationId(), name))
                .flatMap(site -> recordAuditUseCase.execute(RecordAuditCommand.forCreatedRecord(AUDIT_ENTITY,
                        site.id().toString(), OPERATION, Map.of(NAME, site.name().value()), requester.userId()))
                        .thenReturn(CreateSiteResult.from(site)));
    }
}
