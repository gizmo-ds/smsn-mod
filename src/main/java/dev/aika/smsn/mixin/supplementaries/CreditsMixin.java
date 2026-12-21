package dev.aika.smsn.mixin.supplementaries;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.common.utils.Credits", remap = false)
public abstract class CreditsMixin {
    @Inject(method = "fetchFromServer", at = @At("HEAD"), cancellable = true)
    private static void skipCreditsFetch(CallbackInfo ci) {
        if (!SMSN.CONFIG.isSupplementariesCreditsCheck()) ci.cancel();
    }
}
//?} elif <=1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.mehvahdjukaar.supplementaries.common.utils.Credits.class, remap = false)
public abstract class CreditsMixin {
    @Inject(method = "fetchFromServer", at = @At("HEAD"), cancellable = true)
    private static void fetchFromServer(CallbackInfo ci) {
        if (!SMSN.CONFIG.isSupplementariesCreditsCheck()) ci.cancel();
    }
}
*///?}
