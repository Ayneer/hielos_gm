package co.hielosgm.usecase.organization.liststoragelocations;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

/**
 * FR-ORG-002: the administrator reads the storage locations of the active site, ordered by name; those
 * of other sites never appear. Other roles arrive with FR-ACC-007.
 */
@Transactional(readOnly = true)
public class ListStorageLocationsUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;

    public ListStorageLocationsUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
    }

    /**
     * Returns the storage locations of the active site.
     *
     * @return the storage locations ordered by name; {@code AccessDeniedException} if the requester is
     *     not the administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for
     *     a wrong active site
     */
    public Flux<StorageLocation> execute(ListStorageLocationsQuery query) {
        return Flux.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, query.siteId()))
                    .flatMapMany(site -> storageLocationsRepository.findBySite(requester.organizationId(),
                            site.id()));
        });
    }
}
