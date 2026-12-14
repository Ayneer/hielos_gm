// NFR-TST-001: line and branch coverage of all production code, measured with JaCoCo.
// The build fails below the minimum (80 %) and warns below the target (100 %). No class is left out.
// The report aggregates the project that applies this script and every project it depends on (ADR-004):
// in the real build that is app-service, so the rule covers the code of every subproject together.

import java.math.BigDecimal
import java.math.RoundingMode
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

apply(plugin = "jacoco")
apply(plugin = "jacoco-report-aggregation")

val minimumCoverage = BigDecimal("0.80")
val targetCoverage = BigDecimal.ONE

configure<JacocoPluginExtension> {
    toolVersion = "0.8.16"
}

val coverageReport = tasks.named<JacocoReport>("testCodeCoverageReport") {
    reports {
        xml.required = true
        html.required = true
    }
    val xmlReport = reports.xml.outputLocation
    val htmlReport = reports.html.outputLocation
    doLast {
        val factory = DocumentBuilderFactory.newInstance()
        // The report declares a DTD that is not needed to read it.
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        val report = factory.newDocumentBuilder().parse(xmlReport.get().asFile).documentElement
        val ratios = mutableMapOf<String, BigDecimal?>()
        val counters = report.childNodes
        for (index in 0 until counters.length) {
            val counter = counters.item(index) as? Element ?: continue
            if (counter.tagName != "counter") {
                continue
            }
            val covered = counter.getAttribute("covered").toBigDecimal()
            val total = covered + counter.getAttribute("missed").toBigDecimal()
            ratios[counter.getAttribute("type")] =
                if (total.signum() == 0) null else covered.divide(total, 4, RoundingMode.DOWN)
        }

        fun describe(type: String): String {
            val ratio = ratios[type] ?: return "none"
            return ratio.movePointRight(2).setScale(1, RoundingMode.DOWN).toPlainString() + " %"
        }

        logger.lifecycle(
            "Coverage: lines ${describe("LINE")}, branches ${describe("BRANCH")} " +
                "(minimum ${minimumCoverage.movePointRight(2).toPlainString()} %, target 100 %)"
        )
        if (listOf("LINE", "BRANCH").any { (ratios[it] ?: targetCoverage) < targetCoverage }) {
            logger.warn(
                "Coverage is below the 100 % target. Details: " +
                    htmlReport.get().file("index.html").asFile.toURI()
            )
        }
    }
}

tasks.named<Test>("test") {
    finalizedBy(coverageReport)
}

val coverageVerification = tasks.register<JacocoCoverageVerification>("testCodeCoverageVerification") {
    // The summary of the report is shown before a possible failure.
    dependsOn(coverageReport)
    // The rule reads exactly what the aggregated report measured.
    executionData.from(coverageReport.map { it.executionData })
    classDirectories.from(coverageReport.map { it.classDirectories })
    sourceDirectories.from(coverageReport.map { it.sourceDirectories })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = minimumCoverage
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = minimumCoverage
            }
        }
    }
}

tasks.named("check") {
    dependsOn(coverageVerification)
}
