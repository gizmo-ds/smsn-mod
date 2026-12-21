package dev.aika.smsn.mixin.xaero.lib;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.lib.patreon.Patreon", remap = false)
public abstract class PatreonMixin {
    @Inject(method = "checkPatreon", at = @At("HEAD"), cancellable = true)
    private static void skipPatreonCheck(CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapPatreonCheck()) ci.cancel();
    }
}
//?}
