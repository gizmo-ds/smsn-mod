package dev.aika.smsn.mixin.ipn;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.anti_ad.mc.ipnext.IPNInfoManager", remap = false)
public abstract class IPNInfoManagerMixin {
    @Inject(method = {"doCheckVersion", "doSessionKeepAlive"}, at = @At("HEAD"), cancellable = true)
    private void skipNetworkTimers(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIpnUpdateCheckAndUserTracking()) ci.cancel();
    }
}
//?} elif =1.21.1 && neoforge {
/*import dev.aika.smsn.SMSN;
import org.anti_ad.mc.ipnext.IPNInfoManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = IPNInfoManager.class, remap = false)
public abstract class IPNInfoManagerMixin {
    @Inject(method = "doCheckVersion", at = @At("HEAD"), cancellable = true)
    public void dontDoCheckVersion(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIpnUpdateCheckAndUserTracking()) ci.cancel();
    }

    @Inject(method = "doSessionKeepAlive", at = @At("HEAD"), cancellable = true)
    public void dontDoSessionKeepAlive(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIpnUpdateCheckAndUserTracking()) ci.cancel();
    }
}
*///?} elif forge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = org.anti_ad.mc.ipnext.IPNInfoManager.class, remap = false)
public abstract class IPNInfoManagerMixin {
    @Inject(method = "doCheckVersion", at = @At("HEAD"), cancellable = true)
    public void dontDoCheckVersion(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIpnUpdateCheckAndUserTracking()) ci.cancel();
    }

    @Inject(method = "doSessionKeepAlive", at = @At("HEAD"), cancellable = true)
    public void dontDoSessionKeepAlive(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIpnUpdateCheckAndUserTracking()) ci.cancel();
    }
}
*///?}
