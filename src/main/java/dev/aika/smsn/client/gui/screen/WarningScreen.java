package dev.aika.smsn.client.gui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
//? if <1.20.1 {
/*import net.minecraft.client.gui.components.MultiLineLabel;
*///?} else {
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
//?}
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class WarningScreen extends Screen {
    protected final Screen parent;
    protected final Component message;
    protected int messageHeight;

    protected WarningScreen(Screen parent, Component title, Component message) {
        super(title);

        this.parent = parent;
        this.message = message;
    }

    @Override
    protected void init() {
        super.init();

        var styledTitle = this.title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        //? if <1.20.1 {
        /*var body = MultiLineLabel.create(this.font, this.message, 300);
        var heading = MultiLineLabel.create(this.font, styledTitle, 300);
        this.messageHeight = body.getLineCount() * this.font.lineHeight;
        int messageY = this.height / 2 - this.messageHeight / 2;
        int headingY = messageY - heading.getLineCount() * this.font.lineHeight - 15;
        this.addRenderableOnly((poseStack, mouseX, mouseY, partialTick) -> {
            this.renderBackground(poseStack);
            heading.renderCentered(poseStack, this.width / 2, headingY);
            body.renderCentered(poseStack, this.width / 2, messageY);
        });
        *///?} else {
        var body = new MultiLineTextWidget(this.message, this.font).setMaxWidth(300).setCentered(true);
        this.messageHeight = body.getHeight();
        int messageY = this.height / 2 - this.messageHeight / 2;
        body.setPosition(this.width / 2 - body.getWidth() / 2, messageY);
        this.addRenderableWidget(body);

        var heading = new StringWidget(styledTitle, this.font);
        heading.setPosition(this.width / 2 - heading.getWidth() / 2, messageY - heading.getHeight() - 15);
        this.addRenderableWidget(heading);
        //?}

        this.addButtons(height / 2 + this.messageHeight / 2 + 15);
    }

    //? if 1.20.1 {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}

    @Override
    public void onClose() {
        show(this.parent);
    }

    public static void show(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    protected void addButton(int x, int y, int width, Component label, Button.OnPress onPress) {
        //? if <1.20.1 {
        /*this.addRenderableWidget(new Button(x, y, width, 20, label, onPress));
        *///?} else {
        this.addRenderableWidget(Button.builder(label, onPress).bounds(x, y, width, 20).build());
        //?}
    }

    protected abstract void addButtons(int y);
}
