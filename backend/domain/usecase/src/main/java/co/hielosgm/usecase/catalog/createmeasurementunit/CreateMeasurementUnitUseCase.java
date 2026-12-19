package co.hielosgm.usecase.catalog.createmeasurementunit;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: only the administrator creates the measurement units of the organization; the code brings
 * none, so the application is not tied to one business.
 *
 * <p>First it checks the permission, then the name and the symbol. In one transaction it claims the
 * idempotency key, saves the active unit and records the audit event with the user of the session; a
 * retry with the same key gets the same unit without creating another one (NFR-DATA-003). A name or a
 * symbol that the organization already has, without regard to capital letters, saves nothing.
 */
@Transactional
public class CreateMeasurementUnitUseCase {

    /** FR-CAT-004: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String OPERATION = "catalog.create-measurement-unit";
    static final String AUDIT_ENTITY = "measurement-unit";

    private final MeasurementUnitRepository unitsRepository;
    private final ApplyIdempotencyUseCase applyIdempotencyUseCase;
    private final RecordAuditUseCase recordAuditUseCase;

    public CreateMeasurementUnitUseCase(MeasurementUnitRepository unitsRepository,
            ApplyIdempotencyUseCase applyIdempotencyUseCase, RecordAuditUseCase recordAuditUseCase) {
        this.unitsRepository = unitsRepository;
        this.applyIdempotencyUseCase = applyIdempotencyUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Creates the unit once per idempotency key.
     *
     * @return the unit; {@code AccessDeniedException} if the requester is not the administrator,
     *     {@code MeasurementUnitNameInvalidException} or {@code MeasurementUnitSymbolInvalidException} for
     *     wrong data, {@code MeasurementUnitNameTakenException} or {@code MeasurementUnitSymbolTakenException}
     *     for a repeated name or symbol
     */
    public Mono<CreateMeasurementUnitResult> execute(CreateMeasurementUnitCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            MeasurementUnit unit = MeasurementUnit.create(requester.organizationId(),
                    new MeasurementUnitNameValue(command.name()), new MeasurementUnitSymbolValue(command.symbol()));
            ApplyIdempotencyCommand idempotency = new ApplyIdempotencyCommand(requester.organizationId(),
                    command.key(), OPERATION, new TreeMap<>(values(unit)));
            return applyIdempotencyUseCase.execute(idempotency, CreateMeasurementUnitResult.class,
                    () -> unitsRepository.create(unit)
                            .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forCreatedRecord(
                                            AUDIT_ENTITY, saved.id().toString(), OPERATION, values(saved),
                                            requester.userId()))
                                    .thenReturn(CreateMeasurementUnitResult.from(saved))));
        });
    }

    private static Map<String, Object> values(MeasurementUnit unit) {
        return Map.of("name", unit.name().value(), "symbol", unit.symbol().value());
    }
}
