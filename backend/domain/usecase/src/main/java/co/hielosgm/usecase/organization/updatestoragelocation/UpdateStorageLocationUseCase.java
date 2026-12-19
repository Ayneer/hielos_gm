package co.hielosgm.usecase.organization.updatestoragelocation;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.organization.value.StorageCapacityValue;
import co.hielosgm.model.organization.value.StorageLocationNameValue;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditCommand;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: only the administrator edits the name and the capacity of a storage location (SPEC), and
 * only from its own site: from another site it does not exist, as one that was never created.
 *
 * <p>First it checks the permission, then the active site, then the name and the capacity. In one
 * transaction it saves them only if the storage location is still in the version that the user read
 * (ADR-001, section 4), raises the version and records the audit event with the previous and the new
 * value of each field that changed. The same data changes nothing and records nothing. Not lowering
 * the capacity below the stored inventory arrives with FR-ORG-001, when there is inventory.
 */
@Transactional
public class UpdateStorageLocationUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    static final String AUDIT_ACTION = "organization.update-storage-location";
    static final String AUDIT_ENTITY = "storage-location";

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;
    private final RecordAuditUseCase recordAuditUseCase;

    public UpdateStorageLocationUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase, RecordAuditUseCase recordAuditUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
        this.recordAuditUseCase = recordAuditUseCase;
    }

    /**
     * Saves the new name and capacity of the storage location.
     *
     * @return the storage location as it was saved; {@code AccessDeniedException} if the requester is
     *     not the administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for a
     *     wrong active site, {@code StorageLocationNameInvalidException} or
     *     {@code StorageCapacityInvalidException} for wrong data, {@code StorageLocationNotFoundException}
     *     if it is not in the active site, or {@code OptimisticLockingFailureException} if someone changed
     *     it since it was read
     */
    public Mono<StorageLocation> execute(UpdateStorageLocationCommand command) {
        return Mono.defer(() -> {
            RequesterValue requester = command.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, command.siteId()))
                    .flatMap(site -> {
                        StorageLocationNameValue name = new StorageLocationNameValue(command.name());
                        StorageCapacityValue capacity = StorageCapacityValue.parse(command.capacity());
                        return storageLocationsRepository.findInSite(requester.organizationId(), site.id(),
                                        command.storageLocationId())
                                .switchIfEmpty(Mono.error(() ->
                                        new StorageLocationNotFoundException(command.storageLocationId())))
                                .flatMap(location -> location.sameData(name, capacity)
                                        ? Mono.just(location)
                                        : update(requester, location, name, capacity, command.version()));
                    });
        });
    }

    private Mono<StorageLocation> update(RequesterValue requester, StorageLocation location,
            StorageLocationNameValue name, StorageCapacityValue capacity, long readVersion) {
        return storageLocationsRepository.update(location.change(name, capacity, readVersion))
                .flatMap(saved -> recordAuditUseCase.execute(RecordAuditCommand.forChangedRecord(AUDIT_ENTITY,
                                saved.id().toString(), AUDIT_ACTION, changed(location, saved), changed(saved, location),
                                requester.userId()))
                        .thenReturn(saved));
    }

    /**
     * The fields of {@code location} that differ in {@code other}: the audit keeps only what changed.
     */
    private static Map<String, Object> changed(StorageLocation location, StorageLocation other) {
        Map<String, Object> values = new HashMap<>();
        if (!location.name().equals(other.name())) {
            values.put("name", location.name().value());
        }
        if (!location.capacity().equals(other.capacity())) {
            values.put("capacity", location.capacity().value().toPlainString());
        }
        return values;
    }
}
