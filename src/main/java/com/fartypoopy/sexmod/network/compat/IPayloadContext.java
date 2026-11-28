package com.fartypoopy.sexmod.network.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

/** 1.20.5's payload context on top of Forge's network context. */
public final class IPayloadContext {
    private final NetworkEvent.Context context;

    IPayloadContext(NetworkEvent.Context context) {
        this.context = context;
    }

    public void enqueueWork(Runnable task) {
        this.context.enqueueWork(task);
    }

    /** The sender on the server; the local player on the client. */
    public Player player() {
        if (this.context.getDirection().getReceptionSide().isClient()) {
            return ClientPlayerAccess.player();
        }
        return this.context.getSender();
    }
}
