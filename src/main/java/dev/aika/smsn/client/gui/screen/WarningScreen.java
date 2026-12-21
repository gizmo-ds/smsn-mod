package dev.aika.smsn.client.gui.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;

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

        this.addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> drawBackground(this, graphics));

        var body = new MultiLineTextWidget(this.message, this.font).setMaxWidth(300).setCentered(true);
        this.messageHeight = body.getHeight();
        int messageY = this.height / 2 - this.messageHeight / 2;
        body.setPosition(this.width / 2 - body.getWidth() / 2, messageY);
        this.addRenderableOnly(body);

        var heading = new StringWidget(this.title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), this.font);
        heading.setPosition(this.width / 2 - heading.getWidth() / 2, messageY - heading.getHeight() - 15);
        this.addRenderableOnly(heading);

        this.addButtons(height / 2 + this.messageHeight / 2 + 15);
    }

    private static void drawBackground(Screen screen, Object graphics) {
        for (String name : new String[]{"extractBlurredBackground", "renderBackground"}) {
            try {
                for (Method method : Screen.class.getDeclaredMethods()) {
                    if (method.getName().equals(name) && method.getParameterCount() == 1) {
                        method.setAccessible(true);
                        method.invoke(screen, graphics);
                        return;
                    }
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Unable to render warning background", e);
            }
        }
        throw new IllegalStateException("Minecraft has no supported warning background method");
    }

    public static void show(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    protected void addButtons(int y) {
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_PROCEED,
                b -> show(this.parent)
        ).bounds(this.width / 2 - 200 / 2, y, 200, 20).build());
    }
}
