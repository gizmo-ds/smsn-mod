package dev.aika.smsn.mixin.alex;

//? if =1.21.1 && neoforge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = com.github.alexthe666.citadel.CitadelConstants.class, remap = false)
public abstract class CitadelConstantsMixin {
    @Inject(method = "isAprilFools", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onIsAprilFools(CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isCitadelAprilFoolsContent()) cir.setReturnValue(false);
    }
}
*///?} elif forge {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = com.github.alexthe666.citadel.CitadelConstants.class, remap = false)
public class CitadelConstantsMixin {
    @Inject(method = "isAprilFools", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onIsAprilFools(CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isCitadelAprilFoolsContent()) cir.setReturnValue(false);
    }
}
*///?}
