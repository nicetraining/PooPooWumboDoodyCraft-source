package com.fartypoopy.sexmod.network;

import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.entity.CompanionEntity;
import com.fartypoopy.sexmod.network.compat.RegistryFriendlyByteBuf;
import com.fartypoopy.sexmod.network.compat.ByteBufCodecs;
import com.fartypoopy.sexmod.network.compat.StreamCodec;
import com.fartypoopy.sexmod.network.compat.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import com.fartypoopy.sexmod.network.compat.RegisterPayloadHandlersEvent;
import com.fartypoopy.sexmod.network.compat.IPayloadContext;

/** Client to server: the choice made on the shoulder goblin's wheel (0 take back, 1 paizuri, 2 nelson). */
public record GoblinWheelPayload(int entityId, int op) implements CustomPacketPayload {
    public static final Type<GoblinWheelPayload> TYPE = new Type<>(
            new ResourceLocation(FapCraft.MOD_ID, "goblin_wheel"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GoblinWheelPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GoblinWheelPayload::entityId,
            ByteBufCodecs.VAR_INT, GoblinWheelPayload::op,
            GoblinWheelPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, GoblinWheelPayload::handle);
    }

    private static void handle(GoblinWheelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.level().getEntity(payload.entityId()) instanceof CompanionEntity goblin
                    && goblin.goblin() != null
                    && goblin.goblinCarrier().filter(player.getUUID()::equals).isPresent()) {
                if (goblin.isPlayerForm()) {
                    com.fartypoopy.sexmod.entity.PlayerForms.goblinWheel(goblin, player, payload.op());
                } else {
                    goblin.goblin().choose(player, payload.op());
                }
            }
        });
    }
}
