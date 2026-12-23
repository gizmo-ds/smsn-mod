package dev.aika.smsn.client.gui.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class MissingClothConfigScreen extends WarningScreen {
    private final static String CLOTH_CONFIG_MODRINTH = "https://modrinth.com/mod/9s6osm5g";
    private final static String CLOTH_CONFIG_CURSEFORGE = "https://www.curseforge.com/minecraft/mc-mods/cloth-config";

    public MissingClothConfigScreen(Screen parent) {
        super(
                parent,
                Component.translatable("gui.smsn.missing_cloth_config.title"),
                Component.translatable("gui.smsn.missing_cloth_config.message")
        );
    }

    @Override
    protected void addButtons(int y) {
        int left = this.width / 2 - 150;
        addButton(left, y, 148, Component.translatable("gui.smsn.missing_cloth_config.curseforge_download"),
                openLink(CLOTH_CONFIG_CURSEFORGE));
        addButton(this.width / 2 + 2, y, 148, Component.translatable("gui.smsn.missing_cloth_config.modrinth_download"),
                openLink(CLOTH_CONFIG_MODRINTH));
        addButton(left, y + 24, 300, CommonComponents.GUI_BACK, b -> onClose());
    }

    private void addButton(int x, int y, int width, Component label, Button.OnPress onPress) {
        //? if <1.20.1 {
        /*this.addRenderableWidget(new Button(x, y, width, 20, label, onPress));
        *///?} else {
        this.addRenderableWidget(Button.builder(label, onPress).bounds(x, y, width, 20).build());
        //?}
    }

    private Button.OnPress openLink(String link) {
        //? if <1.20.1 {
        /*return button -> show(new ConfirmLinkScreen(confirmed -> {
            if (confirmed) net.minecraft.Util.getPlatform().openUri(link);
            show(this);
        }, link, true));
        *///?} elif 1.20.1 {
        /*return ConfirmLinkScreen.confirmLink(link, this, true);
        *///?} else {
        return ConfirmLinkScreen.confirmLink(this, link, true);
        //?}
    }
}
