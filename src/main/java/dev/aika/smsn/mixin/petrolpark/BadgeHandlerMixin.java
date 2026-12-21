package dev.aika.smsn.mixin.petrolpark;

//? if =1.21.1 && neoforge {
/*import com.petrolpark.core.badge.BadgeHandler;
import dev.aika.smsn.SMSN;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BadgeHandler.class, remap = false)
public abstract class BadgeHandlerMixin {
    @Inject(method = "fetchAndAddBadgesIncludingEarlyBird", at = @At("HEAD"), cancellable = true)
    private static void fetchAndAddBadgesIncludingEarlyBird(ServerPlayer player, CallbackInfo ci) {
        if (!SMSN.CONFIG.isPetrolparkBadgeCheck()) ci.cancel();
    }
}
*///?} elif forge {
/*import dev.aika.smsn.SMSN;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = com.petrolpark.badge.BadgeHandler.class, remap = false)
public abstract class BadgeHandlerMixin {
    @Inject(method = "fetchAndAddBadgesIncludingEarlyBird", at = @At("HEAD"), cancellable = true)
    private static void fetchAndAddBadgesIncludingEarlyBird(ServerPlayer player, CallbackInfo ci) {
        if (!SMSN.CONFIG.isPetrolparkBadgeCheck()) ci.cancel();
    }
}
*///?}
