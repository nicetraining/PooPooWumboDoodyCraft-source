package com.fartypoopy.sexmod.network.compat;

import net.minecraft.server.level.ServerPlayer;

/** 1.20.5's static send calls on 1.20.4's distributor targets. */
public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... more) {
        net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(join(payload, more));
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... more) {
        net.neoforged.neoforge.network.PacketDistributor.PLAYER.with(player).send(join(payload, more));
    }

    private static CustomPacketPayload[] join(CustomPacketPayload payload, CustomPacketPayload[] more) {
        CustomPacketPayload[] all = new CustomPacketPayload[more.length + 1];
        all[0] = payload;
        System.arraycopy(more, 0, all, 1, more.length);
        return all;
    }
}
