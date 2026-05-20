plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
    id("org.jetbrains.kotlin.jvm") version "2.3.21"
    id("com.gradleup.shadow") version "9.4.1"
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

repositories {
    mavenCentral()
    maven("https://snapshots.kord.dev")
}

loom {
    mods {
        register("minecord") {
            sourceSet(sourceSets.main.get())
        }
    }
}

// shoutout ai
val shadowInclude: Configuration by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

configurations.implementation.get().extendsFrom(shadowInclude)

dependencies {
    minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
    implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")

    implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
    implementation("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")

    shadowInclude("dev.kord:kord-core:0.18.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
}

project.tasks.findByName("shadowJar")?.let { shadowTask ->
    val groovyTask = shadowTask as groovy.lang.GroovyObject

    groovyTask.setProperty("configurations", listOf(shadowInclude))

    val classifier = groovyTask.getProperty("archiveClassifier") as Property<String>
    classifier.set("shaded")

    (shadowTask as PatternFilterable).exclude("architecturex-common*")
}

project.tasks.findByName("remapJar")?.let { remapTask ->
    val shadowTask = project.tasks.getByName("shadowJar")
    remapTask.dependsOn(shadowTask)

    val groovyRemap = remapTask as groovy.lang.GroovyObject
    val groovyShadow = shadowTask as groovy.lang.GroovyObject

    val archiveFileProvider = groovyShadow.getProperty("archiveFile") as Provider<*>
    val inputFileProperty = groovyRemap.getProperty("inputFile") as Property<Any>

    inputFileProperty.set(archiveFileProvider)
}

tasks.processResources {
    val version = version
    inputs.property("version", version)

    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

tasks.withType(JavaCompile::class.java).configureEach {
    options.release = 25
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    val projectName = project.name
    inputs.property("projectName", projectName)

    from("LICENSE") {
        rename { "${it}_$projectName" }
    }
}

publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}