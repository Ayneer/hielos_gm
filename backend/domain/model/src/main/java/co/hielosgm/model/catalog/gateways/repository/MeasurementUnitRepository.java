package co.hielosgm.model.catalog.gateways.repository;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: the measurement units of the organizations. Every query filters by organization, so a unit
 * of another organization is never read or changed.
 */
public interface MeasurementUnitRepository {

    /**
     * Returns the units of the organization, active and disabled, ordered by name.
     */
    Flux<MeasurementUnit> findByOrganization(UUID organizationId);

    /**
     * Returns the unit, only if it belongs to the organization; nothing otherwise.
     */
    Mono<MeasurementUnit> findInOrganization(UUID organizationId, UUID unitId);

    /**
     * Returns the unit, only if it belongs to the organization, and keeps it from being deleted until the
     * transaction ends, so a record can start to use it safely; nothing otherwise.
     */
    Mono<MeasurementUnit> findToAssign(UUID organizationId, UUID unitId);

    /**
     * Returns the unit, only if it belongs to the organization, and keeps any other transaction from
     * starting to use it until this one ends, so it can be deleted safely; nothing otherwise.
     */
    Mono<MeasurementUnit> findToDelete(UUID organizationId, UUID unitId);

    /**
     * Saves a new unit; the database gives its id.
     *
     * @return the saved unit; {@code MeasurementUnitNameTakenException} or
     *     {@code MeasurementUnitSymbolTakenException} if the organization already has the name or the symbol
     */
    Mono<MeasurementUnit> create(MeasurementUnit unit);

    /**
     * Saves the name, the symbol and the state of the unit only if it is still in the version that was
     * read, and raises its version by one.
     *
     * @return the saved unit with its new version; {@code MeasurementUnitNameTakenException} or
     *     {@code MeasurementUnitSymbolTakenException} if the organization already has the name or the
     *     symbol, or {@code OptimisticLockingFailureException} if the version changed
     */
    Mono<MeasurementUnit> update(MeasurementUnit unit);

    /**
     * Removes the unit of the organization.
     */
    Mono<Void> delete(MeasurementUnit unit);
}
