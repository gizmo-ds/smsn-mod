package dev.aika.smsn.mixin.unionlib;

//? if >=1.20.1 <=1.21.1 {
/*import com.google.common.collect.ImmutableMap;
import com.stereowalker.unionlib.supporter.Cosmetic;
import dev.aika.smsn.SMSN;
import dev.aika.smsn.patch.PatchRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.util.Map;

@Pseudo
@Mixin(targets = PatchRegistry.COSMETICS_TARGET, remap = false)
public abstract class CosmeticCacheMixin {
    @Shadow
    private static Map<String, Cosmetic> ALL_COSMETICS;

    @Shadow
    protected static Cosmetic NONE;

    @Inject(method = "obtainAllCosmetics", at = @At("HEAD"), cancellable = true)
    private static void obtainAllCosmetics(File cache, File variantCache, File segmentCache, boolean createCache, CallbackInfo ci) {
        if (SMSN.CONFIG.isUnionLibCosmeticsFeature()) return;
        if (ALL_COSMETICS.isEmpty()) ALL_COSMETICS = ImmutableMap.<String, Cosmetic>builder().put("", NONE).build();
        ci.cancel();
    }
}
*///?}
