package dev.aika.smsn.mixin.imb11.mru;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.imb11.mru.API", remap = false)
public abstract class APIMixin {
    @Inject(method = "getKofiSupporters", at = @At("HEAD"), cancellable = true)
    private void skipSupporters(CallbackInfoReturnable<String[]> cir) {
        if (!SMSN.CONFIG.isMruApi()) cir.setReturnValue(new String[0]);
    }
}
//?} elif <=1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = dev.imb11.mru.API.class, remap = false)
public abstract class APIMixin {
    @Inject(method = "getKofiSupporters", at = @At("HEAD"), cancellable = true)
    public void getKofiSupporters(CallbackInfoReturnable<String[]> cir) {
        if (!SMSN.CONFIG.isMruApi()) cir.setReturnValue(new String[0]);
    }
}
*///?}
