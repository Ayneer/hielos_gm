// FR-ACC-009: the secrets of the password links, and FR-ACC-001: the secrets of the sessions, with SecureRandom
// and SHA-256 of the JDK.
dependencies {
    "implementation"(project(":model"))
    "implementation"("org.springframework:spring-context")
    "implementation"("io.projectreactor:reactor-core")

    "testImplementation"("io.projectreactor:reactor-test")
}
