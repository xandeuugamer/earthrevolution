package com.earthrevolution;

import com.earthrevolution.data.Nation;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

import java.util.Optional;

public final class Banners {
    /** Builds a real vanilla banner item from the nation's design. */
    public static ItemStack stack(Nation nation, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(BannerBlock.byColor(DyeColor.byId(nation.baseDye)));
        var patterns = registries.lookupOrThrow(Registries.BANNER_PATTERN);
        BannerPatternLayers.Builder builder = new BannerPatternLayers.Builder();
        for (Nation.Layer layer : nation.layers) {
            ResourceLocation id = ResourceLocation.tryParse(layer.pattern());
            if (id == null) continue;
            Optional<Holder.Reference<BannerPattern>> pattern =
                    patterns.get(ResourceKey.create(Registries.BANNER_PATTERN, id));
            pattern.ifPresent(p -> builder.add(p, DyeColor.byId(layer.dye())));
        }
        stack.set(DataComponents.BANNER_PATTERNS, builder.build());
        return stack;
    }
}
