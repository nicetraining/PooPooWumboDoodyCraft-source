package com.fartypoopy.sexmod.network;

import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.network.compat.RegistryFriendlyByteBuf;
import com.fartypoopy.sexmod.network.compat.ByteBufCodecs;
import com.fartypoopy.sexmod.network.compat.StreamCodec;
import com.fartypoopy.sexmod.network.compat.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import com.fartypoopy.sexmod.network.compat.RegisterPayloadHandlersEvent;
import com.fartypoopy.sexmod.network.compat.IPayloadContext;

import java.util.List;

/** Server to client: open the action panel with an explicit list of scenes (Bia's second menu after "Talk"). */
public record OpenSceneMenuPayload(int entityId, List<String> scenes) implements CustomPacketPayload {
    public static final Type<OpenSceneMenuPayload> TYPE = new Type<>(
            new ResourceLocation(FapCraft.MOD_ID, "open_scene_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSceneMenuPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenSceneMenuPayload::entityId,
            ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(8)), OpenSceneMenuPayload::scenes,
            OpenSceneMenuPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, OpenSceneMenuPayload::handle);
    }

    private static void handle(OpenSceneMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.fartypoopy.sexmod.client.ClientHooks.openSceneMenu(
                payload.entityId(), payload.scenes()));
    }
}
