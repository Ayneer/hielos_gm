package co.hielosgm.model.organization.gateways.repository;

import co.hielosgm.model.organization.entity.StorageLocation;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: the storage locations of the sites. Every query names the organization and the site, so a
 * record of another site is never read.
 */
public interface StorageLocationRepository {

    /**
     * Returns the storage locations of the site, ordered by name.
     */
    Flux<StorageLocation> findBySite(UUID organizationId, UUID siteId);

    /**
     * Returns the storage location, only if it belongs to the site of the organization; nothing
     * otherwise.
     */
    Mono<StorageLocation> findInSite(UUID organizationId, UUID siteId, UUID storageLocationId);

    /**
     * Saves a new storage location; the database gives its id.
     */
    Mono<StorageLocation> create(StorageLocation location);

    /**
     * FR-CAT-004: counts the storage locations of every site of the organization that use the unit.
     */
    Mono<Long> countByUnit(UUID organizationId, UUID unitId);

    /**
     * Saves the name, the unit and the capacity of the storage location only if it is still in its site and in
     * the version that was read, and raises its version by one.
     *
     * @return the saved storage location with its new version, or
     *     {@code OptimisticLockingFailureException} if the version changed
     */
    Mono<StorageLocation> update(StorageLocation location);
}
