package co.hielosgm.conventions;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnitAccess;
import com.tngtech.archunit.core.domain.properties.CanBeAnnotated;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * NFR-DATA-002: transaction rules of ADR-001, sections 2 and 4.
 *
 * <p>The use case defines the transaction: every class {@code *UseCase} of the layer {@code usecase}
 * (ADR-004) is annotated with {@code @Transactional}, and driven adapters and entry points never are. The transaction
 * travels in the Reactor context of the flow, so nothing may subscribe to a {@code Mono} or a
 * {@code Flux} on its own: such a subscription would run outside the transaction. WebFlux is the one
 * that subscribes. The only exception is a startup task of the configuration ({@code ApplicationRunner}),
 * which waits once for its flow before the server takes requests (FR-ACC-009, ADR-006).
 */
final class TransactionRules {

    private static final List<String> TRANSACTIONAL = List.of(
            "org.springframework.transaction.annotation.Transactional", "jakarta.transaction.Transactional");
    private static final List<String> PUBLISHERS = List.of("reactor.core.publisher.Mono",
            "reactor.core.publisher.Flux");
    private static final Set<String> SUBSCRIBING_METHODS = Set.of("subscribe", "block", "blockOptional",
            "blockFirst", "blockLast", "toFuture", "toStream", "toIterable");
    private static final String STARTUP_RUNNER = "org.springframework.boot.ApplicationRunner";
    private static final Set<String> LAYERS_WITHOUT_TRANSACTION = Set.of(ScaffoldLocation.DRIVEN_ADAPTER,
            ScaffoldLocation.ENTRY_POINT);

    private TransactionRules() {
    }

    /**
     * Returns every transaction rule for the modules found under the given root package.
     */
    static List<LayerNamingRules.NamedRule> forRoot(String root) {
        return List.of(
                rule("useCaseTransactional", root, "annotate the use case class with @Transactional",
                        (type, layer) -> !isUseCase(type, layer) || isTransactional(type)
                                ? List.of() : List.of(type.getName())),
                rule("transactionOutsideUseCase", root, "keep @Transactional out of driven adapters and entry points",
                        TransactionRules::transactionalElements),
                rule("noOwnSubscription", root, "leave the subscription to WebFlux",
                        (type, layer) -> isStartupRunner(type, layer) ? List.of() : ownSubscriptions(type)));
    }

    /**
     * FR-ACC-009 (ADR-006): a startup task of the configuration runs once, before the server takes
     * requests, and may wait for its flow; nothing else may.
     */
    private static boolean isStartupRunner(JavaClass type, String layer) {
        return ScaffoldLocation.CONFIG.equals(layer) && type.isAssignableTo(STARTUP_RUNNER);
    }

    private static boolean isUseCase(JavaClass type, String layer) {
        return ScaffoldLocation.USE_CASE.equals(layer) && !type.isInterface()
                && type.getSimpleName().endsWith("UseCase");
    }

    private static List<String> transactionalElements(JavaClass type, String layer) {
        List<String> found = new ArrayList<>();
        if (layer == null || !LAYERS_WITHOUT_TRANSACTION.contains(layer)) {
            return found;
        }
        if (isTransactional(type)) {
            found.add(type.getName());
        }
        type.getMethods().stream()
                .filter(TransactionRules::isTransactional)
                .forEach(method -> found.add(method.getFullName()));
        return found;
    }

    private static List<String> ownSubscriptions(JavaClass type) {
        List<JavaCodeUnitAccess<?>> accesses = new ArrayList<>(type.getMethodCallsFromSelf());
        accesses.addAll(type.getMethodReferencesFromSelf());
        return accesses.stream()
                .filter(access -> SUBSCRIBING_METHODS.contains(access.getName()))
                .filter(access -> PUBLISHERS.stream().anyMatch(access.getTargetOwner()::isAssignableTo))
                .map(JavaCodeUnitAccess::getDescription)
                .toList();
    }

    private static boolean isTransactional(CanBeAnnotated element) {
        return TRANSACTIONAL.stream()
                .anyMatch(name -> element.isAnnotatedWith(name) || element.isMetaAnnotatedWith(name));
    }

    private static LayerNamingRules.NamedRule rule(String id, String root, String description, Finder finder) {
        ArchCondition<JavaClass> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                List<String> violations = finder.find(type, ScaffoldLocation.of(type, root).layer());
                if (violations.isEmpty()) {
                    events.add(SimpleConditionEvent.satisfied(type, type.getName() + " does " + description));
                }
                violations.forEach(violation -> events.add(SimpleConditionEvent.violated(type,
                        violation + " does not " + description + " [" + id + "]")));
            }
        };
        DescribedPredicate<JavaClass> underRoot = DescribedPredicate.describe("classes under " + root,
                type -> type.getPackageName().equals(root) || type.getPackageName().startsWith(root + "."));
        return new LayerNamingRules.NamedRule(id, classes().that(underRoot).should(check).allowEmptyShould(true));
    }


    /**
     * Finds the elements of a class that break a rule, given the layer of the class.
     */
    @FunctionalInterface
    private interface Finder {

        List<String> find(JavaClass type, String layer);
    }
}
