@file:Suppress("AvoidDuplicateDependencies")

plugins {
    id("net.neoforged.moddev")
    id("smsn.neoforge-convention")
}

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    compileOnly(libs.jetbrains.annotations)

    findProperty("deps.cloth_config")?.let { version ->
        api("me.shedaniel.cloth:cloth-config-neoforge:$version")
    }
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

neoForge {
    version = "deps.neoforge"()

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
            // https://github.com/neoforged/ModDevGradle/issues/353
            disableIdeRun()
            loggingConfigFile = rootProject.file("build-logic/src/main/resources/log4j2.xml")
        }
    }
}

tasks.named("createMinecraftArtifacts") {
    dependsOn("stonecutterGenerate")
}

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
