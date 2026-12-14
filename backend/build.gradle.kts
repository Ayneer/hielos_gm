import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    java
    checkstyle
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "co.hielosgm"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// NFR-MNT-001: English identifiers and comments plus the basic style; any violation fails the build.
checkstyle {
    toolVersion = "14.5.0"
    maxWarnings = 0
    isIgnoreFailures = false
}

repositories {
    mavenCentral()
}

// NFR-TST-001: JaCoCo coverage of all production code; the build fails below 80 % of lines or branches.
apply(from = "gradle/coverage.gradle.kts")

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    // NFR-DATA-002: reactive access to PostgreSQL (ADR-001, section 4).
    implementation("org.springframework.boot:spring-boot-starter-data-r2dbc")
    runtimeOnly("org.postgresql:r2dbc-postgresql")
    // NFR-DATA-002: Flyway migrations; the JDBC driver is only used by Flyway at startup.
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    // NFR-SEC-001: Argon2id password hashes (ADR-003); only the crypto part of Spring Security.
    implementation("org.springframework.security:spring-security-crypto")
    runtimeOnly("org.bouncycastle:bcprov-jdk18on:1.87")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    // NFR-DATA-002: integration tests against a real PostgreSQL in a container.
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-r2dbc")
    testImplementation("org.springframework.boot:spring-boot-webtestclient")
    testImplementation("io.projectreactor:reactor-test")
    testImplementation("io.projectreactor.tools:blockhound:1.0.19.RELEASE")
    testImplementation("io.projectreactor.tools:blockhound-junit-platform:1.0.19.RELEASE")
    testImplementation("com.puppycrawl.tools:checkstyle:14.5.0") {
        // Checkstyle brings its own SLF4J binding, which clashes with Spring Boot's Logback.
        exclude(group = "org.slf4j", module = "slf4j-simple")
    }
    testImplementation("com.tngtech.archunit:archunit-junit5:1.5.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
    // NFR-TST-001: the traceability samples are input data for TestTraceabilityRules, not real tests.
    exclude("traceabilityfixture/**")
    jvmArgs(
        // Required by BlockHound to instrument JDK classes on Java 13+.
        "-XX:+AllowRedefinitionToAddDeleteMethods",
        // BlockHound and Mockito attach the Byte Buddy agent at runtime; this is expected in tests.
        "-XX:+EnableDynamicAgentLoading",
        // BlockHound appends to the bootstrap class path, which disables class data sharing anyway.
        "-Xshare:off",
        // Native access and sun.misc.Unsafe calls made by BlockHound 1.0.19 (latest release) on Java 25.
        "--enable-native-access=ALL-UNNAMED",
        "--sun-misc-unsafe-memory-access=allow",
    )
    // Lists every test with its result in the console, and the full stack trace of a failure.
    testLogging {
        events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }
    // Prints the totals once, after the root suite finishes.
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(testDescriptor: TestDescriptor) {}
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            if (suite.parent == null) {
                println(
                    "Tests: ${result.resultType} - ${result.testCount} run, " +
                        "${result.successfulTestCount} passed, ${result.failedTestCount} failed, " +
                        "${result.skippedTestCount} skipped"
                )
            }
        }
    })
}
