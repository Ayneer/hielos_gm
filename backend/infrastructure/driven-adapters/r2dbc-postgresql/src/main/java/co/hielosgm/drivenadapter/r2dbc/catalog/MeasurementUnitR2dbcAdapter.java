package co.hielosgm.drivenadapter.r2dbc.catalog;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameTakenException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolTakenException;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import io.r2dbc.spi.Readable;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: the measurement units in the table {@code catalog.measurement_unit}. Every query filters by
 * organization. The unique indexes {@value #NAME_INDEX} and {@value #SYMBOL_INDEX} keep one name and one
 * symbol per organization without regard to capital letters, even with two requests at once. An update
 * only applies to the version that was read and raises it by one (ADR-001, section 4).
 *
 * <p>A record that is going to use a unit reads it {@code FOR SHARE} and the deletion reads it
 * {@code FOR UPDATE}: whichever comes second waits until the other transaction ends, so a unit is never
 * deleted while a new record starts to use it.
 */
@Component
public class MeasurementUnitR2dbcAdapter implements MeasurementUnitRepository {

    static final String NAME_INDEX = "measurement_unit_name_uk";
    static final String SYMBOL_INDEX = "measurement_unit_symbol_uk";

    private static final String COLUMNS = "id, organization_id, name, symbol, status, version";
    private static final String FIND_BY_ORGANIZATION = "SELECT " + COLUMNS + " FROM catalog.measurement_unit"
            + " WHERE organization_id = :organizationId ORDER BY lower(name), id";
    private static final String FIND_IN_ORGANIZATION = "SELECT " + COLUMNS + " FROM catalog.measurement_unit"
            + " WHERE organization_id = :organizationId AND id = :id";
    private static final String CREATE = "INSERT INTO catalog.measurement_unit"
            + " (organization_id, name, symbol, status, version)"
            + " VALUES (:organizationId, :name, :symbol, :status, 0) RETURNING " + COLUMNS;
    private static final String UPDATE = "UPDATE catalog.measurement_unit"
            + " SET name = :name, symbol = :symbol, status = :status, version = version + 1"
            + " WHERE id = :id AND organization_id = :organizationId AND version = :version RETURNING " + COLUMNS;
    private static final String DELETE = "DELETE FROM catalog.measurement_unit"
            + " WHERE id = :id AND organization_id = :organizationId";

    private final DatabaseClient client;

    public MeasurementUnitR2dbcAdapter(DatabaseClient client) {
        this.client = client;
    }

    @Override
    public Flux<MeasurementUnit> findByOrganization(UUID organizationId) {
        return client.sql(FIND_BY_ORGANIZATION)
                .bind("organizationId", organizationId)
                .map(MeasurementUnitR2dbcAdapter::unit)
                .all();
    }

    @Override
    public Mono<MeasurementUnit> findInOrganization(UUID organizationId, UUID unitId) {
        return find(FIND_IN_ORGANIZATION, organizationId, unitId);
    }

    @Override
    public Mono<MeasurementUnit> findToAssign(UUID organizationId, UUID unitId) {
        return find(FIND_IN_ORGANIZATION + " FOR SHARE", organizationId, unitId);
    }

    @Override
    public Mono<MeasurementUnit> findToDelete(UUID organizationId, UUID unitId) {
        return find(FIND_IN_ORGANIZATION + " FOR UPDATE", organizationId, unitId);
    }

    @Override
    public Mono<MeasurementUnit> create(MeasurementUnit unit) {
        return client.sql(CREATE)
                .bind("organizationId", unit.organizationId())
                .bind("name", unit.name().value())
                .bind("symbol", unit.symbol().value())
                .bind("status", unit.status().name())
                .map(MeasurementUnitR2dbcAdapter::unit)
                .one()
                .onErrorMap(DataIntegrityViolationException.class, MeasurementUnitR2dbcAdapter::takenOrSame);
    }

    @Override
    public Mono<MeasurementUnit> update(MeasurementUnit unit) {
        return client.sql(UPDATE)
                .bind("id", unit.id())
                .bind("organizationId", unit.organizationId())
                .bind("name", unit.name().value())
                .bind("symbol", unit.symbol().value())
                .bind("status", unit.status().name())
                .bind("version", unit.version())
                .map(MeasurementUnitR2dbcAdapter::unit)
                .one()
                .onErrorMap(DataIntegrityViolationException.class, MeasurementUnitR2dbcAdapter::takenOrSame)
                .switchIfEmpty(Mono.error(() -> new OptimisticLockingFailureException(
                        "The measurement unit " + unit.id() + " is no longer in version " + unit.version())));
    }

    @Override
    public Mono<Void> delete(MeasurementUnit unit) {
        return client.sql(DELETE)
                .bind("id", unit.id())
                .bind("organizationId", unit.organizationId())
                .then();
    }

    private Mono<MeasurementUnit> find(String query, UUID organizationId, UUID unitId) {
        return client.sql(query)
                .bind("organizationId", organizationId)
                .bind("id", unitId)
                .map(MeasurementUnitR2dbcAdapter::unit)
                .one();
    }

    /**
     * A violation of the unique name or symbol is its own error; any other violation stays as it is.
     */
    private static Throwable takenOrSame(DataIntegrityViolationException error) {
        String message = String.valueOf(error.getMessage());
        if (message.contains(NAME_INDEX)) {
            return new MeasurementUnitNameTakenException();
        }
        return message.contains(SYMBOL_INDEX) ? new MeasurementUnitSymbolTakenException() : error;
    }

    private static MeasurementUnit unit(Readable row) {
        return new MeasurementUnit(row.get("id", UUID.class), row.get("organization_id", UUID.class),
                new MeasurementUnitNameValue(row.get("name", String.class)),
                new MeasurementUnitSymbolValue(row.get("symbol", String.class)),
                MeasurementUnitStatus.valueOf(row.get("status", String.class)), row.get("version", Long.class));
    }
}
