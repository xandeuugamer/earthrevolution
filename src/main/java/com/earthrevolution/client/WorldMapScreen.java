package com.earthrevolution.client;

import com.earthrevolution.data.Nation;
import com.earthrevolution.data.Town;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Full screen map: drag to move, scroll to zoom. */
public class WorldMapScreen extends Screen {
    private static final MapTerrain.View VIEW = new MapTerrain.View("world", 384);
    private double centerX, centerZ;
    /** Screen (GUI) pixels per block. */
    private double zoom = 1.5;
    private boolean started;
    private int age;

    public WorldMapScreen() {
        super(Component.translatable("gui.earthrevolution.world_map"));
    }

    @Override
    protected void init() {
        if (!started) {
            centerX = minecraft.player.getX();
            centerZ = minecraft.player.getZ();
            started = true;
            refresh();
        }
        addRenderableWidget(Button.builder(colorsLabel(), b -> {
            ClientSetup.nationColors = !ClientSetup.nationColors;
            b.setMessage(colorsLabel());
            refresh();
        }).bounds(8, height - 28, 150, 20).build());
    }

    private static Component colorsLabel() {
        return Component.translatable(ClientSetup.nationColors
                ? "gui.earthrevolution.colors_on" : "gui.earthrevolution.colors_off");
    }

    /** Side of the drawn square in GUI pixels. */
    private int side() {
        return Math.max(width, height);
    }

    private void refresh() {
        VIEW.update(centerX, centerZ, side() / zoom / VIEW.size, ClientSetup.nationColors);
    }

    @Override
    public void tick() {
        if (++age % 5 == 0) refresh();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int side = side();
        g.blit(VIEW.id, (width - side) / 2, (height - side) / 2, side, side, 0, 0,
                VIEW.size, VIEW.size, VIEW.size, VIEW.size);
        String dimension = minecraft.level.dimension().location().toString();
        for (Town town : ClientHooks.data.towns.values()) {
            Nation nation = ClientHooks.data.nations.get(town.nation);
            if (nation == null || !town.dimension.equals(dimension)) continue;
            int sx = (int) (width / 2.0 + (town.x - centerX) * zoom);
            int sz = (int) (height / 2.0 + (town.z - centerZ) * zoom);
            g.drawCenteredString(font, town.name, sx, sz - 10, 0xFFFFFF);
            g.drawCenteredString(font, nation.name, sx, sz + 2, ClientSetup.nationColors ? nation.color : 0xC0C0C0);
        }
        int px = (int) (width / 2.0 + (minecraft.player.getX() - centerX) * zoom);
        int pz = (int) (height / 2.0 + (minecraft.player.getZ() - centerZ) * zoom);
        g.fill(px - 3, pz - 3, px + 3, pz + 3, 0xFF000000);
        g.fill(px - 2, pz - 2, px + 2, pz + 2, 0xFFFFFFFF);
        int bx = (int) Math.floor(centerX + (mouseX - width / 2.0) / zoom);
        int bz = (int) Math.floor(centerZ + (mouseY - height / 2.0) / zoom);
        g.drawString(font, "X " + bx + "  Z " + bz, 8, 8, 0xFFFFFF);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != 0) return false;
        centerX -= dragX / zoom;
        centerZ -= dragY / zoom;
        refresh();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        zoom = Math.clamp(zoom * (scrollY > 0 ? 1.25 : 0.8), 0.25, 8);
        refresh();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientSetup.MAP_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
