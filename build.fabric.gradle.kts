@file:Suppress("AvoidDuplicateDependencies")

plugins {
    id("dev.kikugie.loom-back-compat")
    id("smsn.fabric-convention")
}

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    compileOnly(libs.jetbrains.annotations)

    loomx.applyMojangMappings()

    findProperty("deps.fabric_api")?.let { version ->
        modLocalRuntime("net.fabricmc.fabric-api:fabric-api:$version")
    }

    findProperty("deps.modmenu")?.let { version ->
        val modmenu = "com.terraformersmc:modmenu:$version"
        // Older Mod Menu releases pull a second, remapped Fabric Loader onto the classpath.
        modCompileOnly(modmenu) { exclude(group = "net.fabricmc", module = "fabric-loader") }
        modLocalRuntime(modmenu) { exclude(group = "net.fabricmc", module = "fabric-loader") }
    }

    findProperty("deps.cloth_config")?.let { version ->
        modApi("me.shedaniel.cloth:cloth-config-fabric:$version") {
            exclude(group = "net.fabricmc.fabric-api")
            exclude(group = "net.fabricmc", module = "fabric-loader")
        }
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

loom {
    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1")
    }

    runConfigs.maybeCreate("client").apply {
        runDirectory = rootProject.file("runs/client")
        programArguments.addAll("--username", "Dev")
    }
    runConfigs.maybeCreate("server").apply {
        runDirectory = rootProject.file("runs/server/${sc.current.version}")
    }
    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        jvmArguments.add("-Dmixin.debug.export=true")
    }

    mods {
        create("mod.id"()) { sourceSet(sourceSets.main.get()) }
    }
}

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
