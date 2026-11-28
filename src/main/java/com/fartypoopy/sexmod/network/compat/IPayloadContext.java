package com.fartypoopy.sexmod.network.compat;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;

/** 1.20.5's payload context on top of 1.20.4's. */
public final class IPayloadContext {
    private final PlayPayloadContext context;

    IPayloadContext(PlayPayloadContext context) {
        this.context = context;
    }

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable task) {
        return this.context.workHandler().submitAsync(task);
    }

    /** The sender on the server; the local player on the client. */
    public Player player() {
        return this.context.player().orElse(null);
    }
}
