package co.hielosgm.usecase.organization.listsites;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

/**
 * FR-ORG-003: the administrator reads the sites of the organization, ordered by name, to manage them.
 * Any other role is denied; the sites that each user sees arrive with FR-ORG-002 and FR-ACC-007.
 */
@Transactional(readOnly = true)
public class ListSitesUseCase {

    /** FR-ORG-003: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final SiteRepository sitesRepository;

    public ListSitesUseCase(SiteRepository sitesRepository) {
        this.sitesRepository = sitesRepository;
    }

    /**
     * Returns the sites of the organization of the requester.
     *
     * @return the sites ordered by name; {@code AccessDeniedException} if the requester is not the
     *     administrator
     */
    public Flux<Site> execute(ListSitesQuery query) {
        return Flux.defer(() -> sitesRepository.findByOrganization(
                query.requester().requireOrganizationRole(REQUIRED_ROLE).organizationId()));
    }
}
