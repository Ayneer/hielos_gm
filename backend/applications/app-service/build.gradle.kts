plugins {
    id("org.springframework.boot")
}

// The executable JAR keeps the name of the backend: build/libs/hielos-gm-backend-<version>.jar.
base {
    archivesName = "hielos-gm-backend"
}

// ADR-004: assembles the application. It is the only subproject that knows every other one; it holds
// the main class, the Spring configuration, the properties and the Flyway migrations.
dependencies {
    "implementation"(project(":model"))
    "implementation"(project(":usecase"))
    "implementation"(project(":r2dbc-postgresql"))
    "implementation"(project(":request-fingerprint"))
    "implementation"(project(":password-hasher"))
    "implementation"(project(":password-token"))
    "implementation"(project(":mail-log"))
    "implementation"(project(":reactive-web"))

    "implementation"("org.springframework.boot:spring-boot-starter-webflux")
    // NFR-DATA-002: reactive access to PostgreSQL (ADR-001, section 4).
    "implementation"("org.springframework.boot:spring-boot-starter-data-r2dbc")
    "runtimeOnly"("org.postgresql:r2dbc-postgresql")
    // NFR-DATA-002: Flyway migrations; the JDBC driver is only used by Flyway at startup.
    "implementation"("org.springframework.boot:spring-boot-starter-flyway")
    "runtimeOnly"("org.flywaydb:flyway-database-postgresql")
    "runtimeOnly"("org.postgresql:postgresql")

    // NFR-DATA-002: integration tests against a real PostgreSQL in a container.
    "testImplementation"("org.springframework.boot:spring-boot-testcontainers")
    "testImplementation"("org.testcontainers:testcontainers-junit-jupiter")
    "testImplementation"("org.testcontainers:testcontainers-postgresql")
    "testImplementation"("org.testcontainers:testcontainers-r2dbc")
    "testImplementation"("org.springframework.boot:spring-boot-webtestclient")
    "testImplementation"("io.projectreactor:reactor-test")
    "testImplementation"("io.projectreactor.tools:blockhound:1.0.19.RELEASE")
    "testImplementation"("io.projectreactor.tools:blockhound-junit-platform:1.0.19.RELEASE")
    "testImplementation"("com.puppycrawl.tools:checkstyle:14.5.0") {
        // Checkstyle brings its own SLF4J binding, which clashes with Spring Boot's Logback.
        exclude(group = "org.slf4j", module = "slf4j-simple")
    }
    "testImplementation"("com.tngtech.archunit:archunit-junit5:1.5.1")
}

// NFR-TST-001: JaCoCo coverage of all production code of every subproject; the build fails below 80 %
// of lines or branches.
apply(from = rootProject.file("gradle/coverage.gradle.kts"))

tasks.named<Test>("test") {
    // NFR-TST-001: the traceability samples are input data for TestTraceabilityRules, not real tests.
    exclude("traceabilityfixture/**")
    // TestTraceabilityRules reads the compiled tests of every subproject.
    rootProject.subprojects.filter { it != project }.forEach { dependsOn("${it.path}:testClasses") }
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
}
