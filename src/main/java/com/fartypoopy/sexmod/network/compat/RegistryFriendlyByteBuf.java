package com.fartypoopy.sexmod.network.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** 1.20.5's payload buffer type; on 1.20.4 a plain {@link FriendlyByteBuf}. */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    public RegistryFriendlyByteBuf(ByteBuf source) {
        super(source);
    }
}
