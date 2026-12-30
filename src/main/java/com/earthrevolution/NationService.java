package com.earthrevolution;

import com.earthrevolution.data.EarthData;
import com.earthrevolution.data.Nation;
import com.earthrevolution.data.Town;
import com.earthrevolution.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Server-side rules. Each method returns null on success or the error to show. */
public final class NationService {
    public static final int MAX_NAME = 32;

    public static Component error(String key, Object... args) {
        return Component.translatable("error.earthrevolution." + key, args);
    }

    private static boolean badName(String name) {
        return name.isEmpty() || name.length() > MAX_NAME;
    }

    public static boolean canManage(ServerPlayer player, Nation nation) {
        return player.hasPermissions(2) || player.getUUID().equals(nation.founder);
    }

    /** Creates a nation, or edits it when existing is not null. */
    public static Component saveNation(ServerPlayer player, Nation draft, UUID existing) {
        EarthData data = EarthData.get(player.server);
        draft.name = draft.name.trim();
        if (badName(draft.name)) return error("bad_name");
        Nation sameName = data.nation(draft.name);
        if (sameName != null && !sameName.id.equals(existing)) return error("nation_exists", draft.name);

        if (existing == null) {
            draft.id = UUID.randomUUID();
            draft.founder = player.getUUID();
            data.nations.put(draft.id, draft);
            data.members.put(player.getUUID(), draft.id);
        } else {
            Nation old = data.nations.get(existing);
            if (old == null) return error("no_nation");
            if (!canManage(player, old)) return error("no_permission");
            draft.id = old.id;
            draft.founder = old.founder;
            data.nations.put(draft.id, draft);
        }
        changed(player, data);
        player.sendSystemMessage(Component.translatable("msg.earthrevolution.nation_saved", draft.name));
        return null;
    }

    public static Component createTown(ServerPlayer player, UUID nationId, String name, BlockPos pos) {
        EarthData data = EarthData.get(player.server);
        Nation nation = data.nations.get(nationId);
        if (nation == null) return error("no_nation");
        name = name.trim();
        if (badName(name)) return error("bad_name");
        if (data.town(nationId, name) != null) return error("town_exists", name);
        String dimension = player.level().dimension().location().toString();
        if (data.overlaps(dimension, pos.getX(), pos.getZ(), Town.DEFAULT_RADIUS)) return error("overlap");

        Town town = new Town();
        town.nation = nationId;
        town.name = name;
        town.dimension = dimension;
        town.x = pos.getX();
        town.y = pos.getY();
        town.z = pos.getZ();
        data.towns.put(town.id, town);
        data.members.put(player.getUUID(), nationId);
        changed(player, data);
        player.sendSystemMessage(Component.translatable("msg.earthrevolution.town_founded", name, nation.name));
        return null;
    }

    public static Component renameTown(ServerPlayer player, UUID townId, String name) {
        EarthData data = EarthData.get(player.server);
        Town town = data.towns.get(townId);
        if (town == null) return error("no_town");
        if (!canManage(player, data.nations.get(town.nation))) return error("no_permission");
        name = name.trim();
        if (badName(name)) return error("bad_name");
        Town sameName = data.town(town.nation, name);
        if (sameName != null && sameName != town) return error("town_exists", name);
        town.name = name;
        changed(player, data);
        player.sendSystemMessage(Component.translatable("msg.earthrevolution.town_saved", name));
        return null;
    }

    public static void changed(ServerPlayer player, EarthData data) {
        data.setDirty();
        ModNetwork.syncAll(player.server);
    }
}
