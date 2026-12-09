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
 * NFR-MNT-001: class names follow the layer suffixes of ADR-001, section 2.
 *
 * <p>Input ports end with {@code InPort} and declare a single method named {@code execute}; output
 * ports end with {@code Port}.
 *
 * <p>The sample module {@code sales} under {@code conventionsfixture} is evaluated with the
 * same rules as the production code, and the test asserts exactly which rules report each sample.
 * The samples live outside {@code co.hielosgm} so that Spring component scanning never loads them.
 */
class LayerNamingRulesTests {

    private static final String FIXTURE_ROOT = "conventionsfixture";

    @Test
    @DisplayName("NFR-MNT-001: a module that follows every layer naming rule passes")
    void validModulePasses() {
        assertThat(violatedRules(FIXTURE_ROOT + ".valid")).isEmpty();
    }

    @ParameterizedTest(name = "NFR-MNT-001: sample {0} is rejected by {1}")
    @CsvSource(delimiter = '|', value = {
        "unknownlayer               | layerPackages",
        "unknownportdirection       | layerPackages suffixPlacement",
        "inportwithoutsuffix        | inPortSuffix",
        "inportwithportsuffix       | inPortSuffix",
        "outportwithoutsuffix       | outPortSuffix",
        "outportwithinportsuffix    | outPortSuffix suffixPlacement",
        "inportwithoutexecute       | inPortSingleExecute",
        "inportwithtwomethods       | inPortSingleExecute",
        "inportwithoutmethod        | inPortSingleExecute",
        "inportwithdefaultmethod    | inPortSingleExecute",
        "portdatawithoutsuffix      | portDataSuffix",
        "usecasewithoutsuffix       | useCaseNaming",
        "usecasewithoutport         | useCaseNaming",
        "servicesuffix              | noServiceSuffix useCaseNaming",
        "adapterwithoutsuffix       | adapterNaming",
        "adapterwithoutport         | adapterNaming",
        "rowwithoutsuffix           | persistenceNaming",
        "controllerwithoutsuffix    | controllerNaming",
        "restcontrolleroutsidelayer | controllerNaming suffixPlacement",
        "dtowithoutsuffix           | controllerDataSuffix",
        "suffixoutsidelayer         | suffixPlacement"
    })
    void invalidSampleIsRejected(String sample, String expectedRules) {
        Set<String> expected = new TreeSet<>(Set.of(expectedRules.split(" ")));

        assertThat(violatedRules(FIXTURE_ROOT + ".invalid." + sample)).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-MNT-001: the production code of the backend follows every layer naming rule")
    void productionCodePasses() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("co.hielosgm");

        assertThat(classes).isNotEmpty();
        for (LayerNamingRules.NamedRule rule : LayerNamingRules.forRoot("co.hielosgm")) {
            assertThat(rule.rule().evaluate(classes).getFailureReport().getDetails())
                    .as(rule.id())
                    .isEmpty();
        }
    }

    private static Set<String> violatedRules(String root) {
        JavaClasses classes = new ClassFileImporter().importPackages(root);
        assertThat(classes).isNotEmpty();

        Set<String> violated = new TreeSet<>();
        for (LayerNamingRules.NamedRule rule : LayerNamingRules.forRoot(root)) {
            if (rule.rule().evaluate(classes).hasViolation()) {
                violated.add(rule.id());
            }
        }
        return violated;
    }
}
