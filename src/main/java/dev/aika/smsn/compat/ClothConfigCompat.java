package dev.aika.smsn.compat;

import dev.aika.smsn.SMSN;
import dev.aika.smsn.api.ModPlatform;
import dev.aika.smsn.client.gui.screen.MissingClothConfigScreen;
import net.minecraft.client.gui.screens.Screen;
//? if fabric {
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
//?} elif forge {
/*import net.minecraft.client.Minecraft;
*///?} else {
/*import net.neoforged.fml.ModContainer;
*///?}

//? if fabric {
public final class ClothConfigCompat implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ClothConfigCompat::createScreen;
    }

    private static Screen createScreen(Screen parent) {
        if (!ModPlatform.isModLoaded("cloth-config") && !ModPlatform.isModLoaded("cloth-config2")) {
            return new MissingClothConfigScreen(parent);
        }
        return ClothConfigScreen.builder()
                .setParent(parent).setModId(SMSN.MOD_ID)
                .setConfig(SMSN.CONFIG).setMixinManager(SMSN.MixinManager)
                .build();
    }
}
//?} elif forge {
/*public final class ClothConfigCompat {
    private ClothConfigCompat() {
    }

    public static Screen setup(Minecraft ignoredMinecraft, Screen parent) {
        if (!ModPlatform.isModLoaded("cloth_config")) return new MissingClothConfigScreen(parent);
        return ClothConfigScreen.builder()
                .setParent(parent).setModId(SMSN.MOD_ID)
                .setConfig(SMSN.CONFIG).setMixinManager(SMSN.MixinManager)
                .build();
    }
}
*///?} else {
/*public final class ClothConfigCompat {
    private ClothConfigCompat() {
    }

    public static Screen setup(ModContainer ignoredModContainer, Screen parent) {
        if (!ModPlatform.isModLoaded("cloth_config")) return new MissingClothConfigScreen(parent);
        return ClothConfigScreen.builder()
                .setParent(parent).setModId(SMSN.MOD_ID)
                .setConfig(SMSN.CONFIG).setMixinManager(SMSN.MixinManager)
                .build();
    }
}
*///?}
