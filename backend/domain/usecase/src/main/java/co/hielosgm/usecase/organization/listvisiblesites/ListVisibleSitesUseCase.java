package co.hielosgm.usecase.organization.listvisiblesites;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

/**
 * FR-ORG-002: the sites of the organization that the user sees (all of them are active until disabling
 * a site arrives), ordered by name, so that the
 * session tells the frontend which sites it may choose as active site (ADR-011). The administrator sees
 * all of them; a role of a site sees only that site. It needs no permission: each user only gets its own
 * sites.
 */
@Transactional(readOnly = true)
public class ListVisibleSitesUseCase {

    private final SiteRepository sitesRepository;

    public ListVisibleSitesUseCase(SiteRepository sitesRepository) {
        this.sitesRepository = sitesRepository;
    }

    /**
     * Returns the sites that the requester sees.
     */
    public Flux<Site> execute(ListVisibleSitesQuery query) {
        return Flux.defer(() -> sitesRepository.findByOrganization(query.requester().organizationId())
                .filter(site -> query.requester().canSee(site.id())));
    }
}
