package dev.aika.smsn.api;

//? if fabric {
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
//?} elif forge {
/*import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.forgespi.language.IModInfo;
*///?} else {
/*import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModInfo;
*///?}

@SuppressWarnings("unused")
public final class ModPlatform {
    private ModPlatform() {
    }

    public static boolean isClient() {
        //? if fabric {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        //?} else {
        /*return FMLEnvironment.getDist().isClient();
        *///?}
    }

    public static boolean isModLoaded(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().isModLoaded(modId);
        //?} else {
        /*return FMLLoader.getCurrent().getLoadingModList().getModFileById(modId) != null;
        *///?}
    }

    //? if !fabric {
    /*private static IModInfo findMod(String modId) {
        var file = FMLLoader.getCurrent().getLoadingModList().getModFileById(modId);
        if (file == null) return null;
        for (var mod : file.getMods()) {
            if (modId.equals(mod.getModId())) return mod;
        }
        return null;
    }
    *///?}

    public static String getModName(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(container -> container.getMetadata().getName())
                .orElse(null);
        //?} else {
        /*var mod = findMod(modId);
        return mod == null ? null : mod.getDisplayName();
        *///?}
    }
}
