package com.earthrevolution.client;

import com.earthrevolution.data.EarthData;
import com.earthrevolution.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

/** Entry points for packets. Only ever runs on the client. */
public final class ClientHooks {
    public static EarthData data = new EarthData();

    public static void sync(CompoundTag tag) {
        data = EarthData.read(tag);
    }

    public static void screen(CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = tag.contains("pos") ? BlockPos.of(tag.getLong("pos")) : null;
        UUID nation = tag.hasUUID("nation") ? tag.getUUID("nation") : null;
        UUID town = tag.hasUUID("town") ? tag.getUUID("town") : null;
        switch (tag.getString("screen")) {
            case "townhall" -> mc.setScreen(new TownhallScreen(pos));
            case "nation" -> mc.setScreen(new NationScreen(pos, nation == null ? null : data.nations.get(nation)));
            case "town" -> mc.setScreen(new TownScreen(pos, nation, town));
            case "close" -> mc.setScreen(null);
            case "error" -> {
                if (mc.screen instanceof FormScreen form && mc.level != null) {
                    form.error = Component.Serializer.fromJson(tag.getString("error"), mc.level.registryAccess());
                }
            }
            default -> {}
        }
    }

    public static void send(CompoundTag tag) {
        PacketDistributor.sendToServer(new ModNetwork.Action(tag));
    }
}
