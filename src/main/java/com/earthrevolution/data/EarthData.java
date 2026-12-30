package com.earthrevolution.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** All nations, towns and memberships of a world. Also used to send this data to clients. */
public class EarthData extends SavedData {
    public final Map<UUID, Nation> nations = new LinkedHashMap<>();
    public final Map<UUID, Town> towns = new LinkedHashMap<>();
    /** player -> nation */
    public final Map<UUID, UUID> members = new LinkedHashMap<>();

    public static EarthData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(EarthData::new, (tag, registries) -> read(tag)), "earthrevolution");
    }

    public Nation nation(String name) {
        for (Nation n : nations.values()) if (n.name.equalsIgnoreCase(name)) return n;
        return null;
    }

    public Town town(UUID nation, String name) {
        for (Town t : towns.values()) if (t.nation.equals(nation) && t.name.equalsIgnoreCase(name)) return t;
        return null;
    }

    public Town townAt(String dimension, int x, int z) {
        for (Town t : towns.values()) if (t.dimension.equals(dimension) && t.contains(x, z)) return t;
        return null;
    }

    /** True if a new town centred here would overlap an existing area. */
    public boolean overlaps(String dimension, int x, int z, int radius) {
        for (Town t : towns.values()) {
            long dx = x - t.x, dz = z - t.z, min = radius + t.radius;
            if (t.dimension.equals(dimension) && dx * dx + dz * dz <= min * min) return true;
        }
        return false;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return write(tag);
    }

    public CompoundTag write(CompoundTag tag) {
        ListTag nationList = new ListTag();
        nations.values().forEach(n -> nationList.add(n.save()));
        ListTag townList = new ListTag();
        towns.values().forEach(t -> townList.add(t.save()));
        CompoundTag memberTag = new CompoundTag();
        members.forEach((player, nation) -> memberTag.putUUID(player.toString(), nation));
        tag.put("nations", nationList);
        tag.put("towns", townList);
        tag.put("members", memberTag);
        return tag;
    }

    public static EarthData read(CompoundTag tag) {
        EarthData data = new EarthData();
        ListTag nationList = tag.getList("nations", Tag.TAG_COMPOUND);
        for (int i = 0; i < nationList.size(); i++) {
            Nation n = Nation.load(nationList.getCompound(i));
            data.nations.put(n.id, n);
        }
        ListTag townList = tag.getList("towns", Tag.TAG_COMPOUND);
        for (int i = 0; i < townList.size(); i++) {
            Town t = Town.load(townList.getCompound(i));
            data.towns.put(t.id, t);
        }
        CompoundTag memberTag = tag.getCompound("members");
        for (String key : memberTag.getAllKeys()) data.members.put(UUID.fromString(key), memberTag.getUUID(key));
        return data;
    }
}
