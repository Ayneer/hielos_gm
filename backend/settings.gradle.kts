rootProject.name = "hielos-gm-backend"

// Folders of the Bancolombia Clean Architecture scaffold (ADR-004): the domain, the infrastructure
// that implements and exposes it, and the application that assembles everything.
val modules = mapOf(
    ":model" to "domain/model",
    ":usecase" to "domain/usecase",
    ":r2dbc-postgresql" to "infrastructure/driven-adapters/r2dbc-postgresql",
    ":request-fingerprint" to "infrastructure/driven-adapters/request-fingerprint",
    ":password-hasher" to "infrastructure/driven-adapters/password-hasher",
    ":password-token" to "infrastructure/driven-adapters/password-token",
    ":mail-log" to "infrastructure/driven-adapters/mail-log",
    ":reactive-web" to "infrastructure/entry-points/reactive-web",
    ":app-service" to "applications/app-service",
)
modules.forEach { (path, folder) ->
    include(path)
    project(path).projectDir = file(folder)
}
