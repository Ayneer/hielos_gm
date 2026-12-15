package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-DATA-002: the use case defines the transaction and nobody subscribes outside of it.
 *
 * <p>The samples under {@code transactionrulesfixture} are evaluated with the same rules as the
 * production code, and the test asserts exactly which rules report each sample. The samples live
 * outside {@code co.hielosgm} so that Spring component scanning never loads them.
 */
class TransactionRulesTests {

    private static final String FIXTURE_ROOT = "transactionrulesfixture";
    private static final String TRANSACTION_FIXTURE = "transactionfixture";

    @Test
    @DisplayName("FR-ACC-009: a startup task of the configuration may wait once for its flow")
    void startupRunnerOfConfigurationMayBlock() {
        String root = FIXTURE_ROOT + ".valid";
        JavaClasses classes = new ClassFileImporter().importPackages(root + ".config");
        assertThat(classes).isNotEmpty();

        for (LayerNamingRules.NamedRule rule : TransactionRules.forRoot(root)) {
            assertThat(rule.rule().evaluate(classes).hasViolation()).as(rule.id()).isFalse();
        }
    }

    @Test
    @DisplayName("NFR-DATA-002: transactional use cases and flows returned without subscribing pass")
    void validModulePasses() {
        assertThat(violatedRules(FIXTURE_ROOT + ".valid")).isEmpty();
    }

    @ParameterizedTest(name = "NFR-DATA-002: sample {0} is rejected by {1}")
    @CsvSource(delimiter = '|', value = {
        "usecasewithouttransaction   | useCaseTransactional",
        "transactionaladapter        | transactionOutsideUseCase",
        "transactionaladaptermethod  | transactionOutsideUseCase",
        "transactionalhandler        | transactionOutsideUseCase",
        "subscribe                   | noOwnSubscription",
        "fluxsubscribe               | noOwnSubscription",
        "block                       | noOwnSubscription",
        "blockoptional               | noOwnSubscription",
        "blockfirst                  | noOwnSubscription",
        "blocklast                   | noOwnSubscription",
        "tofuture                    | noOwnSubscription",
        "tostream                    | noOwnSubscription",
        "toiterable                  | noOwnSubscription",
        "methodreference             | noOwnSubscription",
        "lambda                      | noOwnSubscription",
        "blockinconfig               | noOwnSubscription",
        "runneroutsideconfig         | noOwnSubscription"
    })
    void invalidSampleIsRejected(String sample, String expectedRules) {
        Set<String> expected = new TreeSet<>(Set.of(expectedRules.split(" ")));

        assertThat(violatedRules(FIXTURE_ROOT + ".invalid." + sample)).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-DATA-002: the production code of the backend follows every transaction rule")
    void productionCodePasses() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("co.hielosgm");

        assertThat(classes).isNotEmpty();
        for (LayerNamingRules.NamedRule rule : TransactionRules.forRoot("co.hielosgm")) {
            assertThat(rule.rule().evaluate(classes).getFailureReport().getDetails())
                    .as(rule.id())
                    .isEmpty();
        }
    }

    @Test
    @DisplayName("NFR-DATA-002: the transaction test modules follow the layer, module and transaction rules")
    void transactionFixtureFollowsEveryRule() {
        JavaClasses classes = new ClassFileImporter().importPackages(TRANSACTION_FIXTURE);
        assertThat(classes).isNotEmpty();

        List<LayerNamingRules.NamedRule> rules = new ArrayList<>();
        rules.addAll(LayerNamingRules.forRoot(TRANSACTION_FIXTURE));
        rules.addAll(ModuleBoundaryRules.forRoot(TRANSACTION_FIXTURE));
        rules.addAll(TransactionRules.forRoot(TRANSACTION_FIXTURE));
        for (LayerNamingRules.NamedRule rule : rules) {
            assertThat(rule.rule().evaluate(classes).getFailureReport().getDetails())
                    .as(rule.id())
                    .isEmpty();
        }
    }

    private static Set<String> violatedRules(String root) {
        JavaClasses classes = new ClassFileImporter().importPackages(root);
        assertThat(classes).isNotEmpty();

        Set<String> violated = new TreeSet<>();
        for (LayerNamingRules.NamedRule rule : TransactionRules.forRoot(root)) {
            if (rule.rule().evaluate(classes).hasViolation()) {
                violated.add(rule.id());
            }
        }
        return violated;
    }
}
