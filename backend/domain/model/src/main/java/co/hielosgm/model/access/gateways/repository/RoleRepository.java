package co.hielosgm.model.access.gateways.repository;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the roles of the organization and their assignment to users.
 */
public interface RoleRepository {

    /**
     * Saves a new role and returns it with the id that the database gave it.
     */
    Mono<Role> create(Role role);

    /**
     * Gives the user a role whose scope is the whole organization, without a site.
     */
    Mono<Void> assignToOrganization(UUID userId, UUID roleId);

    /**
     * FR-ACC-001: returns the active roles of the user, with their scope and site, ordered by name.
     */
    Flux<RoleAssignmentValue> findActiveAssignmentsOfUser(UUID userId);
}
