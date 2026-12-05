plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow)
    application
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.bundles.ktor.client)
    implementation(libs.clikt)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(libs.bundles.junit)
    testImplementation(kotlin("test"))

    // The CLI's stdout and stderr are part of the contract (with --json the output must be JSON only).
    // A transitive slf4j-api without a binding prints a warning to stderr, so bind it to nop and stay silent.
    runtimeOnly(libs.slf4j.nop)
}

application {
    mainClass.set("com.readinglist.client.MainKt")
}

// --version must report the version the JAR was actually built with, so the version is written
// into a resource inside the JAR and read from the classpath at run time instead of from the
// current working directory.
val buildInfoDir = layout.buildDirectory.dir("generated/build-info")

val generateBuildInfo by tasks.registering(WriteProperties::class) {
    destinationFile.set(buildInfoDir.map { it.file("build-info.properties") })
    property("version", project.version.toString())
    property("name", "reading-list-client")
}

sourceSets {
    main {
        resources.srcDir(buildInfoDir)
    }
}

tasks.named("processResources") {
    dependsOn(generateBuildInfo)
}

// Lets the unit test assert that the version inside the JAR equals the version of this build
// instead of comparing against a hard-coded constant.
tasks.withType<Test>().configureEach {
    systemProperty("rls.expectedVersion", project.version.toString())
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set("reading-list-client")
    archiveVersion.set(project.version.toString())
    mergeServiceFiles()
    manifest {
        attributes["Main-Class"] = "com.readinglist.client.MainKt"
    }
}
