package dev.aika.smsn.mixin.vazkii.botania;

//? if =1.20.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = vazkii.botania.common.handler.ContributorList.class, remap = false)
public abstract class ContributorListMixin {
    @Inject(method = "fetch", at = @At("HEAD"), cancellable = true)
    private static void fetch(CallbackInfo ci) {
        if (!SMSN.CONFIG.isBotaniaContributorCheck()) ci.cancel();
    }
}
*///?}
