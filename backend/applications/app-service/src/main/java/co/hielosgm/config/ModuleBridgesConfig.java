package co.hielosgm.config;

import co.hielosgm.model.catalog.gateways.service.MeasurementUnitUsageService;
import co.hielosgm.usecase.organization.countstoragelocationsbyunit.CountStorageLocationsByUnitQuery;
import co.hielosgm.usecase.organization.countstoragelocationsbyunit.CountStorageLocationsByUnitUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ADR-004, section 3: connects a port of one module to a use case of another when a direct call would
 * make a cycle between modules. Each module stays free of the other; only the application knows both.
 */
@Configuration(proxyBeanMethods = false)
public class ModuleBridgesConfig {

    /**
     * FR-CAT-004: the catalog asks whether a measurement unit is used before deleting it. Today only the
     * storage locations of {@code organization} use units, and {@code organization} already uses
     * {@code catalog}, so the catalog asks through its port; products and inputs join with FR-CAT-001
     * and FR-CAT-002.
     */
    @Bean
    MeasurementUnitUsageService measurementUnitUsageService(
            CountStorageLocationsByUnitUseCase countStorageLocationsByUnitUseCase) {
        return (organizationId, unitId) -> countStorageLocationsByUnitUseCase
                .execute(new CountStorageLocationsByUnitQuery(organizationId, unitId))
                .map(total -> total > 0);
    }
}
