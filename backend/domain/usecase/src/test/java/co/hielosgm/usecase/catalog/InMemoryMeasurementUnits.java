package co.hielosgm.usecase.catalog;

import co.hielosgm.model.catalog.entity.MeasurementUnit;
import co.hielosgm.model.catalog.enums.MeasurementUnitStatus;
import co.hielosgm.model.catalog.exception.MeasurementUnitNameTakenException;
import co.hielosgm.model.catalog.exception.MeasurementUnitSymbolTakenException;
import co.hielosgm.model.catalog.gateways.repository.MeasurementUnitRepository;
import co.hielosgm.model.catalog.value.MeasurementUnitNameValue;
import co.hielosgm.model.catalog.value.MeasurementUnitSymbolValue;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * FR-CAT-004: a double of the measurement units table: names and symbols unique in each organization
 * without regard to capital letters, ids given on create, the version checked on update and every query
 * filtered by organization. It records which units were locked to assign or to delete.
 */
public final class InMemoryMeasurementUnits implements MeasurementUnitRepository {

    public final List<MeasurementUnit> saved = new ArrayList<>();
    public final List<UUID> lockedToAssign = new ArrayList<>();
    public final List<UUID> lockedToDelete = new ArrayList<>();
    private int nextId = 1;

    public MeasurementUnit add(UUID organizationId, String name, String symbol, MeasurementUnitStatus status,
            long version) {
        MeasurementUnit unit = new MeasurementUnit(
                UUID.fromString("00000000-0000-0000-0000-f%011d".formatted(nextId++)),
                organizationId, new MeasurementUnitNameValue(name), new MeasurementUnitSymbolValue(symbol), status,
                version);
        saved.add(unit);
        return unit;
    }

    @Override
    public Flux<MeasurementUnit> findByOrganization(UUID organizationId) {
        return Flux.defer(() -> Flux.fromStream(saved.stream()
                .filter(unit -> unit.organizationId().equals(organizationId))
                .sorted(Comparator.comparing(unit -> unit.name().value().toLowerCase(Locale.ROOT)))));
    }

    @Override
    public Mono<MeasurementUnit> findInOrganization(UUID organizationId, UUID unitId) {
        return Mono.defer(() -> Mono.justOrEmpty(saved.stream()
                .filter(unit -> unit.organizationId().equals(organizationId) && unit.id().equals(unitId))
                .findFirst()));
    }

    @Override
    public Mono<MeasurementUnit> findToAssign(UUID organizationId, UUID unitId) {
        return findInOrganization(organizationId, unitId).doOnNext(unit -> lockedToAssign.add(unit.id()));
    }

    @Override
    public Mono<MeasurementUnit> findToDelete(UUID organizationId, UUID unitId) {
        return findInOrganization(organizationId, unitId).doOnNext(unit -> lockedToDelete.add(unit.id()));
    }

    @Override
    public Mono<MeasurementUnit> create(MeasurementUnit unit) {
        return Mono.defer(() -> taken(unit).orElseGet(() -> Mono.just(
                add(unit.organizationId(), unit.name().value(), unit.symbol().value(), unit.status(), 0))));
    }

    @Override
    public Mono<MeasurementUnit> update(MeasurementUnit unit) {
        return Mono.defer(() -> taken(unit).orElseGet(() -> {
            MeasurementUnit current = saved.stream().filter(other -> other.id().equals(unit.id())).findFirst()
                    .orElseThrow();
            if (current.version() != unit.version()) {
                return Mono.error(new IllegalStateException("version changed"));
            }
            MeasurementUnit updated = unit.change(unit.name(), unit.symbol(), unit.status(), unit.version() + 1);
            saved.set(saved.indexOf(current), updated);
            return Mono.just(updated);
        }));
    }

    @Override
    public Mono<Void> delete(MeasurementUnit unit) {
        return Mono.fromRunnable(() -> saved.removeIf(other -> other.id().equals(unit.id())));
    }

    private Optional<Mono<MeasurementUnit>> taken(MeasurementUnit unit) {
        if (repeats(unit, other -> other.name().value())) {
            return Optional.of(Mono.error(new MeasurementUnitNameTakenException()));
        }
        if (repeats(unit, other -> other.symbol().value())) {
            return Optional.of(Mono.error(new MeasurementUnitSymbolTakenException()));
        }
        return Optional.empty();
    }

    private boolean repeats(MeasurementUnit unit, Function<MeasurementUnit, String> field) {
        return saved.stream().anyMatch(other -> other.organizationId().equals(unit.organizationId())
                && !other.id().equals(unit.id())
                && field.apply(other).equalsIgnoreCase(field.apply(unit)));
    }
}
