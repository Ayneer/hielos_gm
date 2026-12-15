// FR-ACC-009: the mail sender of dev and qa, which writes each email in the log instead of sending it
// (ADR-001, section 6). It has no Spring stereotype: the configuration registers it by app.mail.mode.
dependencies {
    "implementation"(project(":model"))
    "implementation"("io.projectreactor:reactor-core")
    "implementation"("org.slf4j:slf4j-api")

    "testImplementation"("io.projectreactor:reactor-test")
}
