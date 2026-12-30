package com.earthrevolution.network;

import com.earthrevolution.EarthRevolution;
import com.earthrevolution.NationService;
import com.earthrevolution.client.ClientHooks;
import com.earthrevolution.data.EarthData;
import com.earthrevolution.data.Nation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;

public final class ModNetwork {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(EarthRevolution.ID, path));
    }

    /** Server -> client: all nations and towns. */
    public record Sync(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = payloadType("sync");
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC =
                ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Sync::new, Sync::tag).cast();
        @Override public Type<Sync> type() { return TYPE; }
    }

    /** Server -> client: open, close or show an error on a screen. */
    public record Screen(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Screen> TYPE = payloadType("screen");
        public static final StreamCodec<RegistryFriendlyByteBuf, Screen> CODEC =
                ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Screen::new, Screen::tag).cast();
        @Override public Type<Screen> type() { return TYPE; }
    }

    /** Client -> server: a form was submitted. */
    public record Action(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Action> TYPE = payloadType("action");
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Action::new, Action::tag).cast();
        @Override public Type<Action> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (payload, context) -> ClientHooks.sync(payload.tag()));
        registrar.playToClient(Screen.TYPE, Screen.CODEC, (payload, context) -> ClientHooks.screen(payload.tag()));
        registrar.playToServer(Action.TYPE, Action.CODEC, ModNetwork::handle);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new Sync(EarthData.get(player.server).write(new CompoundTag())));
    }

    public static void syncAll(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(new Sync(EarthData.get(server).write(new CompoundTag())));
    }

    public static void open(ServerPlayer player, String screen, BlockPos pos, UUID nation, UUID town) {
        CompoundTag tag = new CompoundTag();
        tag.putString("screen", screen);
        if (pos != null) tag.putLong("pos", pos.asLong());
        if (nation != null) tag.putUUID("nation", nation);
        if (town != null) tag.putUUID("town", town);
        PacketDistributor.sendToPlayer(player, new Screen(tag));
    }

    /** True if the player is close to a townhall block at the position sent by the client. */
    private static boolean atTownhall(ServerPlayer player, BlockPos pos) {
        return player.blockPosition().closerThan(pos, 10)
                && player.level().isLoaded(pos)
                && player.level().getBlockState(pos).is(EarthRevolution.TOWNHALL.get());
    }

    private static void handle(Action payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        CompoundTag tag = payload.tag();
        BlockPos pos = tag.contains("pos") ? BlockPos.of(tag.getLong("pos")) : null;
        Component error = null;

        switch (tag.getString("action")) {
            case "nation" -> {
                UUID existing = tag.hasUUID("nation") ? tag.getUUID("nation") : null;
                Nation draft = Nation.load(tag.getCompound("draft"));
                draft.id = UUID.randomUUID();
                error = NationService.saveNation(player, draft, existing);
                // Founded from a townhall: go straight to the town screen.
                if (error == null && existing == null && pos != null) {
                    open(player, "town", pos, draft.id, null);
                    return;
                }
            }
            case "create_town" -> error = pos != null && atTownhall(player, pos)
                    ? NationService.createTown(player, tag.getUUID("nation"), tag.getString("name"), pos)
                    : NationService.error("no_townhall");
            case "rename_town" -> error = NationService.renameTown(player, tag.getUUID("town"), tag.getString("name"));
            default -> { return; }
        }

        if (error == null) {
            open(player, "close", null, null, null);
        } else {
            CompoundTag reply = new CompoundTag();
            reply.putString("screen", "error");
            reply.putString("error", Component.Serializer.toJson(error, player.registryAccess()));
            PacketDistributor.sendToPlayer(player, new Screen(reply));
        }
    }
}
