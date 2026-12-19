package co.hielosgm.usecase.organization;

import co.hielosgm.model.organization.entity.StorageLocation;
import co.hielosgm.model.organization.gateways.repository.StorageLocationRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-002: a double of the storage locations table, where every query filters by organization and
 * site, as the real one does; FR-CAT-004: counting by unit filters only by organization.
 */
public final class InMemoryStorageLocations implements StorageLocationRepository {

    public final List<StorageLocation> saved = new ArrayList<>();
    private int nextId = 1;

    @Override
    public Flux<StorageLocation> findBySite(UUID organizationId, UUID siteId) {
        return Flux.defer(() -> Flux.fromStream(saved.stream()
                .filter(location -> location.organizationId().equals(organizationId)
                        && location.siteId().equals(siteId))
                .sorted(Comparator.comparing(location -> location.name().value().toLowerCase(Locale.ROOT)))));
    }

    @Override
    public Mono<StorageLocation> findInSite(UUID organizationId, UUID siteId, UUID storageLocationId) {
        return Mono.defer(() -> Mono.justOrEmpty(saved.stream()
                .filter(location -> location.organizationId().equals(organizationId)
                        && location.siteId().equals(siteId) && location.id().equals(storageLocationId))
                .findFirst()));
    }

    @Override
    public Mono<StorageLocation> create(StorageLocation location) {
        return Mono.fromSupplier(() -> {
            StorageLocation created = new StorageLocation(
                    UUID.fromString("00000000-0000-0000-0000-%012d".formatted(nextId++)), location.organizationId(),
                    location.siteId(), location.name(), location.unitId(), location.capacity(),
                    location.status(), location.version());
            saved.add(created);
            return created;
        });
    }

    @Override
    public Mono<Long> countByUnit(UUID organizationId, UUID unitId) {
        return Mono.fromSupplier(() -> saved.stream()
                .filter(location -> location.organizationId().equals(organizationId)
                        && location.unitId().equals(unitId))
                .count());
    }

    @Override
    public Mono<StorageLocation> update(StorageLocation location) {
        return Mono.defer(() -> {
            StorageLocation current = saved.stream().filter(other -> other.id().equals(location.id()))
                    .findFirst().orElseThrow();
            if (current.version() != location.version()) {
                return Mono.error(new IllegalStateException("version changed"));
            }
            StorageLocation updated = location.change(location.name(), location.unitId(), location.capacity(),
                    location.version() + 1);
            saved.set(saved.indexOf(current), updated);
            return Mono.just(updated);
        });
    }
}
