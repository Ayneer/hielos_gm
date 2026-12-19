package co.hielosgm.usecase.organization.createstoragelocation;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.exception.StorageUnitInvalidException;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.catalog.reservemeasurementunit.ReserveMeasurementUnitQuery;
import co.hielosgm.usecase.catalog.reservemeasurementunit.ReserveMeasurementUnitUseCase;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyCommand;
import co.hielosgm.usecase.idempotency.applyidempotency.ApplyIdempotencyUseCase;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: only the administrator creates storage locations (SPEC), always in the active site of the
 * request, which is where they are read later.
 *
 * <p>First it checks the permission, then the active site, then the name, the capacity and the unit, which
 * must be an active measurement unit of the organization (FR-CAT-004). In one transaction it reserves
 * the unit, so it is not deleted meanwhile, claims the idempotency key, saves the active storage location
 * and records the audit event with the user of the session; a retry with the same key gets the same
 * storage location (NFR-DATA-003). The checks against the stored inventory arrive with FR-ORG-001.
 */
@Transactional
public class CreateStorageLocationUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String OPERATION = "organization.create-storage-location";
    static final String AUDIT_ENTITY = "storage-location";

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;
    private final ReserveMeasurementUnitUseCase reserveMeasurementUnitUseCase;
    private final ApplyIdempotencyUseCase applyIdempotencyUseCase;
    private final RecordAuditUseCase recordAuditUseCase;

    public CreateStorageLocationUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase, ReserveMeasurementUnitUseCase reserveMeasurementUnitUseCase,
            ApplyIdempotencyUseCase applyIdempotencyUseCase, RecordAuditUseCase recordAuditUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
        this.reserveMeasurementUnitUseCase = reserveMeasurementUnitUseCase;
        this.applyIdempotencyUseCase = applyIdempotencyUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Creates the storage location once per idempotency key.
     *
     * @return the storage location; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for a wrong
     *     active site, {@code StorageLocationNameInvalidException}, {@code StorageCapacityInvalidException}
     *     or {@code StorageUnitInvalidException} for wrong data
     */
    public Mono<CreateStorageLocationResult> execute(CreateStorageLocationCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, command.siteId()))
                    .flatMap(site -> create(requester, site, command));
        });
    }

    private Mono<CreateStorageLocationResult> create(RequesterValue requester, Site site,
            CreateStorageLocationCommand command) {
        StorageLocationNameValue name = new StorageLocationNameValue(command.name());
        StorageCapacityValue capacity = StorageCapacityValue.parse(command.capacity());
        if (command.unitId() == null) {
            return Mono.error(new StorageUnitInvalidException());
        }
        return reserveMeasurementUnitUseCase.execute(new ReserveMeasurementUnitQuery(requester, command.unitId()))
                .filter(MeasurementUnit::isActive)
                .switchIfEmpty(Mono.error(StorageUnitInvalidException::new))
                .flatMap(unit -> create(requester, StorageLocation.create(requester.organizationId(), site.id(),
                        name, unit.id(), capacity), unit, command));
    }

    private Mono<CreateStorageLocationResult> create(RequesterValue requester, StorageLocation location,
            MeasurementUnit unit, CreateStorageLocationCommand command) {
        ApplyIdempotencyCommand idempotency = new ApplyIdempotencyCommand(requester.organizationId(),
                command.key(), OPERATION, new TreeMap<>(values(location)));
        return applyIdempotencyUseCase.execute(idempotency, CreateStorageLocationResult.class,
                () -> storageLocationsRepository.create(location)
                        .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forCreatedRecord(AUDIT_ENTITY,
                                saved.id().toString(), OPERATION, values(saved), requester.userId()))
                                .thenReturn(CreateStorageLocationResult.from(saved, unit))));
    }

    private static Map<String, Object> values(StorageLocation location) {
        return Map.of("siteId", location.siteId().toString(), "name", location.name().value(),
                "capacity", location.capacity().value().toPlainString(),
                "unitId", location.unitId().toString());
    }
}
