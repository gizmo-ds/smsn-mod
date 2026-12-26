plugins {
    id("dev.kikugie.stonecutter")
    id("smsn.rule-tools")
    id("net.neoforged.moddev") version libs.versions.neoforged.moddev.get() apply false
    id("net.neoforged.moddev.legacyforge") version libs.versions.neoforged.moddev.get() apply false
}

stonecutter active file("versions/current")

allprojects {
    repositories {
        mavenLocal()
        mavenCentral()

        fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
            forRepository { maven(url) { name = alias } }
            filter { groups.forEach(::includeGroup) }
        }
        strictMaven("https://cursemaven.com", "CurseForge", "curse.maven")
        strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
        strictMaven("https://maven.parchmentmc.org", "ParchmentMC", "org.parchmentmc.data")
        strictMaven("https://maven.terraformersmc.com/", "Terraformers", "com.terraformersmc")
        strictMaven("https://maven.shedaniel.me/", "Cloth Config", "me.shedaniel.cloth")
    }
}

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    properties.tags(version, loader)
    constants.match(loader, "fabric", "forge", "neoforge")

    swaps["mod_version"] = "\"${properties.get("mod.version")}\";"
    swaps["minecraft"] = "\"${node.metadata.version}\";"
    constants["modmenu"] = properties.getOrNull("deps.modmenu") != null
    constants["cloth_config"] = properties.getOrNull("deps.cloth_config") != null

    replacements {
        string(current.parsed < "1.19") {
            replace("Component.translatable(", "new net.minecraft.network.chat.TranslatableComponent(")
            replace("Component.literal(", "new net.minecraft.network.chat.TextComponent(")
            replace("net.minecraftforge.client.ConfigScreenHandler", "net.minecraftforge.client.ConfigGuiHandler")
            replace("ConfigScreenHandler.ConfigScreenFactory", "ConfigGuiHandler.ConfigGuiFactory")
        }

        string(current.parsed >= "1.21.9") {
            replace("FMLEnvironment.dist", "FMLEnvironment.getDist()")
            replace("FMLLoader.getLoadingModList()", "FMLLoader.getCurrent().getLoadingModList()")
        }

        string(current.parsed >= "26.1") {
            replace("net.minecraft.client.gui.GuiGraphics", "net.minecraft.client.gui.GuiGraphicsExtractor")
        }

        string(current.parsed >= "26.2") {
            replace("Minecraft.getInstance().setScreen(", "Minecraft.getInstance().gui.setScreen(")
        }

        string(current.parsed >= "26.4") {
            replace("this.addRenderableOnly(", "this.addRenderableWidget(")
        }
    }
}

operator fun String.invoke(): String = project.ext[this] as? String ?: error("No property \"$this\"")
