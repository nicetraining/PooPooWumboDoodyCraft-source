package com.fartypoopy.sexmod.network.compat;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/** The codecs of 1.20.5's {@code ByteBufCodecs} the payloads use, written on 1.20.4's {@link FriendlyByteBuf}. */
public final class ByteBufCodecs {
    private ByteBufCodecs() {
    }

    private static FriendlyByteBuf wrap(ByteBuf buf) {
        return buf instanceof FriendlyByteBuf friendly ? friendly : new FriendlyByteBuf(buf);
    }

    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(
            (buf, value) -> wrap(buf).writeVarInt(value), buf -> wrap(buf).readVarInt());
    public static final StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    public static final StreamCodec<ByteBuf, String> STRING_UTF8 = stringUtf8(32767);
    public static final StreamCodec<ByteBuf, UUID> UUID_CODEC = StreamCodec.of(
            (buf, value) -> wrap(buf).writeUUID(value), buf -> wrap(buf).readUUID());
    public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(
            (buf, value) -> wrap(buf).writeBlockPos(value), buf -> wrap(buf).readBlockPos());

    public static StreamCodec<ByteBuf, String> stringUtf8(int maxLength) {
        return StreamCodec.of((buf, value) -> wrap(buf).writeUtf(value, maxLength), buf -> wrap(buf).readUtf(maxLength));
    }

    public static StreamCodec<ByteBuf, byte[]> byteArray(int maxLength) {
        return StreamCodec.of((buf, value) -> wrap(buf).writeByteArray(value), buf -> wrap(buf).readByteArray(maxLength));
    }

    public static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return list(Integer.MAX_VALUE);
    }

    public static <B extends ByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list(int maxSize) {
        return element -> StreamCodec.of(
                (buf, values) -> {
                    if (values.size() > maxSize) {
                        throw new IllegalArgumentException("List too long: " + values.size() + " > " + maxSize);
                    }
                    wrap(buf).writeVarInt(values.size());
                    for (V value : values) {
                        element.encode(buf, value);
                    }
                },
                buf -> {
                    int size = wrap(buf).readVarInt();
                    if (size < 0 || size > maxSize) {
                        throw new IllegalArgumentException("List too long: " + size + " > " + maxSize);
                    }
                    List<V> values = new ArrayList<>(Math.min(size, 65536));
                    for (int i = 0; i < size; i++) {
                        values.add(element.decode(buf));
                    }
                    return values;
                });
    }

    public static <B extends ByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(
            IntFunction<? extends M> factory, StreamCodec<? super B, K> keys, StreamCodec<? super B, V> values, int maxSize) {
        return StreamCodec.of(
                (buf, map) -> {
                    if (map.size() > maxSize) {
                        throw new IllegalArgumentException("Map too big: " + map.size() + " > " + maxSize);
                    }
                    wrap(buf).writeVarInt(map.size());
                    map.forEach((key, value) -> {
                        keys.encode(buf, key);
                        values.encode(buf, value);
                    });
                },
                buf -> {
                    int size = wrap(buf).readVarInt();
                    if (size < 0 || size > maxSize) {
                        throw new IllegalArgumentException("Map too big: " + size + " > " + maxSize);
                    }
                    M map = factory.apply(Math.min(size, 65536));
                    for (int i = 0; i < size; i++) {
                        map.put(keys.decode(buf), values.decode(buf));
                    }
                    return map;
                });
    }
}
