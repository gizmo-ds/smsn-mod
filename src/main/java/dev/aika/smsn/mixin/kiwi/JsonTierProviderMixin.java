package dev.aika.smsn.mixin.kiwi;

//? if >=1.21.11 {
import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Pseudo
@Mixin(targets = "snownee.kiwi.contributor.impl.JsonTierProvider", remap = false)
public abstract class JsonTierProviderMixin {
    @Inject(method = "refresh", at = @At("HEAD"), cancellable = true)
    private void skipTierRefresh(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (!SMSN.CONFIG.isKiwiTier()) cir.setReturnValue(CompletableFuture.completedFuture(null));
    }
}
//?} elif <=1.21.1 {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snownee.kiwi.contributor.impl.JsonTierProvider;

import java.util.concurrent.CompletableFuture;

@Mixin(value = JsonTierProvider.class, remap = false)
public abstract class JsonTierProviderMixin {
    @Inject(method = "refresh", at = @At("HEAD"), cancellable = true)
    private void refresh(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (!SMSN.CONFIG.isKiwiTier()) cir.setReturnValue(new CompletableFuture<>());
    }
}
*///?}
