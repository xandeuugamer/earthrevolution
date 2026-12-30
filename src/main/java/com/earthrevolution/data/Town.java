package com.earthrevolution.data;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public class Town {
    public static final int DEFAULT_RADIUS = 25;

    public UUID id = UUID.randomUUID();
    public UUID nation;
    public String name = "";
    public String dimension = "minecraft:overworld";
    public int x, y, z;
    public int radius = DEFAULT_RADIUS;

    public boolean contains(int px, int pz) {
        long dx = px - x, dz = pz - z;
        return dx * dx + dz * dz <= (long) radius * radius;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putUUID("nation", nation);
        tag.putString("name", name);
        tag.putString("dimension", dimension);
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
        tag.putInt("radius", radius);
        return tag;
    }

    public static Town load(CompoundTag tag) {
        Town town = new Town();
        town.id = tag.getUUID("id");
        town.nation = tag.getUUID("nation");
        town.name = tag.getString("name");
        town.dimension = tag.getString("dimension");
        town.x = tag.getInt("x");
        town.y = tag.getInt("y");
        town.z = tag.getInt("z");
        town.radius = tag.getInt("radius");
        return town;
    }
}
