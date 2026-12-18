package co.hielosgm.drivenadapter.r2dbc.organization;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.organization.value.SiteNameValue;
import io.r2dbc.spi.Readable;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: the sites in the table {@code organization.site}. The unique index {@value #NAME_INDEX}
 * keeps one name per organization without regard to capital letters, even with two requests at once;
 * its violation is {@link SiteNameTakenException}. An update only applies to the version that was read
 * and raises it by one (ADR-001, section 4).
 */
@Component
public class SiteR2dbcAdapter implements SiteRepository {

    static final String NAME_INDEX = "site_name_uk";

    private static final String COLUMNS = "id, organization_id, name, status, version";
    private static final String FIND_BY_ORGANIZATION = "SELECT " + COLUMNS + " FROM organization.site"
            + " WHERE organization_id = :organizationId ORDER BY lower(name), id";
    private static final String FIND_IN_ORGANIZATION = "SELECT " + COLUMNS + " FROM organization.site"
            + " WHERE organization_id = :organizationId AND id = :id";
    private static final String CREATE = "INSERT INTO organization.site (organization_id, name, status, version)"
            + " VALUES (:organizationId, :name, :status, 0) RETURNING " + COLUMNS;
    private static final String UPDATE = "UPDATE organization.site SET name = :name, version = version + 1"
            + " WHERE id = :id AND organization_id = :organizationId AND version = :version RETURNING " + COLUMNS;

    private final DatabaseClient client;

    public SiteR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Flux<Site> findByOrganization(UUID organizationId) {
        return client.sql(FIND_BY_ORGANIZATION)
                .bind("organizationId", organizationId)
                .map(SiteR2dbcAdapter::site)
                .all();
    }

    @Override
    public Mono<Site> findInOrganization(UUID organizationId, UUID siteId) {
        return client.sql(FIND_IN_ORGANIZATION)
                .bind("organizationId", organizationId)
                .bind("id", siteId)
                .map(SiteR2dbcAdapter::site)
                .one();
    }

    @Override
    public Mono<Site> create(Site site) {
        return client.sql(CREATE)
                .bind("organizationId", site.organizationId())
                .bind("name", site.name().value())
                .bind("status", site.status().name())
                .map(SiteR2dbcAdapter::site)
                .one()
                .onErrorMap(DataIntegrityViolationException.class, SiteR2dbcAdapter::nameTakenOrSame);
    }

    @Override
    public Mono<Site> update(Site site) {
        return client.sql(UPDATE)
                .bind("id", site.id())
                .bind("organizationId", site.organizationId())
                .bind("name", site.name().value())
                .bind("version", site.version())
                .map(SiteR2dbcAdapter::site)
                .one()
                .onErrorMap(DataIntegrityViolationException.class, SiteR2dbcAdapter::nameTakenOrSame)
                .switchIfEmpty(Mono.error(() -> new OptimisticLockingFailureException(
                        "The site " + site.id() + " is no longer in version " + site.version())));
    }

    /**
     * A violation of the unique name is {@link SiteNameTakenException}; any other violation, such as an
     * organization that does not exist, stays as it is.
     */
    private static Throwable nameTakenOrSame(DataIntegrityViolationException error) {
        return String.valueOf(error.getMessage()).contains(NAME_INDEX) ? new SiteNameTakenException() : error;
    }

    private static Site site(Readable row) {
        return new Site(row.get("id", UUID.class), row.get("organization_id", UUID.class),
                new SiteNameValue(row.get("name", String.class)), SiteStatus.valueOf(row.get("status", String.class)),
                row.get("version", Long.class));
    }
}
