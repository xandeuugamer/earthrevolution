package com.earthrevolution.client;

import com.earthrevolution.EarthRevolution;
import com.earthrevolution.data.EarthData;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@Mod(value = EarthRevolution.ID, dist = Dist.CLIENT)
public class ClientSetup {
    static final KeyMapping MAP_KEY = new KeyMapping("key.earthrevolution.map",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.earthrevolution");
    private static final MapTerrain.View MINIMAP = new MapTerrain.View("mini", 96);
    static boolean nationColors = true;
    private static int ticks;

    public ClientSetup(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(MAP_KEY));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(EarthRevolution.ID, "minimap"), ClientSetup::minimap));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            MapTerrain.clear();
            ClientHooks.data = new EarthData();
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        MapTerrain.tick(mc);
        if (++ticks % 5 == 0) MINIMAP.update(mc.player.getX(), mc.player.getZ(), 1, nationColors);
        while (MAP_KEY.consumeClick()) mc.setScreen(new WorldMapScreen());
    }

    private static void minimap(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || ticks < 5) return;
        int size = MINIMAP.size;
        int x = g.guiWidth() - size - 6;
        // Stay below the potion effect icons.
        int y = mc.player.getActiveEffects().isEmpty() ? 6 : 56;
        g.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF303030);
        g.blit(MINIMAP.id, x, y, size, size, 0, 0, size, size, size, size);
        int c = size / 2;
        g.fill(x + c - 2, y + c - 2, x + c + 2, y + c + 2, 0xFF000000);
        g.fill(x + c - 1, y + c - 1, x + c + 1, y + c + 1, 0xFFFFFFFF);
        g.drawCenteredString(mc.font, "N", x + c, y + 2, 0xFFFFFF);
        g.drawCenteredString(mc.font, mc.player.getBlockX() + ", " + mc.player.getBlockZ(), x + c, y + size + 5, 0xFFFFFF);
    }
}
