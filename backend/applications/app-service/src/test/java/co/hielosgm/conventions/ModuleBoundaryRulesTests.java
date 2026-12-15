package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-MNT-002: business modules and the layers of the scaffold only depend on what ADR-004 allows.
 *
 * <p>The sample modules under {@code modulesfixture} are evaluated with the same rules as the
 * production code, and the test asserts exactly which rules report each sample. The samples live
 * outside {@code co.hielosgm} so that Spring component scanning never loads them.
 */
class ModuleBoundaryRulesTests {

    private static final String FIXTURE_ROOT = "modulesfixture";

    @Test
    @DisplayName("NFR-MNT-002: modules that only use public use cases, shared types and allowed layers pass")
    void validModulesPass() {
        assertThat(violatedRules(FIXTURE_ROOT + ".valid")).isEmpty();
    }

    @ParameterizedTest(name = "NFR-MNT-002: sample {0} is rejected by {1}")
    @CsvSource(delimiter = '|', value = {
        "unknownmodule          | knownModules",
        "crossmodulemodel       | modulePublicApi",
        "crossmodulegateway     | modulePublicApi",
        "crossmoduleadapter     | modulePublicApi layerDependencies",
        "adaptertoothermodel    | modulePublicApi",
        "modulecycle            | moduleCycles",
        "modeltogateway         | layerDependencies",
        "modeltousecase         | layerDependencies",
        "gatewaytousecase       | layerDependencies",
        "usecasetoadapter       | layerDependencies",
        "usecasetoentrypoint    | layerDependencies",
        "adaptertousecase       | layerDependencies",
        "entrypointtogateway    | layerDependencies",
        "entrypointtoadapter    | layerDependencies",
        "modelwithreactor       | layerLibraries",
        "modelwithspring        | layerLibraries",
        "gatewaywithspring      | layerLibraries",
        "usecasewithweb         | layerLibraries",
        "usecasewithcomponent   | layerLibraries",
        "sharedtomodule         | sharedIndependence",
        "sharedwithreactor      | layerLibraries",
        "sharedlayerdirection   | layerDependencies",
        "usecasesharedtomodule  | sharedIndependence",
        "entrypointsharedtomodule | sharedIndependence"
    })
    void invalidSampleIsRejected(String sample, String expectedRules) {
        Set<String> expected = new TreeSet<>(Set.of(expectedRules.split(" ")));

        assertThat(violatedRules(FIXTURE_ROOT + ".invalid." + sample)).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-MNT-002: the production code of the backend respects every module boundary")
    void productionCodePasses() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("co.hielosgm");

        assertThat(classes).isNotEmpty();
        for (LayerNamingRules.NamedRule rule : ModuleBoundaryRules.forRoot("co.hielosgm")) {
            assertThat(rule.rule().evaluate(classes).getFailureReport().getDetails())
                    .as(rule.id())
                    .isEmpty();
        }
    }

    private static Set<String> violatedRules(String root) {
        JavaClasses classes = new ClassFileImporter().importPackages(root);
        assertThat(classes).isNotEmpty();

        Set<String> violated = new TreeSet<>();
        for (LayerNamingRules.NamedRule rule : ModuleBoundaryRules.forRoot(root)) {
            if (rule.rule().evaluate(classes).hasViolation()) {
                violated.add(rule.id());
            }
        }
        return violated;
    }
}
