package dev.aika.smsn.mixin.client;

import dev.aika.smsn.event.SMSNClientEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class ScreenMixin {
    @Inject(method = "init()V", at = @At("TAIL"), require = 0)
    private void onTitleInit(CallbackInfo ci) {
        SMSNClientEvents.onTitleInit((Screen) (Object) this);
    }
}
