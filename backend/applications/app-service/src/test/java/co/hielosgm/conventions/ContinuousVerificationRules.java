package co.hielosgm.conventions;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * NFR-TST-003: the GitHub Actions workflow verifies the backend on every change and cannot hide a failure.
 *
 * <p>The rules read the workflow file (ADR-002) and return the identifiers of the rules it breaks:
 * <ul>
 *     <li>{@code runsOnPullRequest}: it runs on every pull request, without a branch filter.</li>
 *     <li>{@code runsOnPushToMain}: it runs on every push to {@code main}.</li>
 *     <li>{@code noPathFilters}: no trigger skips changes by path.</li>
 *     <li>{@code backendJob}: a job with id and name {@code backend}, the required status check.</li>
 *     <li>{@code backendBuild}: that job runs {@code ./gradlew build} in the {@code backend} folder.</li>
 *     <li>{@code backendJava25}: that job sets up Temurin Java 25, the toolchain of the build.</li>
 *     <li>{@code noContinueOnError}: no job or step turns a failure into a success.</li>
 *     <li>{@code noIgnoredFailure}: no shell command ignores its exit code with {@code || true} or similar.</li>
 * </ul>
 *
 * <p>{@link #wrapperModeProblem(String)} also checks that {@code backend/gradlew} is executable in git (mode
 * {@code 100755}), because the job runs {@code ./gradlew} on Linux, and {@link #ignoredSourcesProblem(String)} that git
 * ignores no source file, because the job only sees what git tracks.
 */
final class ContinuousVerificationRules {

    private static final String BACKEND = "backend";
    private static final String MAIN = "main";
    private static final String BUILD_COMMAND = "./gradlew build";
    private static final String SETUP_JAVA = "actions/setup-java@";
    private static final String EXECUTABLE_MODE = "100755";
    private static final String WRAPPER_FIX = "git update-index --chmod=+x backend/gradlew";
    private static final long GIT_TIMEOUT_SECONDS = 30;
    private static final Pattern IGNORED_FAILURE = Pattern.compile("\\|\\|\\s*(?:true\\b|exit\\s+0\\b|:(?=\\s|$))",
            Pattern.MULTILINE);

    private ContinuousVerificationRules() {
    }

    /**
     * Returns the identifiers of the rules the workflow breaks, or none if it passes every rule.
     */
    static Set<String> violations(Path workflow) throws IOException {
        Map<String, Object> root = read(workflow);
        Map<String, Object> triggers = triggers(root);
        Optional<Map<String, Object>> backend = job(root, BACKEND);

        Set<String> violated = new TreeSet<>();
        check(violated, "runsOnPullRequest", triggers.containsKey("pull_request")
                && !hasAny(map(triggers.get("pull_request")), "branches", "branches-ignore"));
        check(violated, "runsOnPushToMain", runsOnPushToMain(map(triggers.get("push")), triggers));
        check(violated, "noPathFilters", triggers.values().stream()
                .noneMatch(trigger -> hasAny(map(trigger), "paths", "paths-ignore")));
        check(violated, "backendJob", backend.map(job -> BACKEND.equals(job.get("name"))).orElse(false));
        check(violated, "backendBuild", backendRunsInBackendFolder(workflow).contains(BUILD_COMMAND));
        check(violated, "backendJava25", backend.map(ContinuousVerificationRules::setsUpJava25).orElse(false));
        check(violated, "noContinueOnError", jobs(root).values().stream().allMatch(job -> !continuesOnError(job)
                && steps(job).stream().noneMatch(ContinuousVerificationRules::continuesOnError)));
        check(violated, "noIgnoredFailure", jobs(root).values().stream().flatMap(job -> steps(job).stream())
                .map(step -> step.get("run"))
                .filter(Objects::nonNull)
                .noneMatch(run -> IGNORED_FAILURE.matcher(run.toString()).find()));
        return violated;
    }

    /**
     * Returns the shell commands of the {@code backend} job that run in the {@code backend} folder.
     */
    static List<String> backendRunsInBackendFolder(Path workflow) throws IOException {
        Map<String, Object> root = read(workflow);
        Optional<Map<String, Object>> backend = job(root, BACKEND);
        if (backend.isEmpty()) {
            return List.of();
        }
        Object jobFolder = map(map(backend.get().get("defaults")).get("run")).get("working-directory");
        List<String> runs = new ArrayList<>();
        for (Map<String, Object> step : steps(backend.get())) {
            Object folder = step.getOrDefault("working-directory", jobFolder);
            if (step.get("run") != null && BACKEND.equals(folder)) {
                runs.add(step.get("run").toString().strip());
            }
        }
        return runs;
    }

    /**
     * Returns the git index entry of a file ({@code git ls-files -s -- <file>}), or an empty string if git does
     * not track it. Fails if git is not available or exits with an error, so the check never passes silently.
     */
    static String gitIndexEntry(Path folder, String file) throws IOException, InterruptedException {
        return gitLsFiles(folder, "-s", "--", file);
    }

    /**
     * Returns the files under a path that exist on disk but that git ignores, one per line
     * ({@code git ls-files --others --ignored --exclude-standard -- <path>}). Fails if git is not available or
     * exits with an error.
     */
    static String ignoredFiles(Path folder, String path) throws IOException, InterruptedException {
        return gitLsFiles(folder, "--others", "--ignored", "--exclude-standard", "--", path);
    }

    /**
     * Returns why the build in GitHub Actions would miss source files, or nothing if git ignores none. A file
     * that exists only on a developer machine compiles there and breaks the build of a clean checkout.
     */
    static Optional<String> ignoredSourcesProblem(String ignoredFiles) {
        List<String> files = ignoredFiles.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
        if (files.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(files.size() + " source files are ignored by git, so a clean checkout does not have"
                + " them; fix the .gitignore rule that matches them (git check-ignore -v <file>) and add them: "
                + String.join(", ", files));
    }

    private static String gitLsFiles(Path folder, String... arguments) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of("git", "ls-files"));
        command.addAll(List.of(arguments));
        Process git = new ProcessBuilder(command)
                .directory(folder.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        if (!git.waitFor(GIT_TIMEOUT_SECONDS, TimeUnit.SECONDS) || git.exitValue() != 0) {
            throw new IllegalStateException(String.join(" ", command) + " failed: " + output);
        }
        return output;
    }

    /**
     * Returns why the git index entry of the Gradle wrapper would not run on Linux, or nothing if its mode is
     * {@code 100755}. GitHub Actions runs {@code ./gradlew}, which needs the executable bit stored in git;
     * Windows clones with {@code core.fileMode=false} do not keep it on their own.
     */
    static Optional<String> wrapperModeProblem(String indexEntry) {
        String entry = indexEntry.strip();
        if (entry.isEmpty()) {
            return Optional.of("backend/gradlew is not tracked by git; add it and run " + WRAPPER_FIX);
        }
        String mode = entry.split("\\s+", 2)[0];
        if (!EXECUTABLE_MODE.equals(mode)) {
            return Optional.of("backend/gradlew is not executable in git (mode " + mode + ", expected "
                    + EXECUTABLE_MODE + "); run " + WRAPPER_FIX);
        }
        return Optional.empty();
    }

    private static void check(Set<String> violated, String rule, boolean satisfied) {
        if (!satisfied) {
            violated.add(rule);
        }
    }

    private static Map<String, Object> read(Path workflow) throws IOException {
        try (Reader reader = Files.newBufferedReader(workflow, StandardCharsets.UTF_8)) {
            return map(new Yaml(new SafeConstructor(new LoaderOptions())).load(reader));
        }
    }

    /**
     * Returns the triggers by event name. YAML 1.1 reads the key {@code on} as the boolean {@code true}, and
     * GitHub also accepts a single event or a list of events instead of a map.
     */
    private static Map<String, Object> triggers(Map<String, Object> root) {
        Object on = root.containsKey("on") ? root.get("on") : root.get(Boolean.TRUE.toString());
        if (on instanceof String event) {
            return Map.of(event, Map.of());
        }
        if (on instanceof List<?> events) {
            Map<String, Object> triggers = new HashMap<>();
            events.forEach(event -> triggers.put(event.toString(), Map.of()));
            return triggers;
        }
        return map(on);
    }

    private static boolean runsOnPushToMain(Map<String, Object> push, Map<String, Object> triggers) {
        if (!triggers.containsKey("push")) {
            return false;
        }
        Object branches = push.get("branches");
        return !push.containsKey("branches-ignore") && (branches == null
                || MAIN.equals(branches)
                || branches instanceof List<?> names && names.contains(MAIN));
    }

    private static boolean setsUpJava25(Map<String, Object> job) {
        return steps(job).stream()
                .filter(step -> String.valueOf(step.get("uses")).startsWith(SETUP_JAVA))
                .map(step -> map(step.get("with")))
                .anyMatch(with -> "temurin".equals(with.get("distribution"))
                        && "25".equals(String.valueOf(with.get("java-version"))));
    }

    private static boolean continuesOnError(Map<String, Object> jobOrStep) {
        return jobOrStep.containsKey("continue-on-error")
                && !Boolean.FALSE.equals(jobOrStep.get("continue-on-error"));
    }

    private static Map<String, Map<String, Object>> jobs(Map<String, Object> root) {
        Map<String, Map<String, Object>> jobs = new LinkedHashMap<>();
        map(root.get("jobs")).forEach((id, job) -> jobs.put(id, map(job)));
        return jobs;
    }

    private static Optional<Map<String, Object>> job(Map<String, Object> root, String id) {
        return Optional.ofNullable(jobs(root).get(id));
    }

    private static List<Map<String, Object>> steps(Map<String, Object> job) {
        if (!(job.get("steps") instanceof List<?> steps)) {
            return List.of();
        }
        return steps.stream().map(ContinuousVerificationRules::map).toList();
    }

    private static boolean hasAny(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            if (values.containsKey(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns a YAML mapping with string keys, or an empty map for anything else (an empty trigger is null).
     */
    private static Map<String, Object> map(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        values.forEach((key, item) -> result.put(String.valueOf(key), item));
        return result;
    }
}
