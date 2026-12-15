package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.Parameter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the users in {@code access.users} with R2DBC; PostgreSQL gives the id. Only the hash of
 * the password is ever written (NFR-SEC-001).
 */
@Component
public class UserR2dbcAdapter implements UserRepository {

    private static final String EXISTS_ADMINISTRATOR = "SELECT EXISTS (SELECT 1 FROM access.user_site_role a"
            + " JOIN access.role r ON r.id = a.role_id WHERE r.name = :role) AS found";
    private static final String CREATE = "INSERT INTO access.users"
            + " (organization_id, name, email, password_hash, status, created_at)"
            + " VALUES (:organizationId, :name, :email, :passwordHash, :status, :createdAt) RETURNING id";

    private final DatabaseClient client;

    public UserR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Boolean> existsAdministrator() {
        return client.sql(EXISTS_ADMINISTRATOR)
                .bind("role", Role.ADMINISTRATOR)
                .map(row -> row.get("found", Boolean.class))
                .one();
    }

    @Override
    public Mono<User> create(User user) {
        return client.sql(CREATE)
                .bind("organizationId", user.organizationId())
                .bind("name", user.name().value())
                .bind("email", user.email().value())
                .bind("passwordHash", Parameter.fromOrEmpty(user.passwordHash(), String.class))
                .bind("status", user.status().name())
                .bind("createdAt", user.createdAt())
                .map(row -> row.get("id", UUID.class))
                .one()
                .map(id -> new User(id, user.organizationId(), user.name(), user.email(), user.passwordHash(),
                        user.status(), user.createdAt()));
    }
}
