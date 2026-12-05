plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.bundles.junit)
    testImplementation(kotlin("test"))
    // The contract suite reads docs/api/openapi.yaml at run time, so the document is the source of
    // the expectations rather than a copy of them.
    testImplementation(libs.snakeyaml)
}

// The end-to-end suite runs the real JAR processes rather than functions inside the modules,
// so the absolute paths of the two JARs built from this commit are passed in as system properties.
val serviceJar =
    rootProject.layout.projectDirectory
        .file("service/build/libs/reading-list-service-${project.version}.jar")
val clientJar =
    rootProject.layout.projectDirectory
        .file("client/build/libs/reading-list-client-${project.version}.jar")
val contract = rootProject.layout.projectDirectory.file("docs/api/openapi.yaml")

tasks.test {
    dependsOn(":service:shadowJar", ":client:shadowJar")
    systemProperty("rls.serviceJar", serviceJar.asFile.absolutePath)
    systemProperty("rls.clientJar", clientJar.asFile.absolutePath)
    systemProperty("rls.contract", contract.asFile.absolutePath)
    // Zero executed tests is treated as a failure so a NO-SOURCE run cannot look green.
    filter.isFailOnNoMatchingTests = true
    maxParallelForks = 1
    testLogging {
        showStandardStreams = true
    }
}
