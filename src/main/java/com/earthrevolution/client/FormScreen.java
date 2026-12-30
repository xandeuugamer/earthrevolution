package com.earthrevolution.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class FormScreen extends Screen {
    Component error;

    protected FormScreen(Component title) {
        super(title);
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("gui.earthrevolution." + key, args);
    }

    protected int top() {
        return Math.max(4, height / 2 - 112);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, top(), 0xFFFFFF);
        if (error != null) g.drawCenteredString(font, error, width / 2, Math.min(height - 10, top() + 228), 0xFF5555);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
