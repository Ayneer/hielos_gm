// NFR-SEC-001: Argon2id password hashes (ADR-003); only the crypto part of Spring Security.
dependencies {
    "implementation"(project(":model"))
    "implementation"("org.springframework:spring-context")
    "implementation"("io.projectreactor:reactor-core")
    "implementation"("org.springframework.security:spring-security-crypto")
    "runtimeOnly"("org.bouncycastle:bcprov-jdk18on:1.87")

    "testImplementation"("io.projectreactor:reactor-test")
}
