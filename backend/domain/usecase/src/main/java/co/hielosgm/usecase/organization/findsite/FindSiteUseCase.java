package co.hielosgm.usecase.organization.findsite;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.shared.exception.ActiveSiteRequiredException;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: finds the site that a request on the records of a site names in {@code X-Site-Id}, the
 * active site of ADR-011, and checks that the requester may work in it. Every use case
 * with records by site calls it first, from this module or from another one, and then reads and writes
 * only in that site.
 *
 * <p>The site must exist, belong to the organization of the requester and be one that the requester
 * sees ({@code RequesterValue.canSee}). Every site is active today; when disabling a site arrives, a
 * disabled site will be answered the same way. Otherwise it answers as a site that does not exist, so
 * it reveals nothing of other sites or organizations.
 */
@Transactional(readOnly = true)
public class FindSiteUseCase {

    private final SiteRepository sitesRepository;

    public FindSiteUseCase(SiteRepository sitesRepository) {
        this.sitesRepository = sitesRepository;
    }

    /**
     * Returns the active site of the request.
     *
     * @return the site; {@code ActiveSiteRequiredException} if the request does not name it, or
     *     {@code SiteNotFoundException} if the requester may not work in it
     */
    public Mono<Site> execute(FindSiteQuery query) {
        return Mono.defer(() -> {
            if (query.siteId() == null) {
                return Mono.error(new ActiveSiteRequiredException());
            }
            return sitesRepository.findInOrganization(query.requester().organizationId(), query.siteId())
                    .filter(site -> query.requester().canSee(site.id()))
                    .switchIfEmpty(Mono.error(() -> new SiteNotFoundException(query.siteId())));
        });
    }
}
