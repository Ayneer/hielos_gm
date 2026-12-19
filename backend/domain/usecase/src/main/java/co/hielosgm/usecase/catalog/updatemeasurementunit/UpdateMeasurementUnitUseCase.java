package co.hielosgm.usecase.catalog.updatemeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNotFoundException;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: only the administrator edits the name and the symbol of a measurement unit, disables it or
 * enables it again. A disabled unit is not offered for new records and the records that use it keep it.
 *
 * <p>First it checks the permission, then the name and the symbol. In one transaction it saves them only
 * if the unit is still in the version that the user read (ADR-001, section 4), raises the version and
 * records the audit event with the previous and the new value of each field that changed. The same data
 * change nothing and record nothing.
 */
@Transactional
public class UpdateMeasurementUnitUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String AUDIT_ACTION = "catalog.update-measurement-unit";
    static final String AUDIT_ENTITY = "measurement-unit";

    private final MeasurementUnitRepository unitsRepository;
    private final RecordAuditUseCase recordAuditUseCase;

    public UpdateMeasurementUnitUseCase(MeasurementUnitRepository unitsRepository,
            RecordAuditUseCase recordAuditUseCase) {
        this.unitsRepository = unitsRepository;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Saves the new name, symbol and state of the unit.
     *
     * @return the unit as it was saved; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code MeasurementUnitNameInvalidException} or
     *     {@code MeasurementUnitSymbolInvalidException} for wrong data, {@code MeasurementUnitNotFoundException}
     *     if it is not of the organization, {@code MeasurementUnitNameTakenException} or
     *     {@code MeasurementUnitSymbolTakenException} for a repeated name or symbol, or
     *     {@code OptimisticLockingFailureException} if someone changed it since it was read
     */
    public Mono<MeasurementUnit> execute(UpdateMeasurementUnitCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            MeasurementUnitNameValue name = new MeasurementUnitNameValue(command.name());
            MeasurementUnitSymbolValue symbol = new MeasurementUnitSymbolValue(command.symbol());
            MeasurementUnitStatus status = command.status();
            return unitsRepository.findInOrganization(requester.organizationId(), command.unitId())
                    .switchIfEmpty(Mono.error(() -> new MeasurementUnitNotFoundException(command.unitId())))
                    .flatMap(unit -> unit.sameData(name, symbol, status)
                            ? Mono.just(unit)
                            : update(requester, unit, unit.change(name, symbol, status, command.version())));
        });
    }

    private Mono<MeasurementUnit> update(RequesterValue requester, MeasurementUnit unit, MeasurementUnit changed) {
        return unitsRepository.update(changed)
                .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forChangedRecord(AUDIT_ENTITY,
                                saved.id().toString(), AUDIT_ACTION, changed(unit, saved), changed(saved, unit),
                                requester.userId()))
                        .thenReturn(saved));
    }

    /**
     * The fields of {@code unit} that differ in {@code other}: the audit keeps only what changed.
     */
    private static Map<String, Object> changed(MeasurementUnit unit, MeasurementUnit other) {
        Map<String, Object> values = new HashMap<>();
        if (!unit.name().equals(other.name())) {
            values.put("name", unit.name().value());
        }
        if (!unit.symbol().equals(other.symbol())) {
            values.put("symbol", unit.symbol().value());
        }
        if (unit.status() != other.status()) {
            values.put("status", unit.status().name());
        }
        return values;
    }
}
