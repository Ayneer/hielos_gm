package co.hielosgm.model.organization.gateways.repository;

import co.hielosgm.model.organization.entity.Organization;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the organizations of the installation.
 */
public interface OrganizationRepository {

    /**
     * Creates an active organization without a profile; the database gives its id.
     */
    Mono<Organization> createWithoutProfile();
}
