package com.earthrevolution;

import com.earthrevolution.data.EarthData;
import com.earthrevolution.data.Nation;
import com.earthrevolution.data.Town;
import com.earthrevolution.network.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class ModCommands {
    private static final SuggestionProvider<CommandSourceStack> NATIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(EarthData.get(ctx.getSource().getServer()).nations.values().stream()
                    .map(n -> StringArgumentType.escapeIfRequired(n.name)), builder);

    private static final SuggestionProvider<CommandSourceStack> TOWNS = (ctx, builder) -> {
        EarthData data = EarthData.get(ctx.getSource().getServer());
        Nation nation = data.nation(StringArgumentType.getString(ctx, "nation"));
        return SharedSuggestionProvider.suggest(data.towns.values().stream()
                .filter(t -> nation != null && t.nation.equals(nation.id))
                .map(t -> StringArgumentType.escapeIfRequired(t.name)), builder);
    };

    private static RequiredArgumentBuilder<CommandSourceStack, String> nationArg() {
        return argument("nation", StringArgumentType.string()).suggests(NATIONS);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> townArg() {
        return argument("town", StringArgumentType.string()).suggests(TOWNS);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("earthrevolution")
                .then(literal("nation")
                        .then(literal("create").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ModNetwork.sync(player);
                            ModNetwork.open(player, "nation", null, null, null);
                            return 1;
                        }))
                        .then(literal("list").executes(ModCommands::list))
                        .then(literal("join").then(nationArg().executes(ModCommands::join)))
                        .then(literal("edit").then(nationArg().executes(ModCommands::editNation)))
                        .then(literal("banner").requires(s -> s.hasPermission(2))
                                .then(nationArg().executes(ModCommands::banner))))
                .then(literal("town")
                        .then(literal("create").then(nationArg()
                                .then(argument("town", StringArgumentType.string()).executes(ModCommands::createTown))))
                        .then(literal("edit").then(nationArg().then(townArg().executes(ModCommands::editTown))))
                        .then(literal("delete").then(nationArg().then(townArg().executes(ModCommands::deleteTown))))));
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, Component error) {
        ctx.getSource().sendFailure(error);
        return 0;
    }

    private static Nation findNation(CommandContext<CommandSourceStack> ctx) {
        return EarthData.get(ctx.getSource().getServer()).nation(StringArgumentType.getString(ctx, "nation"));
    }

    private static Town findTown(CommandContext<CommandSourceStack> ctx, Nation nation) {
        return EarthData.get(ctx.getSource().getServer()).town(nation.id, StringArgumentType.getString(ctx, "town"));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        EarthData data = EarthData.get(ctx.getSource().getServer());
        if (data.nations.isEmpty()) return fail(ctx, NationService.error("no_nation"));
        for (Nation n : data.nations.values()) {
            String towns = String.join(", ", data.towns.values().stream()
                    .filter(t -> t.nation.equals(n.id)).map(t -> t.name).toList());
            ctx.getSource().sendSuccess(() -> Component.literal(n.name + ": " + towns)
                    .withStyle(style -> style.withColor(n.color)), false);
        }
        return data.nations.size();
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        EarthData data = EarthData.get(player.server);
        data.members.put(player.getUUID(), nation.id);
        NationService.changed(player, data);
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.earthrevolution.joined", nation.name), false);
        return 1;
    }

    private static int editNation(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        if (!NationService.canManage(player, nation)) return fail(ctx, NationService.error("no_permission"));
        ModNetwork.sync(player);
        ModNetwork.open(player, "nation", null, nation.id, null);
        return 1;
    }

    private static int banner(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        player.getInventory().placeItemBackInInventory(Banners.stack(nation, player.registryAccess()));
        return 1;
    }

    private static int createTown(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        if (!NationService.canManage(player, nation)) return fail(ctx, NationService.error("no_permission"));
        Component error = NationService.createTown(player, nation.id,
                StringArgumentType.getString(ctx, "town"), player.blockPosition());
        return error == null ? 1 : fail(ctx, error);
    }

    private static int editTown(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        Town town = findTown(ctx, nation);
        if (town == null) return fail(ctx, NationService.error("no_town"));
        if (!NationService.canManage(player, nation)) return fail(ctx, NationService.error("no_permission"));
        ModNetwork.sync(player);
        ModNetwork.open(player, "town", null, nation.id, town.id);
        return 1;
    }

    private static int deleteTown(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Nation nation = findNation(ctx);
        if (nation == null) return fail(ctx, NationService.error("no_nation"));
        Town town = findTown(ctx, nation);
        if (town == null) return fail(ctx, NationService.error("no_town"));
        if (!NationService.canManage(player, nation)) return fail(ctx, NationService.error("no_permission"));
        EarthData data = EarthData.get(player.server);
        data.towns.remove(town.id);
        NationService.changed(player, data);
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.earthrevolution.town_deleted", town.name), true);
        return 1;
    }
}
