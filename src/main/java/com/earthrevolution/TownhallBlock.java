package com.earthrevolution;

import com.earthrevolution.data.EarthData;
import com.earthrevolution.data.Town;
import com.earthrevolution.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class TownhallBlock extends Block {
    public TownhallBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player) open(player, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) open(serverPlayer, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void open(ServerPlayer player, BlockPos pos) {
        EarthData data = EarthData.get(player.server);
        Town town = data.townAt(player.level().dimension().location().toString(), pos.getX(), pos.getZ());
        if (town != null) {
            player.sendSystemMessage(Component.translatable("msg.earthrevolution.town_here",
                    town.name, data.nations.get(town.nation).name));
            return;
        }
        ModNetwork.sync(player);
        ModNetwork.open(player, "townhall", pos, null, null);
    }
}
