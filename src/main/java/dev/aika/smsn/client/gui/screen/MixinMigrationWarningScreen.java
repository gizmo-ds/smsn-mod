package dev.aika.smsn.client.gui.screen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class MixinMigrationWarningScreen extends WarningScreen {
    public MixinMigrationWarningScreen(Screen parent) {
        super(
                parent,
                Component.translatable("gui.smsn.mixin_migration_warning.title"),
                Component.translatable("gui.smsn.mixin_migration_warning.message",
                        Component.translatable("config.smsn.patches"))
        );
    }

    @Override
    protected void addButtons(int y) {
        addButton(this.width / 2 - 100, y, 200, CommonComponents.GUI_PROCEED, b -> onClose());
    }
}
