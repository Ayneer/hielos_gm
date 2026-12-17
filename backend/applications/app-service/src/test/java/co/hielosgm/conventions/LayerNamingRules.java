package co.hielosgm.conventions;

import static co.hielosgm.conventions.ScaffoldLocation.DRIVEN_ADAPTER;
import static co.hielosgm.conventions.ScaffoldLocation.ENTITY;
import static co.hielosgm.conventions.ScaffoldLocation.ENTRY_POINT;
import static co.hielosgm.conventions.ScaffoldLocation.ENUMS;
import static co.hielosgm.conventions.ScaffoldLocation.EXCEPTION;
import static co.hielosgm.conventions.ScaffoldLocation.GATEWAYS;
import static co.hielosgm.conventions.ScaffoldLocation.MODEL;
import static co.hielosgm.conventions.ScaffoldLocation.REPOSITORY;
import static co.hielosgm.conventions.ScaffoldLocation.REQUEST;
import static co.hielosgm.conventions.ScaffoldLocation.SERVICE;
import static co.hielosgm.conventions.ScaffoldLocation.USE_CASE;
import static co.hielosgm.conventions.ScaffoldLocation.UTILS;
import static co.hielosgm.conventions.ScaffoldLocation.VALUE;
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
import java.util.Locale;
import java.util.Set;

/**
 * NFR-MNT-001: package and class name rules of ADR-004 (Bancolombia scaffold).
 *
 * <p>Every class lives in a package of the scaffold (see {@link ScaffoldLocation}). The model of each
 * module is split by kind of piece (ADR-007): {@code entity} only holds records, {@code value} only
 * records named with {@code Value}, {@code value.utils} only final classes named with {@code Utils}
 * whose methods are all static, {@code enums} only enumerations and {@code exception} only
 * exceptions; its ports are interfaces, in {@code gateways.repository} named with {@code Repository}
 * and in {@code gateways.service} named with {@code Service}. The suffix {@code Service} is only
 * allowed there, and the old suffix {@code Gateway} is never used. A use case is a class
 * that ends with {@code UseCase} and has a single public method {@code execute}, in its own folder
 * named like it without the suffix ({@code usecase.access.signin.SignInUseCase}), next to its
 * {@code Command}, {@code Query} and {@code Result}; the implementations of a gateway end with
 * {@code Adapter}; entry points only hold a {@code RouterRest}, a {@code Handler} and, when the module
 * filters the requests, a {@code WebFilter} in the root of each module, its {@code Request} classes in
 * {@code request} and its {@code Response} classes in {@code response}. A field that holds one of these
 * collaborators keeps the suffix of its type ({@code UserRepository usersRepository}, {@code PasswordTokenService
 * tokensService}). The package {@code shared} of each layer (ADR-005) holds
 * helpers that need no layer suffix, but a class there that takes a suffix still follows its rule
 * and never takes the suffix of another layer. Dependency rules between modules and layers belong to
 * NFR-MNT-002 and live in {@link ModuleBoundaryRules}.
 */
final class LayerNamingRules {

    private static final String EXECUTE = "execute";
    private static final String R2DBC = "r2dbc";
    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    private static final Set<JavaModifier> GENERATED = Set.of(JavaModifier.SYNTHETIC, JavaModifier.BRIDGE);
    private static final List<String> REFERENCE_SUFFIXES =
            List.of("Repository", "Service", "UseCase", "Adapter", "Handler", "RouterRest");

    private LayerNamingRules() {
    }

