package dev.aika.smsn.mixin.aquamirae;

//? if =1.21.1 && neoforge {
/*import com.google.gson.JsonElement;
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings({"MixinAnnotationTarget", "RedundantSuppression"})
@Mixin(value = dev.obscuria.aquamirae.common.patreon.KeepsakeManager.class, remap = false)
public abstract class KeepsakeManagerMixin {
    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "fetchFromSourceWithTimeout", at = @At("HEAD"), cancellable = true)
    private static void fetchFromSourceWithTimeout(CallbackInfoReturnable<JsonElement> cir) {
        if (SMSN.CONFIG.isAquamiraeKeepsakeCheck()) return;
        cir.setReturnValue(null);
    }
}
*///?}
