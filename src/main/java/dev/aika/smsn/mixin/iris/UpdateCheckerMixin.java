package dev.aika.smsn.mixin.iris;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.UpdateChecker", remap = false)
public abstract class UpdateCheckerMixin {
    @Inject(method = {"checkForUpdates", "checkBetaUpdates"}, at = @At("HEAD"), cancellable = true)
    private void skipUpdateChecks(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIrisUpdateCheck()) ci.cancel();
    }
}
//?} elif =1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.irisshaders.iris.UpdateChecker.class, remap = false)
public abstract class UpdateCheckerMixin {
    @Inject(method = "checkForUpdates", at = @At("HEAD"), cancellable = true)
    public void checkForUpdates(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIrisUpdateCheck()) ci.cancel();
    }
}
*///?} elif =1.20.1 && fabric {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.coderbot.iris.UpdateChecker.class, remap = false)
public abstract class UpdateCheckerMixin {
    @Inject(method = "checkForUpdates", at = @At("HEAD"), cancellable = true)
    public void checkForUpdates(CallbackInfo ci) {
        if (!SMSN.CONFIG.isIrisUpdateCheck()) ci.cancel();
    }
}
*///?}
