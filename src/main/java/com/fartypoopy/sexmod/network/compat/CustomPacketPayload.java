package com.fartypoopy.sexmod.network.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.5's payload shape (a {@link Type} with a stream codec). Minecraft 1.20.1 has no custom payloads of its own: the
 * payloads travel on one Forge channel ({@link Net}), named by their type id.
 */
public interface CustomPacketPayload {
    Map<ResourceLocation, StreamCodec<? super RegistryFriendlyByteBuf, ?>> CODECS = new ConcurrentHashMap<>();

    Type<? extends CustomPacketPayload> type();

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
