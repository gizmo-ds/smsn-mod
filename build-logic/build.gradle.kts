import java.util.Properties

plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
    gradlePluginPortal()
    maven("https://maven.fabricmc.net/") { name = "FabricMC" }
    maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
}

// Inspect refresh candidates with the runtime's ASM-only matcher, without building Minecraft.
sourceSets.main {
    java.srcDir("../src/main/java")
    java.include("dev/aika/smsn/patch/StaticRefresh.java")
}

val rootProperties = Properties().apply { file("../gradle.properties").inputStream().use(::load) }

dependencies {
    implementation("tools.jackson.core:jackson-core:3.2.4")
    implementation("tools.jackson.core:jackson-databind:3.2.4")
    implementation("org.snakeyaml:snakeyaml-engine:3.0.1")
    implementation("io.hotmoka:toml4j:0.7.3")
    implementation("org.ow2.asm:asm-tree:9.9.1")
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")

    fun implementationPlugin(dep: String, version: String) = implementation("$dep:$dep.gradle.plugin:$version")
    implementationPlugin("dev.kikugie.stonecutter", rootProperties.getProperty("stonecutter"))
    implementationPlugin("me.modmuss50.mod-publish-plugin", "2.2.1")
}

tasks.test { useJUnitPlatform() }
