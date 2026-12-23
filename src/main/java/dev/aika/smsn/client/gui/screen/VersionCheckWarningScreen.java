package dev.aika.smsn.client.gui.screen;

import dev.aika.smsn.SMSNPlatform;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class VersionCheckWarningScreen extends WarningScreen {
    public VersionCheckWarningScreen(Screen parent) {
        super(
                parent,
                Component.translatable("gui.smsn.version_check_warning.title"),
                //? if fabric {
                Component.translatable("gui.smsn.version_check_warning.modmenu_warn")
                //?} elif forge {
                /*Component.translatable("gui.smsn.version_check_warning.forge_warn")
                *///?} else {
                /*Component.translatable("gui.smsn.version_check_warning.neoforge_warn")
                *///?}
        );
    }

    @Override
    protected void addButtons(int y) {
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.smsn.version_check_warning.disable_version_check"),
                b -> {
                    SMSNPlatform.setModVersionCheckEnabled(false);
                    show(this.parent);
                }
        ).bounds(this.width / 2 - 148 - 2, y, 148, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_PROCEED,
                b -> show(this.parent)
        ).bounds(this.width / 2 + 2, y, 148, 20).build());
    }
}
