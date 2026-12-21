package dev.aika.smsn.mixin.xaero.minimap;

//? if =1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.IXaeroMinimap;

@Mixin(value = xaero.common.patreon.Patreon.class, remap = false)
public abstract class PatreonMixin {
    @SuppressWarnings("SpellCheckingInspection")
    @Inject(method = "checkPatreon(Lxaero/common/IXaeroMinimap;)V", at = @At("HEAD"), cancellable = true)
    private static void onCheckPatreon(IXaeroMinimap modMain, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapPatreonCheck()) ci.cancel();
    }
}
*///?} elif =1.20.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.IXaeroMinimap;

@Mixin(value = xaero.common.patreon.Patreon.class, remap = false)
public class PatreonMixin {
    @Inject(method = "checkPatreon(Lxaero/common/IXaeroMinimap;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onCheckPatreon(IXaeroMinimap modMain, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapPatreonCheck()) ci.cancel();
    }
}
*///?}
