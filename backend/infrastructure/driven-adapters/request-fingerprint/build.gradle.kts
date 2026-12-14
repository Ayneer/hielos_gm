// ADR-004: the fingerprint of the data of a request, with Jackson and SHA-256 (NFR-DATA-003).
dependencies {
    "implementation"(project(":model"))
    "implementation"("org.springframework:spring-context")
    "implementation"("tools.jackson.core:jackson-databind")
}
