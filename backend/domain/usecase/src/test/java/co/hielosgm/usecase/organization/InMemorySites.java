package co.hielosgm.usecase.organization;

import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.organization.gateways.repository.SiteRepository;
import co.hielosgm.model.organization.value.SiteNameValue;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-ORG-003: a double of the sites table: names unique in each organization without regard to capital
 * letters, ids given on create and the version checked on update.
 */
public final class InMemorySites implements SiteRepository {

    public final List<Site> saved = new ArrayList<>();
    private int nextId = 1;

    public Site add(UUID organizationId, String name, long version) {
        Site site = new Site(UUID.fromString("00000000-0000-0000-0000-%012d".formatted(nextId++)), organizationId,
                new SiteNameValue(name), SiteStatus.ACTIVE, version);
        saved.add(site);
        return site;
    }

    @Override
    public Flux<Site> findByOrganization(UUID organizationId) {
        return Flux.defer(() -> Flux.fromStream(saved.stream()
                .filter(site -> site.organizationId().equals(organizationId))
                .sorted(Comparator.comparing(site -> site.name().value().toLowerCase(Locale.ROOT)))));
    }

    @Override
    public Mono<Site> findInOrganization(UUID organizationId, UUID siteId) {
        return Mono.defer(() -> Mono.justOrEmpty(saved.stream()
                .filter(site -> site.organizationId().equals(organizationId) && site.id().equals(siteId))
                .findFirst()));
    }

    @Override
    public Mono<Site> create(Site site) {
        return Mono.defer(() -> {
            if (nameTaken(site)) {
                return Mono.error(new SiteNameTakenException());
            }
            return Mono.just(add(site.organizationId(), site.name().value(), 0));
        });
    }

    @Override
    public Mono<Site> update(Site site) {
        return Mono.defer(() -> {
            if (nameTaken(site)) {
                return Mono.error(new SiteNameTakenException());
            }
            Site current = saved.stream().filter(other -> other.id().equals(site.id())).findFirst().orElseThrow();
            if (current.version() != site.version()) {
                return Mono.error(new IllegalStateException("version changed"));
            }
            Site updated = new Site(site.id(), site.organizationId(), site.name(), site.status(), site.version() + 1);
            saved.set(saved.indexOf(current), updated);
            return Mono.just(updated);
        });
    }

    private boolean nameTaken(Site site) {
        return saved.stream().anyMatch(other -> other.organizationId().equals(site.organizationId())
                && !other.id().equals(site.id()) && other.name().sameAs(site.name()));
    }
}
