package co.hielosgm.conventions;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * NFR-MNT-001: layer package and class name rules of ADR-001, section 2 (Clean Architecture).
 *
 * <p>Every module lives in {@code <root>.<module>} and has the layers {@code model}, {@code port.in},
 * {@code port.out}, {@code usecase}, {@code adapter} and {@code controller}. The module {@code shared}
 * has no layers. Input ports end with {@code InPort} and declare a single method {@code execute}; output
 * ports end with {@code Port}. Dependency rules between modules and layers belong to NFR-MNT-002 and live in
 * {@link ModuleBoundaryRules}.
 */
final class LayerNamingRules {

    private static final Set<String> LAYERS = Set.of("model", "port", "usecase", "adapter", "controller");
    private static final Set<String> PORT_DIRECTIONS = Set.of("in", "out");
    private static final String SHARED_MODULE = "shared";
    private static final String IN_PORT = "InPort";
    private static final String PORT = "Port";
    private static final String EXECUTE = "execute";
    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";

    private LayerNamingRules() {
    }

    /**
     * Returns every naming rule for the modules found under the given root package.
     */
    static List<NamedRule> forRoot(String root) {
        return List.of(
                rule("layerPackages", root, "live in a known layer package",
                        type -> true, (location, type) -> location.hasKnownLayer()),
                rule("inPortSuffix", root, "name input port interfaces with the suffix InPort",
                        type -> type.isInterface(),
                        (location, type) -> !location.isInputPort() || type.getSimpleName().endsWith(IN_PORT)),
                rule("outPortSuffix", root, "name output port interfaces with the suffix Port, never InPort",
                        type -> type.isInterface(),
                        (location, type) -> !location.isPortDirection("out") || isOutputPortName(type)),
                rule("inPortSingleExecute", root, "declare a single abstract method named execute in input ports",
                        type -> type.isInterface(),
                        (location, type) -> !location.isInputPort() || hasSingleExecuteMethod(type)),
                rule("portDataSuffix", root, "name input port data with Command, Query or Result",
                        type -> !type.isInterface(),
                        (location, type) -> !location.isInputPort()
                                || endsWithAny(type, "Command", "Query", "Result")),
                rule("useCaseNaming", root, "name use cases with UseCase and implement an input Port",
                        type -> true,
                        (location, type) -> !location.isLayer("usecase")
                                || type.getSimpleName().endsWith("UseCase") && implementsPort(type, root, "in")),
                rule("adapterNaming", root, "name output port implementations with Adapter, and only those",
                        type -> true,
                        (location, type) -> implementsPort(type, root, "out") == isAdapter(location, type)),
                rule("persistenceNaming", root, "keep only adapters and Row classes in adapter.persistence",
                        type -> true,
                        (location, type) -> !location.isPersistenceAdapter()
                                || endsWithAny(type, "Adapter", "Row")),
                rule("controllerNaming", root, "name REST controllers with Controller inside the controller layer",
                        LayerNamingRules::isRestController,
                        (location, type) -> location.isLayer("controller")
                                && type.getSimpleName().endsWith("Controller")),
                rule("controllerDataSuffix", root, "name controller DTOs with Request or Response",
                        type -> !isRestController(type),
                        (location, type) -> !location.isLayer("controller")
                                || endsWithAny(type, "Request", "Response")),
                rule("suffixPlacement", root, "use each layer suffix only in its layer",
                        type -> true, LayerNamingRules::suffixMatchesLayer),
                rule("noServiceSuffix", root, "not use the suffix Service",
                        type -> true, (location, type) -> !type.getSimpleName().endsWith("Service")));
    }

