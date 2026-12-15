package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * NFR-TST-001: the build fails when line or branch coverage drops below 80 % and warns below 100 %.
 *
 * <p>Each test builds the sample project under
 * {@code applications/app-service/src/test/resources/nfr-tst-001/coverage-fixture}
 * with the Gradle wrapper of this project, in a
 * separate process. The sample applies the same {@code gradle/coverage.gradle.kts} file as the real
 * build, so the rule under test is the real one. Only the sample tests change between scenarios.
 */
class CoverageGateTests {

    private static final Path COVERAGE_SCRIPT = Path.of("gradle", "coverage.gradle.kts").toAbsolutePath();
    private static final Path FIXTURE = Path.of("applications", "app-service", "src", "test", "resources",
            "nfr-tst-001", "coverage-fixture");
    private static final long BUILD_TIMEOUT_MINUTES = 5;

    @TempDir
    private Path projectDir;

    @Test
    @DisplayName("NFR-TST-001: full coverage passes without a warning")
    void fullCoveragePasses() throws IOException, InterruptedException {
        String output = build("full", true);

        assertThat(output)
                .contains("Coverage: lines 100.0 %, branches 100.0 % (minimum 80 %, target 100 %)")
                .doesNotContain("below the 100 % target");
    }

    @Test
    @DisplayName("NFR-TST-001: coverage exactly at the 80 % minimum passes with a warning")
    void coverageAtMinimumPassesWithWarning() throws IOException, InterruptedException {
        String output = build("lines-at-minimum", true);

        assertThat(output)
                .contains("Coverage: lines 80.0 %, branches 100.0 % (minimum 80 %, target 100 %)")
                .contains("below the 100 % target");
    }

    @Test
    @DisplayName("NFR-TST-001: line coverage below 80 % fails the build")
    void lineCoverageBelowMinimumFails() throws IOException, InterruptedException {
        String output = build("lines-below-minimum", false);

        assertThat(output)
                .contains("lines covered ratio is 0.73, but expected minimum is 0.80")
                .doesNotContain("branches covered ratio");
    }

    @Test
    @DisplayName("NFR-TST-001: branch coverage below 80 % fails the build")
    void branchCoverageBelowMinimumFails() throws IOException, InterruptedException {
        String output = build("branches-below-minimum", false);

        assertThat(output)
                .contains("branches covered ratio is 0.78, but expected minimum is 0.80")
                .doesNotContain("lines covered ratio");
    }

    @Test
    @DisplayName("NFR-TST-001: the real build applies the coverage rule to every production class")
    void realBuildAppliesCoverageRule() throws IOException {
        // app-service depends on every other subproject, so its aggregated report covers all of them.
        String buildScript = Files.readString(Path.of("applications", "app-service", "build.gradle.kts"),
                StandardCharsets.UTF_8);
        String coverageScript = Files.readString(COVERAGE_SCRIPT, StandardCharsets.UTF_8);

        assertThat(buildScript).contains("apply(from = rootProject.file(\"gradle/coverage.gradle.kts\"))");
        for (String subproject : List.of(":model", ":usecase", ":r2dbc-postgresql", ":request-fingerprint",
                ":password-token", ":mail-log", ":reactive-web")) {
            assertThat(buildScript).contains("\"implementation\"(project(\"" + subproject + "\"))");
        }
        // No class may be left out of the measurement to reach the minimum: the rule reads exactly the
        // classes of the aggregated report.
        assertThat(coverageScript).doesNotContain("exclude")
                .contains("classDirectories.from(coverageReport.map { it.classDirectories })");
    }

    private String build(String scenario, boolean shouldPass) throws IOException, InterruptedException {
        copyDirectory(FIXTURE.resolve("src"), projectDir.resolve("src"));
        Path tests = projectDir.resolve(Path.of("src", "test", "java", "fixture"));
        Files.createDirectories(tests);
        Files.copy(FIXTURE.resolve(Path.of("scenarios", scenario, "FixtureTests.java")),
                tests.resolve("FixtureTests.java"));
        Files.writeString(projectDir.resolve("settings.gradle.kts"), "rootProject.name = \"coverage-fixture\"\n");
        Files.writeString(projectDir.resolve("build.gradle.kts"), fixtureBuildScript());

        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        Path wrapper = Path.of(windows ? "gradlew.bat" : "gradlew").toAbsolutePath();
        Path log = projectDir.resolve("build-output.txt");
        ProcessBuilder builder = new ProcessBuilder(List.of(wrapper.toString(), "--project-dir",
                projectDir.toString(), "--no-daemon", "--console=plain", "check"))
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        // The sample runs on the same JDK as this test.
        builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
        Process process = builder.start();
        boolean finished = process.waitFor(BUILD_TIMEOUT_MINUTES, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
        }
        String output = Files.readString(log, StandardCharsets.UTF_8);

        assertThat(finished).as(output).isTrue();
        assertThat(process.exitValue() == 0).as(output).isEqualTo(shouldPass);
        return output;
    }

    private static String fixtureBuildScript() {
        String junitVersion = Test.class.getPackage().getImplementationVersion();
        String script = COVERAGE_SCRIPT.toString().replace("\\", "/");
        return """
                plugins {
                    java
                }

                repositories {
                    mavenCentral()
                }

                dependencies {
                    testImplementation("org.junit.jupiter:junit-jupiter:%1$s")
                    testRuntimeOnly("org.junit.platform:junit-platform-launcher:%1$s")
                }

                tasks.withType<Test> {
                    useJUnitPlatform()
                }

                apply(from = "%2$s")
                """.formatted(junitVersion, script);
    }

    private static void copyDirectory(Path source, Path target) throws IOException {
        try (Stream<Path> paths = Files.walk(source)) {
            for (Path path : paths.toList()) {
                Path destination = target.resolve(source.relativize(path).toString());
                if (Files.isDirectory(path)) {
                    Files.createDirectories(destination);
                } else {
                    Files.copy(path, destination);
                }
            }
        }
    }
}
