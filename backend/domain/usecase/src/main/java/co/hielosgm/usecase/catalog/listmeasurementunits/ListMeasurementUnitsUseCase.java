package co.hielosgm.usecase.catalog.listmeasurementunits;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

/**
 * FR-CAT-004: the administrator reads the measurement units of the organization, active and disabled,
 * ordered by name. They belong to the organization, not to a site. Other roles arrive with FR-ACC-007.
 */
@Transactional(readOnly = true)
public class ListMeasurementUnitsUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final MeasurementUnitRepository unitsRepository;

    public ListMeasurementUnitsUseCase(MeasurementUnitRepository unitsRepository) {
        this.unitsRepository = unitsRepository;
    }

    /**
     * Returns the units of the organization of the requester.
     *
     * @return the units ordered by name; {@code AccessDeniedException} if the requester is not the
     *     administrator
     */
    public Flux<MeasurementUnit> execute(ListMeasurementUnitsQuery query) {
        return Flux.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return unitsRepository.findByOrganization(requester.organizationId());
        });
    }
}
