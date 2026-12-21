package dev.aika.smsn.mixin.xaero.minimap;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "xaero.common.misc.Internet", remap = false)
public abstract class InternetMixin {
    @Inject(method = "checkModVersion", at = @At("HEAD"), cancellable = true)
    private static void skipVersionCheck(CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapVersionCheck()) ci.cancel();
    }
}
//?} elif =1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.IXaeroMinimap;

@Mixin(value = xaero.common.misc.Internet.class, remap = false)
public abstract class InternetMixin {
    @Inject(method = "checkModVersion", at = @At("HEAD"), cancellable = true)
    private static void onCheckModVersion(IXaeroMinimap modMain, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapVersionCheck()) ci.cancel();
    }
}
*///?} elif =1.20.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.IXaeroMinimap;

@Mixin(value = xaero.common.misc.Internet.class, remap = false)
public class InternetMixin {
    @Inject(method = "checkModVersion", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onCheckModVersion(IXaeroMinimap modMain, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXaeroMapVersionCheck()) ci.cancel();
    }
}
*///?}
