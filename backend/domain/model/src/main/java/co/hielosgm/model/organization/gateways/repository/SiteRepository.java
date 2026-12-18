package co.hielosgm.model.organization.gateways.repository;

import co.hielosgm.model.organization.entity.Site;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: the sites of the organizations.
 */
public interface SiteRepository {

    /**
     * Returns the sites of the organization, ordered by name.
     */
    Flux<Site> findByOrganization(UUID organizationId);

    /**
     * Returns the site, only if it belongs to the organization; nothing otherwise.
     */
    Mono<Site> findInOrganization(UUID organizationId, UUID siteId);

    /**
     * Saves a new site; the database gives its id.
     *
     * @return the saved site, or {@code SiteNameTakenException} if the organization already has the name
     */
    Mono<Site> create(Site site);

    /**
     * Saves the name of the site only if it is still in the version that was read, and raises its
     * version by one.
     *
     * @return the saved site with its new version; {@code SiteNameTakenException} if the organization
     *     already has the name, or {@code OptimisticLockingFailureException} if the version changed
     */
    Mono<Site> update(Site site);
}
