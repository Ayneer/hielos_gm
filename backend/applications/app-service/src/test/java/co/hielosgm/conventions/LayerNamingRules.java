package co.hielosgm.conventions;

import static co.hielosgm.conventions.ScaffoldLocation.DRIVEN_ADAPTER;
import static co.hielosgm.conventions.ScaffoldLocation.ENTRY_POINT;
import static co.hielosgm.conventions.ScaffoldLocation.GATEWAYS;
import static co.hielosgm.conventions.ScaffoldLocation.USE_CASE;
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

/**
 * NFR-MNT-001: package and class name rules of ADR-004 (Bancolombia scaffold).
 *
 * <p>Every class lives in {@code <root>.model.<module>}, {@code <root>.model.<module>.gateways},
 * {@code <root>.usecase.<module>}, {@code <root>.drivenadapter.<technology>.<module>},
 * {@code <root>.entrypoint.<technology>.<module>} or {@code <root>.config} (see {@link ScaffoldLocation}).
 * Gateways are interfaces that end with {@code Repository} or {@code Gateway}; a use case is a class
 * that ends with {@code UseCase} and has a single public method {@code execute}, next to its
 * {@code Command}, {@code Query} and {@code Result}; the implementations of a gateway end with
 * {@code Adapter}; entry points only hold a {@code RouterRest}, a {@code Handler} and their
 * {@code Request} and {@code Response}. The package {@code shared} of each layer (ADR-005) holds
 * helpers that need no layer suffix, but a class there that takes a suffix still follows its rule
 * and never takes the suffix of another layer. Dependency rules between modules and layers belong to
 * NFR-MNT-002 and live in {@link ModuleBoundaryRules}.
 */
final class LayerNamingRules {

    private static final String EXECUTE = "execute";
    private static final String R2DBC = "r2dbc";
    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    private static final Set<JavaModifier> GENERATED = Set.of(JavaModifier.SYNTHETIC, JavaModifier.BRIDGE);

    private LayerNamingRules() {
    }

    /**
     * Returns every naming rule for the classes found under the given root package.
     */
    static List<NamedRule> forRoot(String root) {
        return List.of(
                rule("layerPackages", root, "live in a package of the scaffold",
                        (location, type) -> location.knownPackage()),
                rule("gatewaySuffix", root, "declare gateways as interfaces named Repository or Gateway",
                        (location, type) -> !location.isLayer(GATEWAYS)
                                || type.isInterface() && endsWithAny(type, "Repository", "Gateway")),
                rule("useCaseNaming", root,
                        "name use case classes with UseCase and a single execute, and their data with Command,"
                                + " Query or Result",
                        (location, type) -> !location.isLayer(USE_CASE) || isUseCaseOrData(location, type)),
                rule("adapterNaming", root, "name gateway implementations with Adapter, and only those",
                        (location, type) -> implementsGateway(type, root) == isAdapter(location, type)),
                rule("persistenceNaming", root, "keep only adapters and Row classes in the R2DBC driven adapter",
                        (location, type) -> !isR2dbcAdapter(location) || location.isShared()
                                || endsWithAny(type, "Adapter", "Row")),
                rule("entryPointNaming", root,
                        "use RouterRest, Handler, Request and Response in entry points, never @RestController",
                        (location, type) -> !type.isAnnotatedWith(REST_CONTROLLER)
                                && (!location.isLayer(ENTRY_POINT) || location.isShared()
                                        || endsWithAny(type, "RouterRest", "Handler", "Request", "Response"))),
                rule("suffixPlacement", root, "use each layer suffix only in its layer",
                        LayerNamingRules::suffixMatchesLayer),
                rule("noServiceSuffix", root, "not use the suffix Service",
                        (location, type) -> !type.getSimpleName().endsWith("Service")));
    }

    private static NamedRule rule(String id, String root, String description, NameCondition condition) {
        DescribedPredicate<JavaClass> selected = DescribedPredicate.describe(
                "top-level classes under " + root,
                type -> type.isTopLevelClass() && type.getPackageName().startsWith(root)
                        && !type.getSimpleName().equals("package-info"));
        ArchCondition<JavaClass> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                boolean satisfied = condition.test(ScaffoldLocation.of(type, root), type);
                events.add(new SimpleConditionEvent(type, satisfied,
                        type.getName() + " does not " + description + " [" + id + "]"));
            }
        };
        return new NamedRule(id, classes().that(selected).should(check).allowEmptyShould(true));
    }

    private static boolean isUseCaseOrData(ScaffoldLocation location, JavaClass type) {
        if (type.getSimpleName().endsWith("UseCase")) {
            return !type.isInterface() && hasSingleExecuteMethod(type);
        }
        return location.isShared() || endsWithAny(type, "Command", "Query", "Result");
    }

    /**
     * A use case is one action: exactly one public method, named execute.
     */
    private static boolean hasSingleExecuteMethod(JavaClass type) {
        List<JavaMethod> publicMethods = type.getMethods().stream()
                .filter(method -> method.getModifiers().contains(JavaModifier.PUBLIC))
                .filter(method -> method.getModifiers().stream().noneMatch(GENERATED::contains))
                .toList();
        return publicMethods.size() == 1 && publicMethods.getFirst().getName().equals(EXECUTE);
    }

    private static boolean isAdapter(ScaffoldLocation location, JavaClass type) {
        return location.isLayer(DRIVEN_ADAPTER) && type.getSimpleName().endsWith("Adapter");
    }

    private static boolean isR2dbcAdapter(ScaffoldLocation location) {
        return location.isLayer(DRIVEN_ADAPTER) && R2DBC.equals(location.technology());
    }

    private static boolean endsWithAny(JavaClass type, String... suffixes) {
        return Arrays.stream(suffixes).anyMatch(type.getSimpleName()::endsWith);
    }

    private static boolean implementsGateway(JavaClass type, String root) {
        return type.getRawInterfaces().stream()
                .anyMatch(candidate -> ScaffoldLocation.of(candidate, root).isLayer(GATEWAYS));
    }

    private static boolean suffixMatchesLayer(ScaffoldLocation location, JavaClass type) {
        if (endsWithAny(type, "UseCase", "Command", "Query", "Result")) {
            return location.isLayer(USE_CASE);
        }
        if (endsWithAny(type, "Repository", "Gateway")) {
            return location.isLayer(GATEWAYS);
        }
        if (type.getSimpleName().endsWith("Adapter")) {
            return location.isLayer(DRIVEN_ADAPTER);
        }
        if (type.getSimpleName().endsWith("Row")) {
            return isR2dbcAdapter(location);
        }
        if (endsWithAny(type, "RouterRest", "Handler", "Request", "Response")) {
            return location.isLayer(ENTRY_POINT);
        }
        return !type.getSimpleName().endsWith("Controller");
    }

    /**
     * A naming rule with the identifier the tests report.
     */
    record NamedRule(String id, ArchRule rule) {
    }

    /**
     * Checks one class against its position in the packages of the scaffold.
     */
    @FunctionalInterface
    private interface NameCondition {

        boolean test(ScaffoldLocation location, JavaClass type);
    }
}
