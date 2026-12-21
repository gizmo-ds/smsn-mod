package dev.aika.smsn.mixin.actuallyadditions;

//? if =1.21.1 && neoforge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = de.ellpeck.actuallyadditions.mod.misc.special.ThreadSpecialFetcher.class, remap = false)
public class ThreadSpecialFetcherMixin {
    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    public void run(CallbackInfo ci) {
        if (!SMSN.CONFIG.isActuallyAdditionsSpecialPeopleStuff()) ci.cancel();
    }
}
*///?}
