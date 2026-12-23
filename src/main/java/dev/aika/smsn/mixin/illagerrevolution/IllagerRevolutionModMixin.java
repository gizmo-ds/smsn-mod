package dev.aika.smsn.mixin.illagerrevolution;

//? if 1.20.1 && forge {
/*import dev.aika.smsn.SMSN;
import dev.aika.smsn.patch.PatchRegistry;
import net.BKTeam.illagerrevolutionmod.IllagerRevolutionMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.IOException;
import java.net.HttpURLConnection;

@SuppressWarnings("SpellCheckingInspection")
@Pseudo
@Mixin(targets = PatchRegistry.ILLAGER_REVOLUTION_TARGET, remap = false)
public abstract class IllagerRevolutionModMixin {
    @Redirect(method = "<init>", at = @At(
            value = "INVOKE",
            target = "Ljava/net/HttpURLConnection;setRequestMethod(Ljava/lang/String;)V"
    ))
    public void injected(HttpURLConnection instance, String i) throws IOException {
        if (IllagerRevolutionMod.ACOLYTES_SKIN_UUID == null) IllagerRevolutionMod.ACOLYTES_SKIN_UUID = "";
        if (IllagerRevolutionMod.MAGES_SKIN_UUID == null) IllagerRevolutionMod.MAGES_SKIN_UUID = "";
        if (IllagerRevolutionMod.KNIGHTS_SKIN_UUID == null) IllagerRevolutionMod.KNIGHTS_SKIN_UUID = "";

        if (!SMSN.CONFIG.isIllagerRevolutionPatreon()) throw new IOException();
        else instance.setRequestMethod("GET");
    }
}
*///?}
