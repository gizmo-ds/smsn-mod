@file:Suppress("AvoidDuplicateDependencies")

plugins {
    id("net.neoforged.moddev.legacyforge")
    id("smsn.forge-convention")
}

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    compileOnly(libs.jetbrains.annotations)

    findProperty("deps.cloth_config")?.let { version ->
        modImplementation("me.shedaniel.cloth:cloth-config-forge:$version")
    }

    annotationProcessor("${libs.mixin.processor.get()}:processor")
    implementation(libs.mixinextras.forge)
    compileOnly(libs.mixinextras.common)
}

publishMods {
    if ("curseforge" in platforms.names) {
        curseforge {
            if (findProperty("deps.cloth_config") != null) optional("cloth-config")
            client = true
            server = true
        }
    }
}

legacyForge {
    version = "deps.forge"()

    mods {
        register("mod.id"()) { sourceSet(sourceSets.main.get()) }
    }

    runs {
        register("client") {
            client()
            gameDirectory = rootProject.file("runs/client")
        }
        register("server") {
            server()
            gameDirectory = rootProject.file("runs/server/${sc.current.version}")
            programArguments.add("--nogui")
        }
        configureEach {
            disableIdeRun()
            loggingConfigFile = rootProject.file("build-logic/src/main/resources/log4j2.xml")
        }
    }
}

mixin {
    add(sourceSets.main.get(), "smsn.refmap.json")
    config("smsn.mixins.json")
}

tasks.jar {
    manifest.attributes("MixinConfigs" to "smsn.mixins.json")
}

tasks.matching { it.name == "createMinecraftArtifacts" }.configureEach {
    dependsOn("stonecutterGenerate")
}

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
