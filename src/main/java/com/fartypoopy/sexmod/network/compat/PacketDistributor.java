package com.fartypoopy.sexmod.network.compat;

import net.minecraft.server.level.ServerPlayer;

/** 1.20.5's static send calls on the mod's Forge channel. */
public final class PacketDistributor {
    private PacketDistributor() {
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... more) {
        Net.CHANNEL.sendToServer(new Net.Envelope(payload));
        for (CustomPacketPayload next : more) {
            Net.CHANNEL.sendToServer(new Net.Envelope(next));
        }
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... more) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer || player.connection == null
                || player.connection.connection.channel() == null) {
            return; // a fake or mock player has no client (Forge's channel fails on the missing network channel)
        }
        var target = net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player);
        Net.CHANNEL.send(target, new Net.Envelope(payload));
        for (CustomPacketPayload next : more) {
            Net.CHANNEL.send(target, new Net.Envelope(next));
        }
    }
}
