package com.fartypoopy.sexmod.network;

import com.fartypoopy.sexmod.FapCraft;
import net.minecraft.core.BlockPos;
import com.fartypoopy.sexmod.network.compat.RegistryFriendlyByteBuf;
import com.fartypoopy.sexmod.network.compat.ByteBufCodecs;
import com.fartypoopy.sexmod.network.compat.StreamCodec;
import com.fartypoopy.sexmod.network.compat.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import com.fartypoopy.sexmod.network.compat.RegisterPayloadHandlersEvent;
import com.fartypoopy.sexmod.network.compat.IPayloadContext;

import java.util.List;

/** Original h6 (server to client): start or stop drawing these blocks as marked (bed blue, chest green, task red). */
public record TribeMarkersPayload(boolean add, List<BlockPos> blocks) implements CustomPacketPayload {
    public static final Type<TribeMarkersPayload> TYPE = new Type<>(
            new ResourceLocation(FapCraft.MOD_ID, "tribe_markers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TribeMarkersPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TribeMarkersPayload::add,
            ByteBufCodecs.BLOCK_POS.apply(ByteBufCodecs.list()), TribeMarkersPayload::blocks,
            TribeMarkersPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, TribeMarkersPayload::handle);
    }

    private static void handle(TribeMarkersPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.fartypoopy.sexmod.client.TribeClient.markers(payload.add(), payload.blocks()));
    }
}
