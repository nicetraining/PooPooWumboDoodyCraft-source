package com.fartypoopy.sexmod.network.compat;

import java.util.function.BiConsumer;

/** 1.20.5's registrar calls (playToServer / playToClient with a type and codec), collected for the mod's Forge channel. */
public final class RegisterPayloadHandlersEvent {
    public Registrar registrar(String version) {
        return new Registrar();
    }

    public static final class Registrar {
        private Registrar() {
        }

        public <T extends CustomPacketPayload> Registrar playToServer(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            CustomPacketPayload.CODECS.put(type.id(), codec);
            Net.TO_SERVER.put(type.id(), cast(handler));
            return this;
        }

        public <T extends CustomPacketPayload> Registrar playToClient(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            CustomPacketPayload.CODECS.put(type.id(), codec);
            Net.TO_CLIENT.put(type.id(), cast(handler));
            return this;
        }

        public <T extends CustomPacketPayload> Registrar playBidirectional(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            this.playToServer(type, codec, handler);
            Net.TO_CLIENT.put(type.id(), cast(handler));
            return this;
        }

        @SuppressWarnings("unchecked")
        private static <T extends CustomPacketPayload> BiConsumer<CustomPacketPayload, IPayloadContext> cast(
                BiConsumer<T, IPayloadContext> handler) {
            return (payload, context) -> handler.accept((T) payload, context);
        }
    }
}
