package co.hielosgm.usecase.catalog.deletemeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.exception.MeasurementUnitInUseException;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.gateways.service.MeasurementUnitUsageService;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: only the administrator deletes a measurement unit, and only if no record uses it; one in
 * use can be disabled instead.
 *
 * <p>First it checks the permission. In one transaction it locks the unit, so no other transaction
 * starts to use it meanwhile ({@code ReserveMeasurementUnitUseCase} waits for this one), asks
 * {@link MeasurementUnitUsageService} whether any record uses it, deletes it and records the audit event
 * with the data that it had.
 */
@Transactional
public class DeleteMeasurementUnitUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String AUDIT_ACTION = "catalog.delete-measurement-unit";
    static final String AUDIT_ENTITY = "measurement-unit";

    private final MeasurementUnitRepository unitsRepository;
    private final MeasurementUnitUsageService unitUsageService;
    private final RecordAuditUseCase recordAuditUseCase;

    public DeleteMeasurementUnitUseCase(MeasurementUnitRepository unitsRepository,
            MeasurementUnitUsageService unitUsageService, RecordAuditUseCase recordAuditUseCase) {
        this.unitsRepository = unitsRepository;
        this.unitUsageService = unitUsageService;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Deletes the unit if no record uses it.
     *
     * @return nothing when it was deleted; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code MeasurementUnitNotFoundException} if it is not of the organization, or
     *     {@code MeasurementUnitInUseException} if a record uses it
     */
    public Mono<Void> execute(DeleteMeasurementUnitCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            return unitsRepository.findToDelete(requester.organizationId(), command.unitId())
                    .switchIfEmpty(Mono.error(() -> new MeasurementUnitNotFoundException(command.unitId())))
                    .flatMap(unit -> unitUsageService.isUsed(requester.organizationId(), unit.id())
                            .flatMap(used -> used
                                    ? Mono.error(new MeasurementUnitInUseException(unit.id()))
                                    : delete(requester, unit)));
        });
    }

    private Mono<Void> delete(RequesterValue requester, MeasurementUnit unit) {
        return unitsRepository.delete(unit)
                .then(Mono.defer(() -> recordAuditUseCase.execute(RecordAuditCommand.forDeletedRecord(AUDIT_ENTITY,
                        unit.id().toString(), AUDIT_ACTION, Map.of("name", unit.name().value(),
                                "symbol", unit.symbol().value(), "status", unit.status().name()),
                        requester.userId()))));
    }
}
