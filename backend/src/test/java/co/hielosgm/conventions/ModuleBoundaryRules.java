package co.hielosgm.conventions;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * NFR-MNT-002: dependency rules between modules and between layers of ADR-001, sections 1 and 2.
 *
 * <p>Every module lives in {@code <root>.<module>}. Modules only use the input ports of other
 * modules and the module {@code shared}, never form cycles, and must be listed in ADR-001. Inside a
 * module, each layer only depends on the layers and libraries that the ADR-001 table allows.
 */
final class ModuleBoundaryRules {

    /** Module packages of ADR-001, section 1. A new module needs an ADR change first. */
    private static final Set<String> MODULES = Set.of("access", "organization", "catalog", "customer",
            "purchasing", "costing", "inventory", "production", "sales", "finance", "migration", "reporting",
            "audit", "idempotency", "shared");
    private static final String SHARED_MODULE = "shared";
    private static final String INPUT_PORT = "port.in";

    /** Project layers that each layer may use: ADR-001, section 2, column "may depend on". */
    private static final Map<String, Set<String>> ALLOWED_LAYERS = Map.of(
            "model", Set.of("model"),
            INPUT_PORT, Set.of("model", INPUT_PORT),
            "port.out", Set.of("model", "port.out"),
            "usecase", Set.of("model", INPUT_PORT, "port.out", "usecase"),
            "adapter", Set.of("model", "port.out", "adapter"),
            "controller", Set.of("model", INPUT_PORT, "controller"));

    /** Library packages that each layer must not use: ADR-001, section 2, column "may not depend on". */
    private static final List<String> WEB_AND_R2DBC = List.of("org.springframework.web.", "org.springframework.http.",
            "io.r2dbc.", "org.springframework.r2dbc.", "org.springframework.data.r2dbc.",
            "org.springframework.data.relational.");
    private static final Map<String, List<String>> FORBIDDEN_LIBRARIES = Map.of(
            INPUT_PORT, WEB_AND_R2DBC,
            "port.out", WEB_AND_R2DBC,
            "usecase", WEB_AND_R2DBC);

    /** Layers that, like the module shared, only depend on Java. */
    private static final Set<String> JAVA_ONLY_LAYERS = Set.of("model", SHARED_MODULE);

    private ModuleBoundaryRules() {
    }

    /**
     * Returns every module boundary rule for the modules found under the given root package.
     */
    static List<LayerNamingRules.NamedRule> forRoot(String root) {
        return List.of(
                classRule("knownModules", root, "live in a module listed in ADR-001",
                        type -> {
                            Location location = Location.of(type, root);
                            return location.module() == null || MODULES.contains(location.module());
                        }),
                dependencyRule("modulePublicApi", root, "use other modules only through their input ports",
                        (source, target) -> target.module() == null || target.isSameModule(source)
                                || target.isShared() || INPUT_PORT.equals(target.layer())),
                new LayerNamingRules.NamedRule("moduleCycles",
                        SlicesRuleDefinition.slices().matching(root + ".(*)..")
                                .namingSlices("module $1")
                                .should().beFreeOfCycles()
                                .allowEmptyShould(true)),
                dependencyRule("layerDependencies", root, "only use the layers that ADR-001 allows",
                        ModuleBoundaryRules::layerAllowed),
                dependencyRule("layerLibraries", root, "only use the libraries that ADR-001 allows",
                        ModuleBoundaryRules::libraryAllowed),
                dependencyRule("sharedIndependence", root, "keep the module shared free of domain modules",
                        (source, target) -> !source.isShared() || !target.isInProject() || target.isShared()));
    }

    private static boolean layerAllowed(Location source, Location target) {
        if (!target.isInProject() || target.isShared() || source.layer() == null || target.layer() == null) {
            return true;
        }
        Set<String> allowed = ALLOWED_LAYERS.get(source.layer());
        return allowed == null || allowed.contains(target.layer());
    }

    private static boolean libraryAllowed(Location source, Location target) {
        if (target.isInProject()) {
            return true;
        }
        String layer = source.isShared() ? SHARED_MODULE : source.layer();
        if (layer == null) {
            return true;
        }
        String targetName = target.className();
        if (JAVA_ONLY_LAYERS.contains(layer)) {
            return targetName.startsWith("java.");
        }
        return FORBIDDEN_LIBRARIES.getOrDefault(layer, List.of()).stream().noneMatch(targetName::startsWith);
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
                Location source = Location.of(type, root);
                for (Dependency dependency : type.getDirectDependenciesFromSelf()) {
                    JavaClass targetType = dependency.getTargetClass().getBaseComponentType();
                    if (targetType.isPrimitive()) {
                        continue;
                    }
                    boolean satisfied = condition.test(source, Location.of(targetType, root));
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

        boolean test(Location source, Location target);
    }

    /**
     * Position of a class relative to the root package. Module and layer are {@code null} when the
     * class is outside the modules (a library, or the root package itself). The layer is also
     * {@code null} in the module shared, directly in a module package, and in unknown layer packages,
     * which LayerNamingRules already rejects.
     */
    private record Location(String className, boolean isInProject, String module, String layer) {

        static Location of(JavaClass type, String root) {
            String packageName = type.getPackageName();
            if (!packageName.startsWith(root + ".")) {
                return new Location(type.getName(), packageName.equals(root), null, null);
            }
            String[] segments = packageName.substring(root.length() + 1).split("\\.");
            return new Location(type.getName(), true, segments[0], layerOf(segments));
        }

        private static String layerOf(String[] segments) {
            if (segments.length < 2 || segments[0].equals(SHARED_MODULE)) {
                return null;
            }
            if (!segments[1].equals("port")) {
                return ALLOWED_LAYERS.containsKey(segments[1]) ? segments[1] : null;
            }
            if (segments.length < 3) {
                return null;
            }
            String port = "port." + segments[2];
            return ALLOWED_LAYERS.containsKey(port) ? port : null;
        }

        boolean isShared() {
            return SHARED_MODULE.equals(module);
        }

        boolean isSameModule(Location other) {
            return module != null && module.equals(other.module());
        }
    }
}
