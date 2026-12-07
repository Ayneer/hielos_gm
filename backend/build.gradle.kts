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

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webflux")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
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
