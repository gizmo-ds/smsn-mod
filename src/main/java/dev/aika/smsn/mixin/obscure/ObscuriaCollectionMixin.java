package dev.aika.smsn.mixin.obscure;

//? if forge {
/*import dev.aika.smsn.SMSN;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@OnlyIn(Dist.CLIENT)
@Mixin(value = com.obscuria.obscureapi.network.ObscuriaCollection.class, remap = false)
public abstract class ObscuriaCollectionMixin {
    @Inject(method = "upload", at = @At("HEAD"), cancellable = true)
    private static void upload(CallbackInfo ci) {
        if (!SMSN.CONFIG.isObscureModsCheck()) ci.cancel();
    }

    @Inject(method = "isLoaded", at = @At("HEAD"), cancellable = true)
    private static void isLoaded(CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(true);
    }

    @Inject(method = "isRunestone*", at = @At("HEAD"), cancellable = true)
    private static void isRunestone(CallbackInfoReturnable<Boolean> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(false);
    }

    @Inject(method = "getCollectionMods", at = @At("HEAD"), cancellable = true)
    private static void getCollectionMods(CallbackInfoReturnable<List<com.obscuria.obscureapi.network.ObscuriaCollection.Mod>> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(List.of());
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true)
    private static void getDescription(CallbackInfoReturnable<List<String>> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(List.of());
    }

    @Inject(method = "getDiscord", at = @At("HEAD"), cancellable = true)
    private static void getDiscord(CallbackInfoReturnable<List<String>> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(List.of());
    }

    @Inject(method = "getGitHub", at = @At("HEAD"), cancellable = true)
    private static void getGitHub(CallbackInfoReturnable<List<String>> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(List.of());
    }

    @Inject(method = "getPatreon", at = @At("HEAD"), cancellable = true)
    private static void getPatreon(CallbackInfoReturnable<List<String>> cir) {
        if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(List.of());
    }

    @Mixin(value = com.obscuria.obscureapi.network.ObscuriaCollection.Mod.class, remap = false)
    public static abstract class Mod {
        @Inject(method = "load", at = @At("HEAD"), cancellable = true)
        private static void load(String modID, CallbackInfoReturnable<com.obscuria.obscureapi.network.ObscuriaCollection.Mod> cir) {
            if (!SMSN.CONFIG.isObscureModsCheck()) cir.setReturnValue(null);
        }
    }
}
*///?}
