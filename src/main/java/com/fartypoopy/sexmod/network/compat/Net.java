package com.fartypoopy.sexmod.network.compat;

import com.fartypoopy.sexmod.FapCraft;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The mod's one Forge channel: every payload goes as its type id followed by its codec's bytes. */
public final class Net {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FapCraft.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    static final Map<ResourceLocation, BiConsumer<CustomPacketPayload, IPayloadContext>> TO_SERVER = new ConcurrentHashMap<>();
    static final Map<ResourceLocation, BiConsumer<CustomPacketPayload, IPayloadContext>> TO_CLIENT = new ConcurrentHashMap<>();

    private Net() {
    }

    /** One message type carries every payload; registered once, after the payload classes registered their codecs. */
    public static void init() {
        CHANNEL.messageBuilder(Envelope.class, 0)
                .encoder(Net::encode)
                .decoder(Net::decode)
                .consumerMainThread((envelope, supplier) -> {
                    var context = supplier.get();
                    var handlers = context.getDirection().getReceptionSide().isClient() ? TO_CLIENT : TO_SERVER;
                    var handler = handlers.get(envelope.payload().type().id());
                    if (handler != null) {
                        handler.accept(envelope.payload(), new IPayloadContext(context));
                    }
                    context.setPacketHandled(true);
                })
                .add();
    }

    record Envelope(CustomPacketPayload payload) {
    }

    @SuppressWarnings("unchecked")
    private static void encode(Envelope envelope, FriendlyByteBuf buf) {
        ResourceLocation id = envelope.payload().type().id();
        var codec = (StreamCodec<? super RegistryFriendlyByteBuf, CustomPacketPayload>) CustomPacketPayload.CODECS.get(id);
        if (codec == null) {
            throw new IllegalStateException("Payload " + id + " is not registered");
        }
        buf.writeResourceLocation(id);
        codec.encode(new RegistryFriendlyByteBuf(buf), envelope.payload());
    }

    private static Envelope decode(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        var codec = CustomPacketPayload.CODECS.get(id);
        if (codec == null) {
            throw new IllegalStateException("Unknown payload " + id);
        }
        return new Envelope((CustomPacketPayload) codec.decode(new RegistryFriendlyByteBuf(buf)));
    }
}
