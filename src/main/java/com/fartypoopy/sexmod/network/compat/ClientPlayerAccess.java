package com.fartypoopy.sexmod.network.compat;

import net.minecraft.world.entity.player.Player;

/** Kept apart so the server never loads the client classes. */
final class ClientPlayerAccess {
    private ClientPlayerAccess() {
    }

    static Player player() {
        return net.minecraft.client.Minecraft.getInstance().player;
    }
}
