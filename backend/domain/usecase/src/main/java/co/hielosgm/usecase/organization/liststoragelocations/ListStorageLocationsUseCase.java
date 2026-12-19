package co.hielosgm.usecase.organization.liststoragelocations;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.model.shared.value.RoleAssignmentValue;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsQuery;
import co.hielosgm.usecase.catalog.listmeasurementunits.ListMeasurementUnitsUseCase;
import co.hielosgm.usecase.organization.findsite.FindSiteQuery;
import co.hielosgm.usecase.organization.findsite.FindSiteUseCase;
import java.util.function.Function;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

/**
 * FR-ORG-002: the administrator reads the storage locations of the active site, ordered by name; those
 * of other sites never appear. Other roles arrive with FR-ACC-007. FR-CAT-004: each one comes with its
 * measurement unit, read once for the whole list from the catalog.
 */
@Transactional(readOnly = true)
public class ListStorageLocationsUseCase {

    /** FR-ORG-002: the role of the whole organization that this use case needs; this module decides it. */
    static final String REQUIRED_ROLE = RoleAssignmentValue.ADMINISTRATOR;

    private final StorageLocationRepository storageLocationsRepository;
    private final FindSiteUseCase findSiteUseCase;
    private final ListMeasurementUnitsUseCase listMeasurementUnitsUseCase;

    public ListStorageLocationsUseCase(StorageLocationRepository storageLocationsRepository,
            FindSiteUseCase findSiteUseCase, ListMeasurementUnitsUseCase listMeasurementUnitsUseCase) {
        this.storageLocationsRepository = storageLocationsRepository;
        this.findSiteUseCase = findSiteUseCase;
        this.listMeasurementUnitsUseCase = listMeasurementUnitsUseCase;
    }

    /**
     * Returns the storage locations of the active site.
     *
     * @return the storage locations ordered by name, each with its unit; {@code AccessDeniedException} if the
     *     requester is not the administrator, {@code ActiveSiteRequiredException} or {@code SiteNotFoundException} for
     *     a wrong active site
     */
    public Flux<ListStorageLocationsResult> execute(ListStorageLocationsQuery query) {
        return Flux.defer(() -> {
            RequesterValue requester = query.requester().requireOrganizationRole(REQUIRED_ROLE);
            return findSiteUseCase.execute(new FindSiteQuery(requester, query.siteId()))
                    .flatMapMany(site -> listMeasurementUnitsUseCase.execute(new ListMeasurementUnitsQuery(requester))
                            .collectMap(MeasurementUnit::id, Function.identity())
                            .flatMapMany(units -> storageLocationsRepository
                                    .findBySite(requester.organizationId(), site.id())
                                    .map(location -> new ListStorageLocationsResult(location,
                                            units.get(location.unitId())))));
        });
    }
}
