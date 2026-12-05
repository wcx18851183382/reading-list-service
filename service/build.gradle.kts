plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow)
    application
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.bundles.ktor.server)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.sqlite.jdbc)
    implementation(libs.slf4j.simple)

    testImplementation(libs.bundles.junit)
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("com.readinglist.service.MainKt")
}

// The application plugin already registers a run task, so only its main class is overridden here;
// registering it again would fail the build.
tasks.named<JavaExec>("run") {
    mainClass.set("com.readinglist.service.MainKt")
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set("reading-list-service")
    archiveVersion.set(project.version.toString())
    mergeServiceFiles()
    manifest {
        attributes["Main-Class"] = "com.readinglist.service.MainKt"
    }
}
