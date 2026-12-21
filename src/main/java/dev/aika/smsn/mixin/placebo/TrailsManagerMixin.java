package dev.aika.smsn.mixin.placebo;

//? if >=1.21.11 && neoforge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.placebo.patreon.TrailsManager", remap = false)
public abstract class TrailsManagerMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private static void skipTrails(CallbackInfo ci) {
        if (!SMSN.CONFIG.isPlaceboTrails()) ci.cancel();
    }
}
*///?} elif <=1.21.1 && !fabric {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = dev.shadowsoffire.placebo.patreon.TrailsManager.class, remap = false)
public abstract class TrailsManagerMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private static void init(CallbackInfo ci) {
        if (!SMSN.CONFIG.isPlaceboTrails()) ci.cancel();
    }
}
*///?}
