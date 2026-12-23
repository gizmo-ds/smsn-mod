package dev.aika.smsn;

//? if fabric {
//? if >=1.20.1 {
import com.terraformersmc.modmenu.config.ModMenuConfig;
import com.terraformersmc.modmenu.config.ModMenuConfigManager;
import dev.aika.smsn.api.ModPlatform;
//?}
import net.fabricmc.loader.api.FabricLoader;
//?} elif forge {
/*import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
*///?} else {
/*import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;
*///?}

import java.nio.file.Path;

public final class SMSNPlatform {
    private SMSNPlatform() {
    }

    public static Path getConfigDir() {
        //? if fabric {
        return FabricLoader.getInstance().getConfigDir();
        //?} else {
        /*return FMLPaths.CONFIGDIR.get();
        *///?}
    }

    //? if >=1.20.1 {
    public static boolean isModVersionCheckEnabled() {
        //? if fabric {
        return ModPlatform.isModLoaded("modmenu") && ModMenuConfig.UPDATE_CHECKER.getValue();
        //?} else {
        /*return FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK);
        *///?}
    }

    public static void setModVersionCheckEnabled(boolean enabled) {
        //? if fabric {
        if (!ModPlatform.isModLoaded("modmenu")) return;
        ModMenuConfig.UPDATE_CHECKER.setValue(enabled);
        ModMenuConfigManager.save();
        //?} else {
        /*FMLConfig.updateConfig(FMLConfig.ConfigValue.VERSION_CHECK, enabled);
        *///?}
    }
    //?}
}
