package co.hielosgm.usecase.catalog.findmeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: the administrator reads one measurement unit of the organization, active or disabled. One
 * of another organization does not exist, as one that was never created.
 */
@Transactional(readOnly = true)
public class FindMeasurementUnitUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final MeasurementUnitRepository unitsRepository;

    public FindMeasurementUnitUseCase(MeasurementUnitRepository unitsRepository) {
        this.unitsRepository = unitsRepository;
    }

    /**
     * Returns the unit of the organization of the requester.
     *
     * @return the unit; {@code AccessDeniedException} if the requester is not the administrator, or
     *     {@code MeasurementUnitNotFoundException} if it is not of the organization
     */
    public Mono<MeasurementUnit> execute(FindMeasurementUnitQuery query) {
        return Mono.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return unitsRepository.findInOrganization(requester.organizationId(), query.unitId())
                    .switchIfEmpty(Mono.error(() -> new MeasurementUnitNotFoundException(query.unitId())));
        });
    }
}
