package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-TST-003: no change is merged if the backend does not compile, a test fails or coverage drops below 80 %.
 *
 * <p>The real workflow {@code .github/workflows/verify.yml} must pass every rule. Each sample under
 * {@code applications/app-service/src/test/resources/nfr-tst-003} breaks the real workflow in one way,
 * and the test asserts exactly which rules reject it.
 */
class ContinuousVerificationRulesTests {

    private static final Path WORKFLOW = Path.of("..", ".github", "workflows", "verify.yml");
    private static final Path SAMPLES = Path.of("applications", "app-service", "src", "test", "resources",
            "nfr-tst-003");

    @Test
    @DisplayName("NFR-TST-003: the real workflow verifies the backend on every change")
    void realWorkflowPasses() throws IOException {
        assertThat(ContinuousVerificationRules.violations(WORKFLOW)).isEmpty();
    }

    @Test
    @DisplayName("NFR-TST-003: the backend job of the real workflow runs the full Gradle build in the backend folder")
    void realWorkflowRunsGradleBuild() throws IOException {
        assertThat(ContinuousVerificationRules.backendRunsInBackendFolder(WORKFLOW)).containsExactly("./gradlew build");
    }

    @ParameterizedTest(name = "NFR-TST-003: sample {0} is rejected by {1}")
    @CsvSource(delimiter = '|', value = {
        "missing-pull-request.yml       | runsOnPullRequest",
        "pull-request-only-main.yml     | runsOnPullRequest",
        "missing-push-to-main.yml       | runsOnPushToMain",
        "pull-request-paths.yml         | noPathFilters",
        "push-paths-ignore.yml          | noPathFilters",
        "missing-backend-job.yml        | backendBuild backendJava25 backendJob",
        "renamed-backend-job.yml        | backendJob",
        "gradle-test-instead-of-build.yml | backendBuild",
        "build-outside-backend.yml      | backendBuild",
        "java-21.yml                    | backendJava25",
        "step-continue-on-error.yml     | noContinueOnError",
        "job-continue-on-error.yml      | noContinueOnError",
        "ignored-failure.yml            | noIgnoredFailure"
    })
    void invalidSampleIsRejected(String sample, String expectedRules) throws IOException {
        Set<String> expected = new TreeSet<>(Set.of(expectedRules.split(" ")));

        assertThat(ContinuousVerificationRules.violations(SAMPLES.resolve(sample))).isEqualTo(expected);
    }

    @Test
    @DisplayName("NFR-TST-003: keeps the Gradle wrapper executable in git")
    void gradleWrapperIsExecutableInGit() throws IOException, InterruptedException {
        String entry = ContinuousVerificationRules.gitIndexEntry(Path.of("."), "gradlew");

        assertThat(ContinuousVerificationRules.wrapperModeProblem(entry)).isEmpty();
    }

    @Test
    @DisplayName("NFR-TST-003: an executable wrapper in the git index passes")
    void executableWrapperEntryPasses() {
        assertThat(ContinuousVerificationRules.wrapperModeProblem(
                "100755 249efbb032ce46a80c687c0723eb172e85f6a136 0\tgradlew")).isEmpty();
    }

    @ParameterizedTest(name = "NFR-TST-003: git index entry {0} is rejected with a hint")
    @CsvSource(delimiter = '|', value = {
        "100644 249efbb032ce46a80c687c0723eb172e85f6a136 0\tgradlew | not executable",
        "''                                                         | not tracked"
    })
    void nonExecutableWrapperEntryIsRejected(String entry, String reason) {
        assertThat(ContinuousVerificationRules.wrapperModeProblem(entry))
                .hasValueSatisfying(problem -> assertThat(problem)
                        .contains(reason)
                        .contains("git update-index --chmod=+x backend/gradlew"));
    }

    @Test
    @DisplayName("NFR-TST-003: keeps every source file tracked by git")
    void everySourceFileIsTracked() throws IOException, InterruptedException {
        // The source folders of the Gradle subprojects of ADR-004.
        StringBuilder ignored = new StringBuilder();
        for (String subproject : List.of("domain/model", "domain/usecase",
                "infrastructure/driven-adapters/r2dbc-postgresql", "infrastructure/driven-adapters/request-fingerprint",
                "infrastructure/driven-adapters/password-token", "infrastructure/driven-adapters/mail-log",
                "infrastructure/entry-points/reactive-web", "applications/app-service")) {
            ignored.append(ContinuousVerificationRules.ignoredFiles(Path.of("."), subproject + "/src"));
        }

        assertThat(ContinuousVerificationRules.ignoredSourcesProblem(ignored.toString())).isEmpty();
    }

    @Test
    @DisplayName("NFR-TST-003: no ignored source files pass")
    void noIgnoredSourcesPass() {
        assertThat(ContinuousVerificationRules.ignoredSourcesProblem("")).isEmpty();
        assertThat(ContinuousVerificationRules.ignoredSourcesProblem("\n")).isEmpty();
    }

    @Test
    @DisplayName("NFR-TST-003: ignored source files are rejected and listed")
    void ignoredSourcesAreRejected() {
        String ignored = "src/test/java/sample/port/out/SaleRepositoryPort.java\n"
                + "src/main/java/sample/bin/Tool.java\n";

        assertThat(ContinuousVerificationRules.ignoredSourcesProblem(ignored))
                .hasValueSatisfying(problem -> assertThat(problem)
                        .contains("2 source files are ignored by git")
                        .contains("src/test/java/sample/port/out/SaleRepositoryPort.java")
                        .contains("src/main/java/sample/bin/Tool.java")
                        .contains(".gitignore"));
    }

    @Test
    @DisplayName("NFR-TST-003: the list form of the triggers is understood")
    void listOfTriggersPasses() throws IOException {
        assertThat(ContinuousVerificationRules.violations(SAMPLES.resolve("valid-trigger-list.yml"))).isEmpty();
    }
}
