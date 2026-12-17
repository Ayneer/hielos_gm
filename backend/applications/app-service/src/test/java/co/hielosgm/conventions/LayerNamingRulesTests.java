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
 * NFR-MNT-001: packages and class names follow the layer suffixes of ADR-004 (Bancolombia scaffold).
 *
 * <p>The model of each module is split by kind of piece (ADR-007): records in {@code entity} and in
 * {@code value} (named with {@code Value}), enumerations in {@code enums}, exceptions in
 * {@code exception}, and its ports as interfaces in {@code gateways.repository} (named with
 * {@code Repository}) and {@code gateways.service} (named with {@code Service}). Each use case is a class with a single
 * public method {@code execute}, next to its {@code Command}, {@code Query} and {@code Result}; adapters
 * end with {@code Adapter}; entry points only hold a {@code RouterRest}, a {@code Handler}, a
 * {@code WebFilter} (FR-ACC-003) and their
 * {@code Request} and {@code Response}. A field that holds a collaborator keeps the suffix of its type.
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
        "modelwithoutmodule         | layerPackages",
        "modelsubpackage            | layerPackages",
        "adapterwithouttechnology   | layerPackages",
        "gatewaywithoutkind         | layerPackages suffixPlacement",
        "entityclass                | modelPieces",
        "valueclass                 | modelPieces",
        "valuewithoutsuffix         | modelPieces",
        "enumsclass                 | modelPieces",
        "exceptionnotthrowable      | modelPieces",
        "valueoutsidevalue          | suffixPlacement",
        "gatewaywithoutsuffix       | portNaming",
        "gatewayclass               | portNaming",
        "gatewaysuffix              | portNaming suffixPlacement",
        "repositoryinservice        | portNaming suffixPlacement",
        "serviceinrepository        | portNaming suffixPlacement",
        "repositoryoutsidegateways  | suffixPlacement",
        "usecasewithoutsuffix       | useCaseNaming useCaseFolder",
        "usecasewithtwomethods      | useCaseNaming",
        "usecasewithoutexecute      | useCaseNaming",
        "usecaseinterface           | useCaseNaming",
        "usecasewithnestedtype      | useCaseNaming",
        "servicesuffix              | suffixPlacement useCaseNaming useCaseFolder",
        "usecasedatawithoutsuffix   | useCaseNaming useCaseFolder",
        "adapterwithoutsuffix       | adapterNaming",
        "adapterwithoutgateway      | adapterNaming",
        "rowwithoutsuffix           | persistenceNaming",
        "restcontroller             | entryPointNaming",
        "controllersuffix           | entryPointNaming entryPointFolders suffixPlacement",
        "dtowithoutsuffix           | entryPointNaming entryPointFolders",
        "suffixoutsidelayer         | suffixPlacement",
        "sharedwithforeignsuffix    | suffixPlacement",
        "sharedusecasewithtwomethods | useCaseNaming",
        "referencewithoutsuffix     | referenceNaming",
        "utilsnotfinal              | modelPieces",
        "utilswithoutsuffix         | modelPieces",
        "utilswithinstancemethod    | modelPieces",
        "usecaseoutsidefolder       | layerPackages",
        "usecasefolderwrongname     | useCaseFolder",
        "twousecasesinfolder        | useCaseFolder",
        "datawithoutusecase         | useCaseFolder",
        "requestinroot              | entryPointFolders",
        "responseinrequest          | entryPointFolders",
        "handlerinresponse          | entryPointFolders",
        "webfilterinresponse        | entryPointFolders",
        "webfilteroutsidelayer      | suffixPlacement",
        "entrypointunknownfolder    | layerPackages"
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
