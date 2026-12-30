package com.earthrevolution.client;

import com.earthrevolution.data.Nation;
import com.earthrevolution.data.Town;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Terrain explored during this session, plus the textures drawn from it. */
public final class MapTerrain {
    private static final Map<Long, int[]> CHUNKS = new HashMap<>();
    private static ClientLevel level;
    private static int cursor;

    public static void clear() {
        CHUNKS.clear();
        level = null;
        cursor = 0;
    }

    /** Scans a few loaded chunks around the player each tick. */
    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        if (level != mc.level) {
            clear();
            level = mc.level;
        }
        int radius = mc.options.getEffectiveRenderDistance();
        int side = radius * 2 + 1;
        ChunkPos center = mc.player.chunkPosition();
        for (int i = 0; i < 12; i++) {
            cursor = (cursor + 1) % (side * side);
            scan(center.x - radius + cursor % side, center.z - radius + cursor / side);
        }
        // The player's immediate surroundings refresh quickly.
        scan(center.x + mc.player.tickCount % 3 - 1, center.z + mc.player.tickCount / 3 % 3 - 1);
    }

    private static void scan(int cx, int cz) {
        if (!level.getChunkSource().hasChunk(cx, cz)) return;
        LevelChunk chunk = level.getChunk(cx, cz);
        int[] colors = new int[256];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                pos.set((cx << 4) + x, y, (cz << 4) + z);
                int rgb = chunk.getBlockState(pos).getMapColor(level, pos).col;
                int north = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z == 0 ? 0 : z - 1);
                int shade = y > north ? 255 : y < north ? 180 : 220;
                colors[z * 16 + x] = scale(rgb, shade);
            }
        }
        CHUNKS.put(ChunkPos.asLong(cx, cz), colors);
    }

    private static int scale(int rgb, int f) {
        return ((rgb >> 16 & 255) * f / 255) << 16 | ((rgb >> 8 & 255) * f / 255) << 8 | (rgb & 255) * f / 255;
    }

    private static int mix(int a, int b) {
        return ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1);
    }

    /** A square texture showing the world around a point. */
    public static final class View {
        public final ResourceLocation id;
        public final int size;
        private DynamicTexture texture;

        View(String name, int size) {
            this.id = ResourceLocation.fromNamespaceAndPath("earthrevolution", "map/" + name);
            this.size = size;
        }

        void update(double centerX, double centerZ, double blocksPerPixel, boolean nationColors) {
            if (texture == null) {
                texture = new DynamicTexture(size, size, false);
                Minecraft.getInstance().getTextureManager().register(id, texture);
            }
            NativeImage image = texture.getPixels();
            if (image == null || level == null) return;

            double half = size * blocksPerPixel / 2;
            String dimension = level.dimension().location().toString();
            List<Town> towns = !nationColors ? List.of() : ClientHooks.data.towns.values().stream()
                    .filter(t -> t.dimension.equals(dimension)
                            && Math.abs(t.x - centerX) <= half + t.radius
                            && Math.abs(t.z - centerZ) <= half + t.radius)
                    .toList();

            for (int py = 0; py < size; py++) {
                int z = (int) Math.floor(centerZ - half + py * blocksPerPixel);
                for (int px = 0; px < size; px++) {
                    int x = (int) Math.floor(centerX - half + px * blocksPerPixel);
                    int[] chunk = CHUNKS.get(ChunkPos.asLong(x >> 4, z >> 4));
                    int rgb = chunk == null ? 0x151515 : chunk[(z & 15) * 16 + (x & 15)];
                    for (Town town : towns) {
                        if (!town.contains(x, z)) continue;
                        Nation nation = ClientHooks.data.nations.get(town.nation);
                        if (nation == null) continue;
                        double dist = Math.hypot(x - town.x, z - town.z);
                        double edge = Math.max(1.0, blocksPerPixel * 1.5);
                        rgb = dist > town.radius - edge ? nation.color : mix(rgb, nation.color);
                        break;
                    }
                    // NativeImage stores pixels as ABGR.
                    image.setPixelRGBA(px, py, 0xFF000000 | (rgb & 255) << 16 | (rgb & 0xFF00) | rgb >> 16 & 255);
                }
            }
            texture.upload();
        }
    }
}
