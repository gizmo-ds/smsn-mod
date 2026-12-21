package dev.aika.smsn.mixin.placebo;

//? if >=1.21.11 && neoforge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.placebo.patreon.WingsManager", remap = false)
public abstract class WingsManagerMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private static void skipWings(CallbackInfo ci) {
        if (!SMSN.CONFIG.isPlaceboWings()) ci.cancel();
    }
}
*///?} elif <=1.21.1 && !fabric {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = dev.shadowsoffire.placebo.patreon.WingsManager.class, remap = false)
public abstract class WingsManagerMixin {
    @Inject(method = "init", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;start()V"), cancellable = true)
    private static void init(CallbackInfo ci) {
        if (!SMSN.CONFIG.isPlaceboWings()) ci.cancel();
    }
}
*///?}
