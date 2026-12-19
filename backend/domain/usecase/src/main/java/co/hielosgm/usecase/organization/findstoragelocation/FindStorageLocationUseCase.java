package co.hielosgm.usecase.organization.findstoragelocation;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.exception.StorageLocationNotFoundException;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: the administrator reads one storage location of the active site. From another site it
 * does not exist, as one that was never created.
 */
@Transactional(readOnly = true)
public class FindStorageLocationUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;

    public FindStorageLocationUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
    }

    /**
     * Returns the storage location of the active site.
     *
     * @return the storage location; {@code AccessDeniedException} if the requester is not the
     *     administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for a wrong
     *     active site, {@code StorageLocationNotFoundException} if it is not in the active site
     */
    public Mono<StorageLocation> execute(FindStorageLocationQuery query) {
        return Mono.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, query.siteId()))
                    .flatMap(site -> storageLocationsRepository.findInSite(requester.organizationId(), site.id(),
                            query.storageLocationId()))
                    .switchIfEmpty(Mono.error(() -> new StorageLocationNotFoundException(query.storageLocationId())));
        });
    }
}
