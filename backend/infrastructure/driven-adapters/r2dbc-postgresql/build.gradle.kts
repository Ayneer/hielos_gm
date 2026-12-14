// ADR-004: implementations of the repository gateways with R2DBC over PostgreSQL (NFR-DATA-002).
dependencies {
    "implementation"(project(":model"))
    "implementation"("org.springframework.boot:spring-boot-starter-data-r2dbc")
    "implementation"("org.springframework.boot:spring-boot-starter-json")
}
