package dev.aika.smsn;

//? if forge {
/*import dev.aika.smsn.compat.ClothConfigCompat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(SMSN.MOD_ID)
public final class SMSNForge {
    public SMSNForge() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SMSNForge::clientInit);
        SMSN.init();
    }

    // Constructor injection requires Forge 47.3.10 or newer.
    @SuppressWarnings("removal")
    public static void clientInit() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(ClothConfigCompat::setup));
    }
}
*///?}
