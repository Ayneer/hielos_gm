package co.hielosgm.drivenadapter.r2dbc.organization;

import co.hielosgm.model.organization.entity.Organization;
import co.hielosgm.model.organization.gateways.repository.OrganizationRepository;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * FR-ACC-009: the organizations in {@code organization.organization} with R2DBC; PostgreSQL gives the
 * id.
 */
@Component
public class OrganizationR2dbcAdapter implements OrganizationRepository {

    private static final String CREATE =
            "INSERT INTO organization.organization (status) VALUES ('ACTIVE') RETURNING id";

    private final DatabaseClient client;

    public OrganizationR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Mono<Organization> createWithoutProfile() {
        return client.sql(CREATE)
                .map(row -> row.get("id", UUID.class))
                .one()
                .map(id -> new Organization(id, null));
    }
}
