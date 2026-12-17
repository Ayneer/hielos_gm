package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.enums.RoleScope;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import co.hielosgm.model.access.value.RoleAssignmentValue;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the roles in {@code access.role} and their assignment in {@code access.user_site_role}
 * with R2DBC; PostgreSQL gives the ids. FR-ACC-001: reads the active roles of a user who signs in.
 */
@Component
public class RoleR2dbcAdapter implements RoleRepository {

    private static final String CREATE = "INSERT INTO access.role (organization_id, name, scope, status)"
            + " VALUES (:organizationId, :name, :scope, 'ACTIVE') RETURNING id";
    private static final String ASSIGN_TO_ORGANIZATION = "INSERT INTO access.user_site_role"
            + " (user_id, site_id, role_id, status) VALUES (:userId, NULL, :roleId, 'ACTIVE')";
    private static final String FIND_ACTIVE_ASSIGNMENTS = "SELECT r.name, r.scope, a.site_id"
            + " FROM access.user_site_role a JOIN access.role r ON r.id = a.role_id"
            + " WHERE a.user_id = :userId AND a.status = 'ACTIVE' AND r.status = 'ACTIVE'"
            + " ORDER BY r.name, a.site_id";

    private final DatabaseClient client;

    public RoleR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Role> create(Role role) {
        return client.sql(CREATE)
                .bind("organizationId", role.organizationId())
                .bind("name", role.name())
                .bind("scope", role.scope().name())
                .map(row -> row.get("id", UUID.class))
                .one()
                .map(id -> new Role(id, role.organizationId(), role.name(), role.scope()));
    }

    @Override
    public Mono<Void> assignToOrganization(UUID userId, UUID roleId) {
        return client.sql(ASSIGN_TO_ORGANIZATION)
                .bind("userId", userId)
                .bind("roleId", roleId)
                .then();
    }

    @Override
    public Flux<RoleAssignmentValue> findActiveAssignmentsOfUser(UUID userId) {
        return client.sql(FIND_ACTIVE_ASSIGNMENTS)
                .bind("userId", userId)
                .map(row -> new RoleAssignmentValue(row.get("name", String.class),
                        RoleScope.valueOf(row.get("scope", String.class)), row.get("site_id", UUID.class)))
                .all();
    }
}
