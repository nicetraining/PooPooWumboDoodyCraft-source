package com.fartypoopy.sexmod.network.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.5's payload shape (a {@link Type} with a stream codec) on 1.20.4's payloads, which write themselves and name
 * their channel by id.
 */
public interface CustomPacketPayload extends net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    Map<ResourceLocation, StreamCodec<? super RegistryFriendlyByteBuf, ?>> CODECS = new ConcurrentHashMap<>();

    Type<? extends CustomPacketPayload> type();

    @Override
    default ResourceLocation id() {
        return this.type().id();
    }

    @Override
    @SuppressWarnings("unchecked")
    default void write(FriendlyByteBuf buf) {
        StreamCodec<? super RegistryFriendlyByteBuf, CustomPacketPayload> codec =
                (StreamCodec<? super RegistryFriendlyByteBuf, CustomPacketPayload>) CODECS.get(this.id());
        if (codec == null) {
            throw new IllegalStateException("Payload " + this.id() + " is not registered");
        }
        codec.encode(buf instanceof RegistryFriendlyByteBuf registry ? registry : new RegistryFriendlyByteBuf(buf), this);
    }

    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
