package co.hielosgm.usecase.organization.updatestoragelocation;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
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
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: only the administrator edits the name and the capacity of a storage location (SPEC), and
 * only from its own site: from another site it does not exist, as one that was never created.
 * FR-CAT-004: the administrator may also change its measurement unit to another active unit of the
 * organization; the current unit is kept even if it was disabled.
 *
 * <p>First it checks the permission, then the active site, then the name, the capacity and the unit. In
 * one transaction it reserves the unit, so it is not deleted meanwhile, saves the data only if the
 * storage location is still in the version that the user read (ADR-001, section 4), raises the version
 * and records the audit event with the previous and the new value of each field that changed. The same
 * data changes nothing and records nothing. Not changing the unit nor lowering the capacity below the
 * stored inventory arrive with FR-ORG-001, when there is inventory.
 */
@Transactional
public class UpdateStorageLocationUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String AUDIT_ACTION = "organization.update-storage-location";
    static final String AUDIT_ENTITY = "storage-location";

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;
    private final ReserveMeasurementUnitUseCase reserveMeasurementUnitUseCase;
    private final RecordAuditUseCase recordAuditUseCase;

    public UpdateStorageLocationUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase, ReserveMeasurementUnitUseCase reserveMeasurementUnitUseCase,
            RecordAuditUseCase recordAuditUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
        this.reserveMeasurementUnitUseCase = reserveMeasurementUnitUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Saves the new name, unit and capacity of the storage location.
     *
     * @return the storage location as it was saved, with its unit; {@code AccessDeniedException} if the
     *     requester is not the administrator, {@code ActiveSiteRequiredException} or
     *     {@code SiteNotFoundException} for a wrong active site, {@code StorageLocationNameInvalidException},
     *     {@code StorageCapacityInvalidException} or {@code StorageUnitInvalidException} for wrong data,
     *     {@code StorageLocationNotFoundException}
     *     if it is not in the active site, or {@code OptimisticLockingFailureException} if someone changed
     *     it since it was read
     */
    public Mono<UpdateStorageLocationResult> execute(UpdateStorageLocationCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, command.siteId()))
                    .flatMap(site -> {
                        StorageLocationNameValue name = new StorageLocationNameValue(command.name());
                        StorageCapacityValue capacity = StorageCapacityValue.parse(command.capacity());
                        if (command.unitId() == null) {
                            return Mono.error(new StorageUnitInvalidException());
                        }
                        return storageLocationsRepository.findInSite(requester.organizationId(), site.id(),
                                        command.storageLocationId())
                                .switchIfEmpty(Mono.error(() ->
                                        new StorageLocationNotFoundException(command.storageLocationId())))
                                .flatMap(location -> reserveMeasurementUnitUseCase
                                        .execute(new ReserveMeasurementUnitQuery(requester, command.unitId()))
                                        .filter(unit -> unit.isActive() || unit.id().equals(location.unitId()))
                                        .switchIfEmpty(Mono.error(StorageUnitInvalidException::new))
                                        .flatMap(unit -> location.sameData(name, unit.id(), capacity)
                                                ? Mono.just(new UpdateStorageLocationResult(location, unit))
                                                : update(requester, location,
                                                        location.change(name, unit.id(), capacity, command.version()),
                                                        unit)));
                    });
        });
    }

    private Mono<UpdateStorageLocationResult> update(RequesterValue requester, StorageLocation location,
            StorageLocation changed, MeasurementUnit unit) {
        return storageLocationsRepository.update(changed)
                .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forChangedRecord(AUDIT_ENTITY,
                                saved.id().toString(), AUDIT_ACTION, changed(location, saved), changed(saved, location),
                                requester.userId()))
                        .thenReturn(new UpdateStorageLocationResult(saved, unit)));
    }

    /**
     * The fields of {@code location} that differ in {@code other}: the audit keeps only what changed.
     */
    private static Map<String, Object> changed(StorageLocation location, StorageLocation other) {
        Map<String, Object> values = new HashMap<>();
        if (!location.name().equals(other.name())) {
            values.put("name", location.name().value());
        }
        if (!location.unitId().equals(other.unitId())) {
            values.put("unitId", location.unitId().toString());
        }
        if (!location.capacity().equals(other.capacity())) {
            values.put("capacity", location.capacity().value().toPlainString());
        }
        return values;
    }
}
