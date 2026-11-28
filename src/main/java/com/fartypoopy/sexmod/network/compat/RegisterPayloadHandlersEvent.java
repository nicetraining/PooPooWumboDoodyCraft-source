package com.fartypoopy.sexmod.network.compat;

import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.registration.IPayloadRegistrar;

/** 1.20.5's registrar calls (playToServer / playToClient with a type and codec) on 1.20.4's payload registrar. */
public final class RegisterPayloadHandlersEvent {
    private final RegisterPayloadHandlerEvent event;

    public RegisterPayloadHandlersEvent(RegisterPayloadHandlerEvent event) {
        this.event = event;
    }

    public Registrar registrar(String version) {
        return new Registrar(this.event.registrar(com.fartypoopy.sexmod.FapCraft.MOD_ID).versioned(version));
    }

    public static final class Registrar {
        private final IPayloadRegistrar registrar;

        private Registrar(IPayloadRegistrar registrar) {
            this.registrar = registrar;
        }

        public <T extends CustomPacketPayload> Registrar playToServer(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            CustomPacketPayload.CODECS.put(type.id(), codec);
            this.registrar.play(type.id(), reader(codec),
                    handlers -> handlers.server((payload, context) -> handler.accept(payload, new IPayloadContext(context))));
            return this;
        }

        public <T extends CustomPacketPayload> Registrar playToClient(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            CustomPacketPayload.CODECS.put(type.id(), codec);
            this.registrar.play(type.id(), reader(codec),
                    handlers -> handlers.client((payload, context) -> handler.accept(payload, new IPayloadContext(context))));
            return this;
        }

        public <T extends CustomPacketPayload> Registrar playBidirectional(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
            CustomPacketPayload.CODECS.put(type.id(), codec);
            this.registrar.play(type.id(), reader(codec), handlers -> handlers
                    .client((payload, context) -> handler.accept(payload, new IPayloadContext(context)))
                    .server((payload, context) -> handler.accept(payload, new IPayloadContext(context))));
            return this;
        }

        private static <T> FriendlyByteBuf.Reader<T> reader(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
            return buf -> codec.decode(buf instanceof RegistryFriendlyByteBuf registry ? registry : new RegistryFriendlyByteBuf(buf));
        }
    }
}
