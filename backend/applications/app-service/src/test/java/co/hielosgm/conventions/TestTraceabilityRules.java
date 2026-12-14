package co.hielosgm.conventions;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * NFR-TST-001: every test names the requirement whose acceptance criterion it proves.
 *
 * <p>The visible name of a test (its {@code @DisplayName}, or the {@code name} of a parameterized or
 * repeated test) starts with one or more requirement IDs followed by a colon, for example
 * {@code "NFR-TST-001: ..."} or {@code "NFR-DATA-002, NFR-SEC-004: ..."}. Each ID must exist as a
 * requirement heading in {@code docs/requisitos}.
 */
final class TestTraceabilityRules {

    private static final String ID = "(?:NFR|FR)-[A-Z]+-\\d{3}";
    private static final Pattern NAME_PREFIX = Pattern.compile("^(" + ID + "(?:, " + ID + ")*): \\S");
    private static final Pattern REQUIREMENT_HEADING = Pattern.compile("^## (" + ID + ") ", Pattern.MULTILINE);
    private static final Path REQUIREMENTS = Path.of("..", "docs", "requisitos");

    private static final String JUPITER = "org.junit.jupiter.api.";
    private static final String PARAMETERIZED_TEST = "org.junit.jupiter.params.ParameterizedTest";
    private static final String REPEATED_TEST = JUPITER + "RepeatedTest";
    private static final List<String> TEST_ANNOTATIONS = List.of(JUPITER + "Test", PARAMETERIZED_TEST,
            REPEATED_TEST, JUPITER + "TestFactory", JUPITER + "TestTemplate");

    private TestTraceabilityRules() {
    }

    /**
     * Returns the traceability rules for tests, given the IDs of the documented requirements.
     */
    static List<LayerNamingRules.NamedRule> forRequirements(Set<String> requirements) {
        return List.of(
                testRule("testNamesRequirement", "start their display name with a requirement ID",
                        (method, ids) -> !ids.isEmpty()),
                testRule("knownRequirement", "only name requirements documented in docs/requisitos",
                        (method, ids) -> requirements.containsAll(ids)));
    }

    /**
     * Reads the requirement IDs from the headings of the requirement files.
     */
    static Set<String> documentedRequirements() throws IOException {
        Set<String> ids = new TreeSet<>();
        try (Stream<Path> files = Files.list(REQUIREMENTS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".md")).toList()) {
                Matcher matcher = REQUIREMENT_HEADING.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (matcher.find()) {
                    ids.add(matcher.group(1));
                }
            }
        }
        return ids;
    }

    private static LayerNamingRules.NamedRule testRule(String id, String description,
            BiPredicate<JavaMethod, Set<String>> condition) {
        DescribedPredicate<JavaMethod> tests = DescribedPredicate.describe("are tests",
                method -> TEST_ANNOTATIONS.stream().anyMatch(method::isAnnotatedWith));
        ArchCondition<JavaMethod> check = new ArchCondition<>(description) {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean satisfied = condition.test(method, requirementIds(method));
                events.add(new SimpleConditionEvent(method, satisfied,
                        method.getFullName() + " does not " + description));
            }
        };
        return new LayerNamingRules.NamedRule(id, methods().that(tests).should(check).allowEmptyShould(true));
    }

    /**
     * Returns the requirement IDs at the start of the visible name of a test, or none if it has none.
     */
    private static Set<String> requirementIds(JavaMethod method) {
        Set<String> ids = new TreeSet<>();
        Stream.of(
                        annotationValue(method, JUPITER + "DisplayName", "value"),
                        annotationValue(method, PARAMETERIZED_TEST, "name"),
                        annotationValue(method, REPEATED_TEST, "name"))
                .flatMap(Optional::stream)
                .map(NAME_PREFIX::matcher)
                .filter(Matcher::find)
                .forEach(matcher -> ids.addAll(List.of(matcher.group(1).split(", "))));
        return ids;
    }

    private static Optional<String> annotationValue(JavaMethod method, String annotation, String property) {
        return method.tryGetAnnotationOfType(annotation)
                .flatMap(found -> found.get(property))
                .map(Object::toString);
    }
}
