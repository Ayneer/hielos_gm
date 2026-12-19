package co.hielosgm.usecase.organization.countstoragelocationsbyunit;

import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: counts the storage locations of every site of the organization that use a measurement
 * unit. The application gives it to the catalog as its {@code MeasurementUnitUsageService}, so a unit in
 * use is not deleted; it is not a route and it checks no role, because the use case of the catalog that
 * asks already checked it.
 */
@Transactional(readOnly = true)
public class CountStorageLocationsByUnitUseCase {

    private final StorageLocationRepository storageLocationsRepository;

    public CountStorageLocationsByUnitUseCase(StorageLocationRepository storageLocationsRepository) {
        this.storageLocationsRepository = storageLocationsRepository;
    }

    /**
     * Returns how many storage locations of the organization use the unit.
     */
    public Mono<Long> execute(CountStorageLocationsByUnitQuery query) {
        return storageLocationsRepository.countByUnit(query.organizationId(), query.unitId());
    }
}
