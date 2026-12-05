import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.kotlin) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// Single source of truth for the version: the default is a development version and a release
// build overrides it with -PreleaseVersion=1.0.0. The same value is applied to both JARs,
// to build-info.properties and to the release artefact names.
val effectiveVersion: String = (findProperty("releaseVersion") as String?) ?: "0.1.0-dev"

allprojects {
    group = "com.readinglist"
    version = effectiveVersion

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.serialization")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "jacoco")

    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        kotlinOptions {
            jvmTarget = "17"
            freeCompilerArgs = freeCompilerArgs + "-Xjsr305=strict"
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // Every module must actually execute tests: if a filter matches nothing the build fails,
        // so a misconfigured filter cannot produce a fake green.
        filter.isFailOnNoMatchingTests = true
        testLogging {
            events("passed", "failed", "skipped")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
        finalizedBy(tasks.named("jacocoTestReport"))
    }

    tasks.withType<JacocoReport>().configureEach {
        dependsOn(tasks.withType<Test>())
        reports {
            xml.required.set(true)
            html.required.set(true)
            csv.required.set(false)
        }
    }

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.file(".detekt-config.yml"))
        source.setFrom(files("src/main/kotlin", "src/test/kotlin"))
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.2.1")
        verbose.set(false)
        outputToConsole.set(true)
    }
}

// ---------------------------------------------------------------- quality gate
// One command runs everything: compile, unit tests, static analysis, coverage and the end-to-end suite.
val gateModules = listOf("shared", "service", "client", "integration-tests")

// A module whose test source set is empty makes its test task NO-SOURCE, and a task that never
// starts cannot fail. The gate would then report green with a whole module unexercised — which is
// what happened here once, while the end-to-end suite was still being written. This check reads the
// results afterwards and refuses to pass on a module that produced none.
val assertEveryModuleRanTests by tasks.registering {
    group = "verification"
    description = "Fails when a module in the gate produced no test results at all."

    gateModules.forEach { module -> dependsOn(":$module:test") }

    doLast {
        val silent =
            gateModules.filter { module ->
                val results = layout.projectDirectory.dir("$module/build/test-results/test").asFile
                results.listFiles().orEmpty().none { it.name.startsWith("TEST-") && it.extension == "xml" }
            }
        check(silent.isEmpty()) {
            "no test results were produced by: ${silent.joinToString(", ")}; " +
                "an empty test source set must not look like a passing gate."
        }
    }
}

tasks.register("qualityGate") {
    group = "verification"
    description = "Build, test, analyse, measure coverage and run the end-to-end suite."

    dependsOn(gateModules.map { ":$it:build" })
    dependsOn(gateModules.map { ":$it:detekt" })
    dependsOn(gateModules.map { ":$it:ktlintCheck" })
    dependsOn(gateModules.map { ":$it:jacocoTestReport" })
    dependsOn(":integration-tests:test")
    dependsOn(assertEveryModuleRanTests)

    doLast {
        println("qualityGate: all modules built, tested, analysed and covered.")
    }
}

tasks.register("printVersion") {
    group = "help"
    description = "Prints the version that would be used for this build."
    doLast { println(effectiveVersion) }
}
