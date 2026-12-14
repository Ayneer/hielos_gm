import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("org.springframework.boot") version "4.2.0" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

// ADR-003: every subproject of the scaffold shares the language, the style, the versions and the test setup.
subprojects {
    apply(plugin = "java")
    apply(plugin = "checkstyle")
    apply(plugin = "jacoco")
    apply(plugin = "io.spring.dependency-management")

    group = "co.hielosgm"
    version = "0.0.1-SNAPSHOT"

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }

    // NFR-MNT-001: English identifiers and comments plus the basic style; any violation fails the build.
    // The configuration is the shared file config/checkstyle/checkstyle.xml of the root project.
    extensions.configure<CheckstyleExtension> {
        toolVersion = "14.5.0"
        configDirectory = rootProject.layout.projectDirectory.dir("config/checkstyle")
        maxWarnings = 0
        isIgnoreFailures = false
    }

    // NFR-TST-001: the same JaCoCo version everywhere; app-service aggregates the coverage of all subprojects.
    extensions.configure<JacocoPluginExtension> {
        toolVersion = "0.8.16"
    }

    repositories {
        mavenCentral()
    }

    // Versions of Spring, Reactor, Jackson, R2DBC and the test libraries come from the Spring Boot BOM.
    extensions.configure<DependencyManagementExtension> {
        imports {
            mavenBom(SpringBootPlugin.BOM_COORDINATES)
        }
    }

    dependencies {
        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        // Every test reads files relative to backend/, whatever subproject it belongs to.
        workingDir = rootProject.projectDir
        // Lists every test with its result in the console, and the full stack trace of a failure.
        testLogging {
            events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
            exceptionFormat = TestExceptionFormat.FULL
        }
        // Prints the totals of the subproject once, after its root suite finishes.
        val projectPath = project.path
        addTestListener(object : TestListener {
            override fun beforeSuite(suite: TestDescriptor) {}
            override fun beforeTest(testDescriptor: TestDescriptor) {}
            override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
            override fun afterSuite(suite: TestDescriptor, result: TestResult) {
                if (suite.parent == null) {
                    println(
                        "Tests $projectPath: ${result.resultType} - ${result.testCount} run, " +
                            "${result.successfulTestCount} passed, ${result.failedTestCount} failed, " +
                            "${result.skippedTestCount} skipped"
                    )
                }
            }
        })
    }
}
