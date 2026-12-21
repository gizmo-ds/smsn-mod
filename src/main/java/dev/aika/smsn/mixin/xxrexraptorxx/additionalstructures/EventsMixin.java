package dev.aika.smsn.mixin.xxrexraptorxx.additionalstructures;

//? if =1.21.1 && fabric {
/*import dev.aika.smsn.SMSN;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xxrexraptorxx.additionalstructures.Events;

@Mixin(value = Events.class, remap = false)
public abstract class EventsMixin {
    @Inject(method = "lambda$register$8", at = @At("HEAD"), cancellable = true)
    private static void register(CallbackInfo ci) {
        if (!SMSN.CONFIG.isStopModRepostsMessages()) ci.cancel();
    }
}
*///?} elif =1.21.1 && neoforge {
/*import dev.aika.smsn.SMSN;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xxrexraptorxx.additionalstructures.utils.Events;

import java.net.URL;

@Mixin(value = Events.class, remap = false)
public abstract class EventsMixin {
    @Inject(method = "SupporterCheck", at = @At("HEAD"), cancellable = true)
    private static void SupporterCheck(URL url, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isXxRexRaptorxXModsSupporterCheck()) cir.setReturnValue(false);
    }

    @Inject(method = "SupporterRewards", at = @At("HEAD"), cancellable = true)
    private static void SupporterRewards(PlayerEvent.PlayerLoggedInEvent event, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXxRexRaptorxXModsSupporterCheck()) ci.cancel();
    }

    @Inject(method = "onPlayerLogin", at = @At("HEAD"), cancellable = true)
    private static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event, CallbackInfo ci) {
        if (!SMSN.CONFIG.isStopModRepostsMessages()) ci.cancel();
    }
}
*///?} elif forge {
/*import dev.aika.smsn.SMSN;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xxrexraptorxx.additionalstructures.utils.Events;

import java.net.URL;

@Mixin(value = Events.class, remap = false)
public abstract class EventsMixin {
    @Inject(method = "SupporterCheck", at = @At("HEAD"), cancellable = true)
    private static void SupporterCheck(URL url, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isXxRexRaptorxXModsSupporterCheck()) cir.setReturnValue(false);
    }

    @Inject(method = "SupporterRewards", at = @At("HEAD"), cancellable = true)
    private static void SupporterRewards(PlayerEvent.PlayerLoggedInEvent event, CallbackInfo ci) {
        if (!SMSN.CONFIG.isXxRexRaptorxXModsSupporterCheck()) ci.cancel();
    }
}
*///?}
