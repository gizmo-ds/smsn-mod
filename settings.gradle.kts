@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
    }
}

plugins {
    id("dev.kikugie.stonecutter") version providers.gradleProperty("stonecutter")
    id("dev.kikugie.loom-back-compat") version providers.gradleProperty("loom-back-compat")
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        fun match(project: String, vararg loaders: String, version: String = project) {
            for (loader in loaders) version("$project-$loader", version).buildscript("build.$loader.gradle.kts")
        }

        match("1.18.2", "fabric", "forge")
        match("1.19.2", "fabric", "forge")
        match("1.20.1", "fabric", "forge")
        match("1.21.1", "fabric", "neoforge")
        match("1.21.6", "fabric", "neoforge")
        match("1.21.11", "fabric", "neoforge")
        match("26.1.2", "fabric", "neoforge")
        match("26.2", "fabric", "neoforge")
        match("26.3", "fabric", "neoforge")
        match("26.4", "fabric", "neoforge")

        vcsVersion = "26.1.2-fabric"
    }
}

rootProject.name = "smsn"
includeBuild("build-logic")

// Project the root Loom properties into each project's extras for loom-back-compat's
// beforeProject extra-property lookup.
gradle.lifecycle.beforeProject {
    if (path == ":") return@beforeProject
    val loomProperties = listOf("loomx.loom_version", "loomx.loom_unobf_plugin", "loomx.loom_remap_plugin")
    loomProperties.forEach { key ->
        rootProject.findProperty(key)?.let { extra[key] = it }
    }
}
