package co.hielosgm.usecase.organization.findstoragelocation;

import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitQuery;
import co.hielosgm.usecase.catalog.findmeasurementunit.FindMeasurementUnitUseCase;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: the administrator reads one storage location of the active site. From another site it
 * does not exist, as one that was never created. FR-CAT-004: it comes with its measurement unit.
 */
@Transactional(readOnly = true)
public class FindStorageLocationUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;
    private final FindMeasurementUnitUseCase findMeasurementUnitUseCase;

    public FindStorageLocationUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase, FindMeasurementUnitUseCase findMeasurementUnitUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
        this.findMeasurementUnitUseCase = findMeasurementUnitUseCase;
    }

    /**
     * Returns the storage location of the active site.
     *
     * @return the storage location with its unit; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for a wrong
     *     active site, {@code StorageLocationNotFoundException} if it is not in the active site
     */
    public Mono<FindStorageLocationResult> execute(FindStorageLocationQuery query) {
        return Mono.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, query.siteId()))
                    .flatMap(site -> storageLocationsRepository.findInSite(requester.organizationId(), site.id(),
                            query.storageLocationId()))
                    .switchIfEmpty(Mono.error(() -> new StorageLocationNotFoundException(query.storageLocationId())))
                    .flatMap(location -> findMeasurementUnitUseCase
                            .execute(new FindMeasurementUnitQuery(requester, location.unitId()))
                            .map(unit -> new FindStorageLocationResult(location, unit)));
        });
    }
}
