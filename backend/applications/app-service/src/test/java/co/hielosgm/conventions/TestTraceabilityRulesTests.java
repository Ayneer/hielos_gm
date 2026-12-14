package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-TST-001: every test names the requirement whose acceptance criterion it proves.
 *
 * <p>The samples under {@code traceabilityfixture} are evaluated with a fixed list of requirement
 * IDs; the build excludes them from the test task so that JUnit never runs them as real tests.
 */
class TestTraceabilityRulesTests {

    private static final String FIXTURE_ROOT = "traceabilityfixture";
    private static final Set<String> FIXTURE_REQUIREMENTS = Set.of("NFR-TST-001", "NFR-DATA-002", "NFR-SEC-004");

    @Test
    @DisplayName("NFR-TST-001: tests whose display name starts with known requirement IDs pass")
    void validSamplePasses() {
        assertThat(violatedRules(FIXTURE_ROOT + ".valid")).isEmpty();
    }

    @ParameterizedTest(name = "NFR-TST-001: sample {0} is rejected by {1}")
    @CsvSource(delimiter = '|', value = {
        "missingdisplayname     | testNamesRequirement",
        "noid                   | testNamesRequirement",
        "lowercaseid            | testNamesRequirement",
        "parameterizedwithoutid | testNamesRequirement",
        "unknownid              | knownRequirement",
        "secondidunknown        | knownRequirement"
    })
    void invalidSampleIsRejected(String sample, String expectedRules) {
        Set<String> expected = new TreeSet<>(Set.of(expectedRules.split(" ")));

        assertThat(violatedRules(FIXTURE_ROOT + ".invalid." + sample)).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-TST-001: requirement IDs are read from the requirement files in docs")
    void requirementIdsAreReadFromDocs() throws IOException {
        Set<String> ids = TestTraceabilityRules.documentedRequirements();

        assertThat(ids).contains("NFR-TST-001", "NFR-BE-001", "FR-ACC-009", "FR-MIG-006")
                .allMatch(id -> id.matches("(NFR|FR)-[A-Z]+-\\d{3}"));
    }

    @Test
    @DisplayName("NFR-TST-001: every test of the backend names a documented requirement")
    void backendTestsPass() throws IOException {
        // The tests of every subproject (ADR-004); app-service compiles them before running its own.
        List<Path> testOutputs;
        try (Stream<Path> paths = Files.walk(Path.of("."), 8)) {
            testOutputs = paths.filter(path -> path.endsWith(Path.of("build", "classes", "java", "test")))
                    .toList();
        }
        assertThat(testOutputs).hasSizeGreaterThanOrEqualTo(4);
        JavaClasses classes = new ClassFileImporter().importPaths(testOutputs)
                .that(JavaClass.Predicates.resideInAPackage("co.hielosgm.."));

        assertThat(classes).isNotEmpty();
        for (LayerNamingRules.NamedRule rule
                : TestTraceabilityRules.forRequirements(TestTraceabilityRules.documentedRequirements())) {
            assertThat(rule.rule().evaluate(classes).getFailureReport().getDetails())
                    .as(rule.id())
                    .isEmpty();
        }
    }

    private static Set<String> violatedRules(String root) {
        JavaClasses classes = new ClassFileImporter().importPackages(root);
        assertThat(classes).isNotEmpty();

        Set<String> violated = new TreeSet<>();
        for (LayerNamingRules.NamedRule rule : TestTraceabilityRules.forRequirements(FIXTURE_REQUIREMENTS)) {
            if (rule.rule().evaluate(classes).hasViolation()) {
                violated.add(rule.id());
            }
        }
        return violated;
    }
}
