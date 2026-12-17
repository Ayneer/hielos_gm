package co.hielosgm.drivenadapter.r2dbc.access;

import co.hielosgm.model.access.entity.Role;
import co.hielosgm.model.access.entity.User;
import co.hielosgm.model.access.enums.UserStatus;
import co.hielosgm.model.access.gateways.repository.UserRepository;
import co.hielosgm.model.access.value.EmailAddressValue;
import co.hielosgm.model.access.value.PersonNameValue;
import io.r2dbc.spi.Parameters;
import io.r2dbc.spi.R2dbcType;
import io.r2dbc.spi.Readable;
import java.time.Instant;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the users in {@code access.users} with R2DBC; PostgreSQL gives the id. Only the hash of
 * the password is ever written (NFR-SEC-001). FR-ACC-002: finds a user and saves the new password.
 */
@Component
public class UserR2dbcAdapter implements UserRepository {

    private static final String EXISTS_ADMINISTRATOR = "SELECT EXISTS (SELECT 1 FROM access.user_site_role a"
            + " JOIN access.role r ON r.id = a.role_id WHERE r.name = :role) AS found";
    private static final String CREATE = "INSERT INTO access.users"
            + " (organization_id, name, email, password_hash, status, created_at)"
            + " VALUES (:organizationId, :name, :email, :passwordHash, :status, :createdAt) RETURNING id";
    private static final String SELECT = "SELECT id, organization_id, name, email, password_hash, status, created_at"
            + " FROM access.users";
    private static final String FIND_BY_EMAIL = SELECT + " WHERE email = :email";
    private static final String FIND_BY_ID = SELECT + " WHERE id = :id";
    private static final String UPDATE_PASSWORD = "UPDATE access.users SET password_hash = :passwordHash,"
            + " status = :status WHERE id = :id";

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
                .bind("passwordHash", Parameters.in(R2dbcType.VARCHAR, user.passwordHash()))
                .bind("status", user.status().name())
                .bind("createdAt", user.createdAt())
                .map(row -> row.get("id", UUID.class))
                .one()
                .map(id -> new User(id, user.organizationId(), user.name(), user.email(), user.passwordHash(),
                        user.status(), user.createdAt()));
    }

    @Override
    public Mono<User> findByEmail(EmailAddressValue email) {
        return client.sql(FIND_BY_EMAIL)
                .bind("email", email.value())
                .map(UserR2dbcAdapter::toUser)
                .one();
    }

    @Override
    public Mono<User> findById(UUID id) {
        return client.sql(FIND_BY_ID)
                .bind("id", id)
                .map(UserR2dbcAdapter::toUser)
                .one();
    }

    @Override
    public Mono<Void> updatePasswordHashAndStatus(User user) {
        return client.sql(UPDATE_PASSWORD)
                .bind("passwordHash", user.passwordHash())
                .bind("status", user.status().name())
                .bind("id", user.id())
                .then();
    }

    private static User toUser(Readable row) {
        return new User(row.get("id", UUID.class), row.get("organization_id", UUID.class),
                new PersonNameValue(row.get("name", String.class)),
                new EmailAddressValue(row.get("email", String.class)),
                row.get("password_hash", String.class), UserStatus.valueOf(row.get("status", String.class)),
                row.get("created_at", Instant.class));
    }
}
