package com.earthrevolution.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Nation {
    /** Same limit as the vanilla loom. */
    public static final int MAX_LAYERS = 6;

    /** A banner pattern id (e.g. minecraft:cross) and a DyeColor id (0-15). */
    public record Layer(String pattern, int dye) {}

    public UUID id = UUID.randomUUID();
    public UUID founder;
    public String name = "";
    public int color = 0xB02E26;
    public int baseDye = 0;
    public final List<Layer> layers = new ArrayList<>();

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        if (founder != null) tag.putUUID("founder", founder);
        tag.putString("name", name);
        tag.putInt("color", color);
        tag.putInt("base", baseDye);
        ListTag list = new ListTag();
        for (Layer layer : layers) {
            CompoundTag entry = new CompoundTag();
            entry.putString("pattern", layer.pattern());
            entry.putInt("dye", layer.dye());
            list.add(entry);
        }
        tag.put("layers", list);
        return tag;
    }

    public static Nation load(CompoundTag tag) {
        Nation nation = new Nation();
        if (tag.hasUUID("id")) nation.id = tag.getUUID("id");
        if (tag.hasUUID("founder")) nation.founder = tag.getUUID("founder");
        nation.name = tag.getString("name");
        nation.color = tag.getInt("color") & 0xFFFFFF;
        nation.baseDye = tag.getInt("base");
        ListTag list = tag.getList("layers", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_LAYERS); i++) {
            CompoundTag entry = list.getCompound(i);
            nation.layers.add(new Layer(entry.getString("pattern"), entry.getInt("dye")));
        }
        return nation;
    }
}
