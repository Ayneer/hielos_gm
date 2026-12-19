package co.hielosgm.drivenadapter.r2dbc.organization;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.enums.InventoryUnit;
import co.hielosgm.model.organization.enums.StorageLocationStatus;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import io.r2dbc.spi.Readable;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: the storage locations in the table {@code organization.storage_location}. Every query
 * filters by organization and site, so a record of another site is never read or changed. An update
 * only applies to the version that was read and raises it by one (ADR-001, section 4).
 */
@Component
public class StorageLocationR2dbcAdapter implements StorageLocationRepository {

    private static final String COLUMNS =
            "id, organization_id, site_id, name, inventory_unit, capacity, status, version";
    private static final String FIND_BY_SITE = "SELECT " + COLUMNS + " FROM organization.storage_location"
            + " WHERE organization_id = :organizationId AND site_id = :siteId ORDER BY lower(name), id";
    private static final String FIND_IN_SITE = "SELECT " + COLUMNS + " FROM organization.storage_location"
            + " WHERE organization_id = :organizationId AND site_id = :siteId AND id = :id";
    private static final String CREATE = "INSERT INTO organization.storage_location"
            + " (organization_id, site_id, name, inventory_unit, capacity, status, version)"
            + " VALUES (:organizationId, :siteId, :name, :inventoryUnit, :capacity, :status, 0) RETURNING " + COLUMNS;
    private static final String UPDATE = "UPDATE organization.storage_location"
            + " SET name = :name, capacity = :capacity, version = version + 1"
            + " WHERE id = :id AND organization_id = :organizationId AND site_id = :siteId AND version = :version"
            + " RETURNING " + COLUMNS;

    private final DatabaseClient client;

    public StorageLocationR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Flux<StorageLocation> findBySite(UUID organizationId, UUID siteId) {
        return client.sql(FIND_BY_SITE)
                .bind("organizationId", organizationId)
                .bind("siteId", siteId)
                .map(StorageLocationR2dbcAdapter::storageLocation)
                .all();
    }

    @Override
    public Mono<StorageLocation> findInSite(UUID organizationId, UUID siteId, UUID storageLocationId) {
        return client.sql(FIND_IN_SITE)
                .bind("organizationId", organizationId)
                .bind("siteId", siteId)
                .bind("id", storageLocationId)
                .map(StorageLocationR2dbcAdapter::storageLocation)
                .one();
    }

    @Override
    public Mono<StorageLocation> create(StorageLocation location) {
        return client.sql(CREATE)
                .bind("organizationId", location.organizationId())
                .bind("siteId", location.siteId())
                .bind("name", location.name().value())
                .bind("inventoryUnit", location.inventoryUnit().name())
                .bind("capacity", location.capacity().value())
                .bind("status", location.status().name())
                .map(StorageLocationR2dbcAdapter::storageLocation)
                .one();
    }

    @Override
    public Mono<StorageLocation> update(StorageLocation location) {
        return client.sql(UPDATE)
                .bind("id", location.id())
                .bind("organizationId", location.organizationId())
                .bind("siteId", location.siteId())
                .bind("name", location.name().value())
                .bind("capacity", location.capacity().value())
                .bind("version", location.version())
                .map(StorageLocationR2dbcAdapter::storageLocation)
                .one()
                .switchIfEmpty(Mono.error(() -> new OptimisticLockingFailureException(
                        "The storage location " + location.id() + " is no longer in version " + location.version())));
    }

    private static StorageLocation storageLocation(Readable row) {
        return new StorageLocation(row.get("id", UUID.class), row.get("organization_id", UUID.class),
                row.get("site_id", UUID.class), new StorageLocationNameValue(row.get("name", String.class)),
                InventoryUnit.valueOf(row.get("inventory_unit", String.class)),
                new StorageCapacityValue(row.get("capacity", BigDecimal.class)),
                StorageLocationStatus.valueOf(row.get("status", String.class)), row.get("version", Long.class));
    }
}
