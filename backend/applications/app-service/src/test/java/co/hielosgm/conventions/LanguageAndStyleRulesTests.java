package co.hielosgm.conventions;

import static org.assertj.core.api.Assertions.assertThat;

import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;
import com.puppycrawl.tools.checkstyle.api.Configuration;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * NFR-MNT-001: identifiers and comments are in English and the code follows the agreed style.
 *
 * <p>Each sample file under {@code applications/app-service/src/test/resources/nfr-mnt-001/checkstyle} is run
 * through the
 * project Checkstyle configuration, and the test asserts exactly which rules report it.
 */
class LanguageAndStyleRulesTests {

    private static final Path CONFIG = Path.of("config", "checkstyle", "checkstyle.xml");
    private static final Path SAMPLES = Path.of("applications", "app-service", "src", "test", "resources",
            "nfr-mnt-001", "checkstyle");

    @Test
    @DisplayName("NFR-MNT-001: an English sample with Spanish user text in a string literal passes")
    void englishSamplePasses() throws Exception {
        assertThat(violationsOf(List.of(SAMPLES.resolve("ValidSample.java").toFile()))).isEmpty();
    }

    @ParameterizedTest(name = "NFR-MNT-001: {0} is rejected by rule {1}")
    @CsvSource({
        "SpanishIdentifier.java, spanishIdentifier",
        "NonAsciiIdentifier.java, MemberName",
        "NonAsciiEnumConstant.java, asciiEnumConstant",
        "AccentedComment.java, nonAsciiComment",
        "SpanishComment.java, spanishComment",
        "SpanishEnumConstant.java, spanishIdentifier",
        "SpanishPackage.java, PackageName",
        "StarImport.java, AvoidStarImport",
        "UnusedImport.java, UnusedImports",
        "TabIndentation.java, FileTabCharacter",
        "WrongIndentation.java, indentation",
        "MissingBraces.java, NeedBraces",
        "LongLine.java, LineLength"
    })
    void invalidSampleIsRejected(String sample, String expectedRule) throws Exception {
        List<AuditEvent> violations = violationsOf(List.of(SAMPLES.resolve(sample).toFile()));

        assertThat(rulesOf(violations)).containsExactly(expectedRule);
    }

    /** Folders of the Gradle subprojects of ADR-004; a missing source folder is skipped. */
    private static final List<Path> SUBPROJECTS = List.of(Path.of("domain", "model"), Path.of("domain", "usecase"),
            Path.of("infrastructure", "driven-adapters", "r2dbc-postgresql"),
            Path.of("infrastructure", "driven-adapters", "request-fingerprint"),
            Path.of("infrastructure", "driven-adapters", "password-token"),
            Path.of("infrastructure", "driven-adapters", "mail-log"),
            Path.of("infrastructure", "entry-points", "reactive-web"), Path.of("applications", "app-service"));

    @Test
    @DisplayName("NFR-MNT-001: all production and test code of the backend passes the rules")
    void projectSourcesPass() throws Exception {
        List<File> sources = new ArrayList<>();
        for (Path folder : SUBPROJECTS) {
            sources.addAll(javaFilesUnder(folder.resolve(Path.of("src", "main", "java"))));
            sources.addAll(javaFilesUnder(folder.resolve(Path.of("src", "test", "java"))));
        }

        assertThat(sources).isNotEmpty();
        assertThat(violationsOf(sources)).extracting(AuditEvent::toString).isEmpty();
    }

    private static List<File> javaFilesUnder(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(path -> path.toString().endsWith(".java")).map(Path::toFile).toList();
        }
    }

    private static Set<String> rulesOf(List<AuditEvent> violations) {
        Set<String> rules = new TreeSet<>();
        for (AuditEvent violation : violations) {
            String moduleId = violation.getModuleId();
            rules.add(moduleId != null ? moduleId : simpleCheckName(violation.getSourceName()));
        }
        return rules;
    }

    private static String simpleCheckName(String sourceName) {
        String simpleName = sourceName.substring(sourceName.lastIndexOf('.') + 1);
        return simpleName.endsWith("Check") ? simpleName.substring(0, simpleName.length() - "Check".length())
                : simpleName;
    }

    private static List<AuditEvent> violationsOf(List<File> files) throws CheckstyleException {
        Configuration configuration = ConfigurationLoader.loadConfiguration(
                CONFIG.toString(), new PropertiesExpander(new Properties()));
        CollectingListener listener = new CollectingListener();
        Checker checker = new Checker();
        try {
            checker.setModuleClassLoader(Checker.class.getClassLoader());
            checker.configure(configuration);
            checker.addListener(listener);
            checker.process(files);
        } finally {
            checker.destroy();
        }
        assertThat(listener.exceptions).isEmpty();
        return listener.violations;
    }

    /**
     * Keeps every violation and processing error that Checkstyle reports.
     */
    private static final class CollectingListener implements AuditListener {

        private final List<AuditEvent> violations = new ArrayList<>();
        private final List<Throwable> exceptions = new ArrayList<>();

        @Override
        public void auditStarted(AuditEvent event) {
            // Nothing to record.
        }

        @Override
        public void auditFinished(AuditEvent event) {
            // Nothing to record.
        }

        @Override
        public void fileStarted(AuditEvent event) {
            // Nothing to record.
        }

        @Override
        public void fileFinished(AuditEvent event) {
            // Nothing to record.
        }

        @Override
        public void addError(AuditEvent event) {
            violations.add(event);
        }

        @Override
        public void addException(AuditEvent event, Throwable throwable) {
            exceptions.add(throwable);
        }
    }
}
