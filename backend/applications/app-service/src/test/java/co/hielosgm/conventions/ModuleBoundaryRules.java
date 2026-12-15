package co.hielosgm.conventions;

import static co.hielosgm.conventions.ScaffoldLocation.DRIVEN_ADAPTER;
import static co.hielosgm.conventions.ScaffoldLocation.ENTRY_POINT;
import static co.hielosgm.conventions.ScaffoldLocation.GATEWAYS;
import static co.hielosgm.conventions.ScaffoldLocation.MODEL;
import static co.hielosgm.conventions.ScaffoldLocation.SHARED_MODULE;
import static co.hielosgm.conventions.ScaffoldLocation.USE_CASE;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * NFR-MNT-002: dependency rules between business modules and between the layers of ADR-004.
 *
 * <p>The business module is the package below each layer ({@code model.sales}, {@code usecase.sales},
 * {@code drivenadapter.r2dbc.sales}). Modules must be listed in ADR-001, section 1, and never form
 * cycles. The public API of a module is its use cases with their data, plus the entities of its model
 * that those use cases return; only use cases and entry points of another module may use them. Each
 * layer may have its own package {@code shared} ({@code model.shared}, {@code usecase.shared},
 * {@code drivenadapter.<technology>.shared}, {@code entrypoint.<technology>.shared}) to reuse pieces
 * inside that layer (ADR-005): it follows the direction of the layers and never uses a business module,
 * so every module of the layer may use it without cycles. Inside the project, each layer
 * only depends on the layers and libraries that ADR-004 allows; the Gradle subprojects enforce the
 * same direction when compiling, and this rule also covers the samples, which share one source set.
 */
final class ModuleBoundaryRules {

    /** Business modules of ADR-001, section 1. A new module needs an ADR change first. */
    private static final Set<String> MODULES = Set.of("access", "organization", "catalog", "customer",
            "purchasing", "costing", "inventory", "production", "sales", "finance", "migration", "reporting",
            "audit", "idempotency");

    /** Project layers that each layer may use; config may use all of them. */
    private static final Map<String, Set<String>> ALLOWED_LAYERS = Map.of(
            MODEL, Set.of(MODEL),
            GATEWAYS, Set.of(MODEL, GATEWAYS),
            USE_CASE, Set.of(MODEL, GATEWAYS, USE_CASE),
            DRIVEN_ADAPTER, Set.of(MODEL, GATEWAYS, DRIVEN_ADAPTER),
            ENTRY_POINT, Set.of(MODEL, USE_CASE, ENTRY_POINT));

    /** Library packages that each layer may use; the other layers may use any library. */
    private static final Map<String, List<String>> ALLOWED_LIBRARIES = Map.of(
            MODEL, List.of("java."),
            GATEWAYS, List.of("java.", "reactor."),
            USE_CASE, List.of("java.", "reactor.", "org.springframework.transaction.annotation."));

    /** Layers of another module that use cases and entry points may use: its public API. */
    private static final Set<String> PUBLIC_LAYERS = Set.of(USE_CASE, MODEL);
    private static final Set<String> CALLER_LAYERS = Set.of(USE_CASE, ENTRY_POINT);

    private ModuleBoundaryRules() {
    }

    /**
     * Returns every module boundary rule for the classes found under the given root package.
     */
    static List<LayerNamingRules.NamedRule> forRoot(String root) {
        return List.of(
                classRule("knownModules", root, "live in a module listed in ADR-001",
                        type -> knownModule(ScaffoldLocation.of(type, root))),
                dependencyRule("modulePublicApi", root,
                        "use other modules only through their use cases and the entities they return",
                        ModuleBoundaryRules::publicApiUsed),
                new LayerNamingRules.NamedRule("moduleCycles",
                        SlicesRuleDefinition.slices().assignedFrom(modulesOf(root))
                                .should().beFreeOfCycles()
                                .allowEmptyShould(true)),
                dependencyRule("layerDependencies", root, "only use the layers that ADR-004 allows",
                        ModuleBoundaryRules::layerAllowed),
                dependencyRule("layerLibraries", root, "only use the libraries that ADR-004 allows",
                        ModuleBoundaryRules::libraryAllowed),
                dependencyRule("sharedIndependence", root, "keep the shared packages free of business modules",
                        (source, target) -> !source.isShared() || !target.inProject() || target.isShared()));
    }

