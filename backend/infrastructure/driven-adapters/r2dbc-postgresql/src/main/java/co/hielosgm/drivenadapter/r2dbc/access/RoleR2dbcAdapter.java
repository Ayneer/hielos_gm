package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.gateways.repository.RoleRepository;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the roles in {@code access.role} and their assignment in {@code access.user_site_role}
 * with R2DBC; PostgreSQL gives the ids.
 */
@Component
public class RoleR2dbcAdapter implements RoleRepository {

    private static final String CREATE = "INSERT INTO access.role (organization_id, name, scope, status)"
            + " VALUES (:organizationId, :name, :scope, 'ACTIVE') RETURNING id";
    private static final String ASSIGN_TO_ORGANIZATION = "INSERT INTO access.user_site_role"
            + " (user_id, site_id, role_id, status) VALUES (:userId, NULL, :roleId, 'ACTIVE')";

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
}
