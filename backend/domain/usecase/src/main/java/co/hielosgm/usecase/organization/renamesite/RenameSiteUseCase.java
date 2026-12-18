package co.hielosgm.usecase.organization.renamesite;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: only the administrator edits sites; today the name is what can change.
 *
 * <p>First it checks the permission, then the name. A site that does not exist or is of another
 * organization is not found. In one transaction it saves the name only if the site is still in the
 * version that the user read (ADR-001, section 4), raises the version and records the audit event
 * with the previous and the new name. The same name changes nothing and records nothing.
 */
@Transactional
public class RenameSiteUseCase {

    /** FR-ORG-003: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String AUDIT_ACTION = "organization.rename-site";
    static final String AUDIT_ENTITY = "site";
    static final String NAME = "name";

    private final SiteRepository sitesRepository;
    private final RecordAuditUseCase recordAuditUseCase;

    public RenameSiteUseCase(SiteRepository sitesRepository, RecordAuditUseCase recordAuditUseCase) {
        this.sitesRepository = sitesRepository;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Saves the new name of the site.
     *
     * @return the site as it was saved; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code SiteNameInvalidException} or {@code SiteNameTakenException} for a wrong
     *     name, {@code SiteNotFoundException} for a site outside the organization, or
     *     {@code OptimisticLockingFailureException} if someone changed the site since it was read
     */
    public Mono<Site> execute(RenameSiteCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            SiteNameValue name = new SiteNameValue(command.name());
            return sitesRepository.findInOrganization(requester.organizationId(), command.siteId())
                    .switchIfEmpty(Mono.error(() -> new SiteNotFoundException(command.siteId())))
                    .flatMap(site -> site.name().equals(name)
                            ? Mono.just(site)
                            : rename(requester, site, name, command.version()));
        });
    }

    private Mono<Site> rename(RequesterValue requester, Site site, SiteNameValue name, long readVersion) {
        return sitesRepository.update(site.rename(name, readVersion))
                .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forChangedRecord(AUDIT_ENTITY,
                        saved.id().toString(), AUDIT_ACTION, Map.of(NAME, site.name().value()),
                        Map.of(NAME, saved.name().value()), requester.userId()))
                        .thenReturn(saved));
    }
}
