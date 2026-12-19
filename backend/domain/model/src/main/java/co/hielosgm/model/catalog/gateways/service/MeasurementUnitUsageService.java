package co.hielosgm.model.catalog.gateways.service;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: tells whether a record of another module uses a measurement unit, so the unit is not
 * deleted. Today only the storage locations of the module {@code organization} use units; products and
 * inputs join with FR-CAT-001 and FR-CAT-002. The module {@code organization} already uses
 * {@code catalog}, so {@code catalog} asks through this port and the application connects it, without a
 * cycle between modules (ADR-001, section 1).
 */
@FunctionalInterface
public interface MeasurementUnitUsageService {

    /**
     * Tells whether any record of the organization, in any site, uses the unit.
     */
    Mono<Boolean> isUsed(UUID organizationId, UUID unitId);
}
