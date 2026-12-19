package co.hielosgm.usecase.catalog.reservemeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: a record of any module that is going to use a measurement unit, such as a storage
 * location, reserves it in its own transaction: the unit cannot be deleted until that transaction ends,
 * so a record never points to a deleted unit. It returns the unit active or disabled; the caller decides
 * what a disabled unit means for it. Today only the administrator saves records with units; other roles
 * arrive with FR-ACC-007.
 */
@Transactional
public class ReserveMeasurementUnitUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final MeasurementUnitRepository unitsRepository;

    public ReserveMeasurementUnitUseCase(MeasurementUnitRepository unitsRepository) {
        this.unitsRepository = unitsRepository;
    }

    /**
     * Reserves the unit of the organization of the requester.
     *
     * @return the unit; nothing if it is not of the organization, or {@code AccessDeniedException} if the
     *     requester is not the administrator
     */
    public Mono<MeasurementUnit> execute(ReserveMeasurementUnitQuery query) {
        return Mono.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return unitsRepository.findToAssign(requester.organizationId(), query.unitId());
        });
    }
}