    private static boolean knownModule(ScaffoldLocation location) {
        if (location.module() == null) {
            return true;
        }
        return location.isShared() || MODULES.contains(location.module());
    }

    private static boolean publicApiUsed(ScaffoldLocation source, ScaffoldLocation target) {
        if (source.module() == null || target.module() == null || source.isShared() || target.isShared()
                || target.isSameModule(source)) {
            return true;
        }
        return CALLER_LAYERS.contains(source.layer()) && PUBLIC_LAYERS.contains(target.layer());
    }

    private static boolean layerAllowed(ScaffoldLocation source, ScaffoldLocation target) {
        if (!target.inProject() || source.layer() == null || target.layer() == null) {
            return true;
        }
        Set<String> allowed = ALLOWED_LAYERS.get(source.layer());
        return allowed == null || allowed.contains(target.layer());
    }

    private static boolean libraryAllowed(ScaffoldLocation source, ScaffoldLocation target) {
        if (target.inProject() || source.layer() == null) {
            return true;
        }
        List<String> allowed = ALLOWED_LIBRARIES.get(source.layer());
        return allowed == null || allowed.stream().anyMatch(target.className()::startsWith);
    }

    /**
     * Puts the classes of each business module, in every layer, in one slice; the rest is ignored.
     */
    private static SliceAssignment modulesOf(String root) {
        return new SliceAssignment() {
            @Override
            public SliceIdentifier getIdentifierOf(JavaClass type) {
                ScaffoldLocation location = ScaffoldLocation.of(type, root);
                if (!location.inProject() || location.module() == null || location.isShared()) {
                    return SliceIdentifier.ignore();
                }
                return SliceIdentifier.of("module " + location.module());
            }

            @Override
            public String getDescription() {
                return "business modules under " + root + " (except " + SHARED_MODULE + ")";
            }
        };
    }

    private static LayerNamingRules.NamedRule classRule(String id, String root, String description,
            Predicate<JavaClass> condition) {
        ArchCondition<JavaClass> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                events.add(new SimpleConditionEvent(type, condition.test(type),
                        type.getName() + " does not " + description + " [" + id + "]"));
            }
        };
        return new LayerNamingRules.NamedRule(id,
                classes().that(underRoot(root)).should(check).allowEmptyShould(true));
    }

    private static LayerNamingRules.NamedRule dependencyRule(String id, String root, String description,
            DependencyCondition condition) {
        ArchCondition<JavaClass> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                ScaffoldLocation source = ScaffoldLocation.of(type, root);
                for (Dependency dependency : type.getDirectDependenciesFromSelf()) {
                    JavaClass targetType = dependency.getTargetClass().getBaseComponentType();
                    if (targetType.isPrimitive()) {
                        continue;
                    }
                    boolean satisfied = condition.test(source, ScaffoldLocation.of(targetType, root));
                    events.add(new SimpleConditionEvent(dependency, satisfied,
                            dependency.getDescription() + " breaks: " + description + " [" + id + "]"));
                }
            }
        };
        return new LayerNamingRules.NamedRule(id,
                classes().that(underRoot(root)).should(check).allowEmptyShould(true));
    }

    private static DescribedPredicate<JavaClass> underRoot(String root) {
        return DescribedPredicate.describe("classes under " + root,
                type -> type.getPackageName().equals(root) || type.getPackageName().startsWith(root + "."));
    }

    /**
     * Checks one dependency from the position of its source class to the position of its target class.
     */
    @FunctionalInterface
    private interface DependencyCondition {

        boolean test(ScaffoldLocation source, ScaffoldLocation target);
    }
}