    /**
     * Returns every naming rule for the classes found under the given root package.
     */
    static List<NamedRule> forRoot(String root) {
        return List.of(
                rule("layerPackages", root, "live in a package of the scaffold",
                        (location, type) -> location.knownPackage()),
                rule("modelPieces", root,
                        "keep records in entity and value (named Value), enums in enums and exceptions in exception",
                        LayerNamingRules::isModelPiece),
                rule("portNaming", root,
                        "declare ports as interfaces, named Repository in repository and Service in service",
                        LayerNamingRules::isPort),
                rule("useCaseNaming", root,
                        "name use case classes with UseCase, a single execute and no inner types, and their data"
                                + " with Command, Query or Result",
                        (location, type) -> !location.isLayer(USE_CASE) || isUseCaseOrData(location, type)),
                rule("useCaseFolder", root,
                        "keep each use case alone in a folder named like it, with its Command, Query and Result",
                        (location, type) -> !location.isLayer(USE_CASE) || location.isShared()
                                || !location.knownPackage() || isInOwnFolder(location, type)),
                rule("adapterNaming", root, "name gateway implementations with Adapter, and only those",
                        (location, type) -> implementsGateway(type, root) == isAdapter(location, type)),
                rule("persistenceNaming", root, "keep only adapters and Row classes in the R2DBC driven adapter",
                        (location, type) -> !isR2dbcAdapter(location) || location.isShared()
                                || endsWithAny(type, "Adapter", "Row")),
                rule("entryPointNaming", root,
                        "use RouterRest, Handler, WebFilter, Request and Response in entry points, never"
                                + " @RestController",
                        (location, type) -> !type.isAnnotatedWith(REST_CONTROLLER)
                                && (!location.isLayer(ENTRY_POINT) || location.isShared()
                                        || endsWithAny(type, "RouterRest", "Handler", "WebFilter", "Request",
                                                "Response"))),
                rule("entryPointFolders", root,
                        "keep RouterRest, Handler and WebFilter in the module root, Request in request and Response"
                                + " in response",
                        LayerNamingRules::isInEntryPointFolder),
                rule("suffixPlacement", root, "use each layer suffix only in its layer",
                        LayerNamingRules::suffixMatchesLayer),
                rule("referenceNaming", root,
                        "name each field that holds a Repository, Service, UseCase, Adapter, Handler or RouterRest"
                                + " with the same suffix",
                        (location, type) -> referencesKeepTheirSuffix(type)));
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

    private static boolean isModelPiece(ScaffoldLocation location, JavaClass type) {
        if (!location.isLayer(MODEL) || !location.knownPackage()) {
            return true;
        }
        return switch (location.piece()) {
            case ENTITY -> type.isRecord();
            case VALUE -> type.isRecord() && type.getSimpleName().endsWith("Value");
            case UTILS -> isUtilityClass(type);
            case ENUMS -> type.isEnum();
            case EXCEPTION -> type.isAssignableTo(Throwable.class);
            default -> false;
        };
    }

    private static boolean isInEntryPointFolder(ScaffoldLocation location, JavaClass type) {
        if (!location.isLayer(ENTRY_POINT) || location.isShared() || !location.knownPackage()) {
            return true;
        }
        if (location.piece() == null) {
            return endsWithAny(type, "RouterRest", "Handler", "WebFilter");
        }
        return type.getSimpleName().endsWith(REQUEST.equals(location.piece()) ? "Request" : "Response");
    }

    private static boolean isPort(ScaffoldLocation location, JavaClass type) {
        if (!location.isLayer(GATEWAYS) || !location.knownPackage()) {
            return true;
        }
        String suffix = REPOSITORY.equals(location.piece()) ? "Repository" : "Service";
        return type.isInterface() && type.getSimpleName().endsWith(suffix);
    }

    private static boolean isUseCaseOrData(ScaffoldLocation location, JavaClass type) {
        if (type.getSimpleName().endsWith("UseCase")) {
            return !type.isInterface() && hasSingleExecuteMethod(type) && declaresNoTypes(type);
        }
        return location.isShared() || endsWithAny(type, "Command", "Query", "Result");
    }

    /**
     * A helper of the values: a final class named with Utils that cannot be created and only has static
     * methods.
     */
    private static boolean isUtilityClass(JavaClass type) {
        return !type.isRecord() && !type.isInterface() && !type.isEnum()
                && type.getModifiers().contains(JavaModifier.FINAL)
                && type.getSimpleName().endsWith("Utils")
                && type.getConstructors().stream()
                        .allMatch(constructor -> constructor.getModifiers().contains(JavaModifier.PRIVATE))
                && type.getMethods().stream()
                        .filter(method -> method.getModifiers().stream().noneMatch(GENERATED::contains))
                        .allMatch(method -> method.getModifiers().contains(JavaModifier.STATIC));
    }

    /**
     * Each use case has its own folder, named like it without the suffix and in lower case; its folder
     * holds only that use case and its data.
     */
    private static boolean isInOwnFolder(ScaffoldLocation location, JavaClass type) {
        List<JavaClass> useCases = type.getPackage().getClasses().stream()
                .filter(JavaClass::isTopLevelClass)
                .filter(other -> other.getSimpleName().endsWith("UseCase"))
                .toList();
        if (useCases.size() != 1) {
            return false;
        }
        String name = useCases.getFirst().getSimpleName();
        String folder = name.substring(0, name.length() - "UseCase".length()).toLowerCase(Locale.ROOT);
        return folder.equals(location.piece());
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

    /**
     * A use case only coordinates: the data it needs are value objects of the model or its Command,
     * Query and Result, never a type declared inside it (ADR-007).
     */
    private static boolean declaresNoTypes(JavaClass type) {
        return type.reflect().getDeclaredClasses().length == 0;
    }

    private static boolean isAdapter(ScaffoldLocation location, JavaClass type) {
        return location.isLayer(DRIVEN_ADAPTER) && type.getSimpleName().endsWith("Adapter");
    }

    /**
     * A field that holds a collaborator ends with the suffix of its type, so that two collaborators
     * about the same thing can live together and say what they are, for example
     * {@code tokensRepository} and {@code tokensService}.
     */
    private static boolean referencesKeepTheirSuffix(JavaClass type) {
        return type.getFields().stream()
                .filter(field -> !field.getModifiers().contains(JavaModifier.STATIC))
                .filter(field -> field.getModifiers().stream().noneMatch(GENERATED::contains))
                .allMatch(field -> REFERENCE_SUFFIXES.stream()
                        .filter(field.getRawType().getSimpleName()::endsWith)
                        .findFirst()
                        .map(field.getName()::endsWith)
                        .orElse(true));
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
        if (type.getSimpleName().endsWith("Repository")) {
            return location.isPiece(GATEWAYS, REPOSITORY);
        }
        if (type.getSimpleName().endsWith("Service")) {
            return location.isPiece(GATEWAYS, SERVICE);
        }
        if (type.getSimpleName().endsWith("Value")) {
            return location.isPiece(MODEL, VALUE);
        }
        if (type.getSimpleName().endsWith("Gateway")) {
            return false;
        }
        if (type.getSimpleName().endsWith("Adapter")) {
            return location.isLayer(DRIVEN_ADAPTER);
        }
        if (type.getSimpleName().endsWith("Row")) {
            return isR2dbcAdapter(location);
        }
        if (endsWithAny(type, "RouterRest", "Handler", "WebFilter", "Request", "Response")) {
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
