// ADR-004: the HTTP API with WebFlux: one RouterRest and one Handler per business module.
dependencies {
    "implementation"(project(":model"))
    "implementation"(project(":usecase"))
    "implementation"("org.springframework.boot:spring-boot-starter-webflux")
    // NFR-UX-001: OptimisticLockingFailureException, the version conflict that ApiErrorHandler translates.
    "implementation"("org.springframework:spring-tx")
}
