package dev.aika.smsn.mixin.create_tram_additions;

//? if 1.20.1 {
/*import dev.aika.smsn.SMSN;
import dev.aika.smsn.patch.PatchRegistry;
import hu.qliqs.state.JsonMapStorage;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = PatchRegistry.TRAM_ADDITIONS_TARGET, remap = false)
public abstract class TramAdditionsMixin {
    @Shadow
    public static JsonMapStorage jsonMapStorage;

    @Inject(
            method = "lambda$init$0",
            at = @At(value = "INVOKE", target = "Lhu/qliqs/WsClient;<init>(Ljava/net/URI;)V"),
            cancellable = true
    )
    private static void init(MinecraftServer server, CallbackInfo ci) {
        if (SMSN.CONFIG.isCreateTramAdditionsTTS()) return;
        ci.cancel();
        jsonMapStorage.load(server.overworld());
    }

    @Inject(
            method = "lambda$init$1",
            at = @At(value = "INVOKE", target = "Lhu/qliqs/WsClient;close()V"),
            cancellable = true
    )
    private static void close(MinecraftServer server, CallbackInfo ci) {
        if (SMSN.CONFIG.isCreateTramAdditionsTTS()) return;
        ci.cancel();
        jsonMapStorage.save();
    }
}
*///?}