    private static NamedRule rule(String id, String root, String description, Predicate<JavaClass> appliesTo,
            NameCondition condition) {
        DescribedPredicate<JavaClass> selected = DescribedPredicate.describe(
                "top-level classes under " + root,
                type -> type.isTopLevelClass() && type.getPackageName().startsWith(root)
                        && !type.getSimpleName().equals("package-info") && appliesTo.test(type));
        ArchCondition<JavaClass> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                LayerLocation location = LayerLocation.of(type, root);
                boolean satisfied = condition.test(location, type);
                events.add(new SimpleConditionEvent(type, satisfied,
                        type.getName() + " does not " + description + " [" + id + "]"));
            }
        };
        return new NamedRule(id, classes().that(selected).should(check).allowEmptyShould(true));
    }

    private static boolean isRestController(JavaClass type) {
        return type.isAnnotatedWith(REST_CONTROLLER);
    }

    private static boolean isAdapter(LayerLocation location, JavaClass type) {
        return location.isLayer("adapter") && type.getSimpleName().endsWith("Adapter");
    }

    private static boolean endsWithAny(JavaClass type, String... suffixes) {
        return Arrays.stream(suffixes).anyMatch(type.getSimpleName()::endsWith);
    }

    private static boolean implementsPort(JavaClass type, String root, String direction) {
        return type.getRawInterfaces().stream().anyMatch(candidate -> {
            LayerLocation location = LayerLocation.of(candidate, root);
            return location.isPortDirection(direction) && candidate.getSimpleName().endsWith(PORT);
        });
    }

    private static boolean isOutputPortName(JavaClass type) {
        String name = type.getSimpleName();
        return name.endsWith(PORT) && !name.endsWith(IN_PORT);
    }

    /**
     * An input port is one action: exactly one declared method, abstract and named execute.
     */
    private static boolean hasSingleExecuteMethod(JavaClass type) {
        Set<JavaMethod> methods = type.getMethods();
        return methods.size() == 1 && methods.stream()
                .allMatch(method -> method.getName().equals(EXECUTE)
                        && method.getModifiers().contains(JavaModifier.ABSTRACT));
    }

    private static boolean suffixMatchesLayer(LayerLocation location, JavaClass type) {
        String name = type.getSimpleName();
        if (name.endsWith("UseCase")) {
            return location.isLayer("usecase");
        }
        if (name.endsWith("Controller")) {
            return location.isLayer("controller");
        }
        if (name.endsWith("Adapter")) {
            return location.isLayer("adapter");
        }
        if (name.endsWith(IN_PORT)) {
            return location.isInputPort();
        }
        if (name.endsWith(PORT)) {
            return location.isPort();
        }
        if (endsWithAny(type, "Command", "Query", "Result")) {
            return location.isInputPort();
        }
        if (endsWithAny(type, "Request", "Response")) {
            return location.isLayer("controller");
        }
        if (name.endsWith("Row")) {
            return location.isPersistenceAdapter();
        }
        return true;
    }

    /**
     * A naming rule with the identifier the tests report.
     */
    record NamedRule(String id, ArchRule rule) {
    }

    /**
     * Checks one class against its position in the module layers.
     */
    @FunctionalInterface
    private interface NameCondition {

        boolean test(LayerLocation location, JavaClass type);
    }

    /**
     * Position of a class relative to the root package: module, layer and the packages below the layer.
     */
    private record LayerLocation(List<String> segments) {

        static LayerLocation of(JavaClass type, String root) {
            String packageName = type.getPackageName();
            if (!packageName.startsWith(root + ".")) {
                return new LayerLocation(List.of());
            }
            List<String> segments = List.of(packageName.substring(root.length() + 1).split("\\."));
            if (segments.getFirst().equals(SHARED_MODULE)) {
                return new LayerLocation(List.of());
            }
            return new LayerLocation(segments);
        }

        boolean hasKnownLayer() {
            if (segments.size() < 2) {
                return true;
            }
            if (!LAYERS.contains(layer())) {
                return false;
            }
            return !layer().equals("port") || segments.size() >= 3 && PORT_DIRECTIONS.contains(segments.get(2));
        }

        boolean isLayer(String name) {
            return segments.size() >= 2 && layer().equals(name);
        }

        boolean isPort() {
            return isPortDirection("in") || isPortDirection("out");
        }

        boolean isInputPort() {
            return isPortDirection("in");
        }

        boolean isPortDirection(String direction) {
            return isLayer("port") && segments.size() >= 3 && segments.get(2).equals(direction);
        }

        boolean isPersistenceAdapter() {
            return isLayer("adapter") && segments.size() >= 3 && segments.get(2).equals("persistence");
        }

        private String layer() {
            return segments.get(1);
        }
    }
}
