// ADR-003: the use cases; each one defines its transaction with @Transactional (NFR-DATA-002).
dependencies {
    "implementation"(project(":model"))
    "implementation"("io.projectreactor:reactor-core")
    "implementation"("org.springframework:spring-tx")

    "testImplementation"("io.projectreactor:reactor-test")
}
