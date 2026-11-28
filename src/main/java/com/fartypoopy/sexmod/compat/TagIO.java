package com.fartypoopy.sexmod.compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;

import java.util.Optional;

/** 1.21.6 saves through ValueInput/ValueOutput; the mod's entities still read and write their keys as one tag. */
public final class TagIO {
    private TagIO() {
    }

    /** Everything the entity was saved with (vanilla's keys included), as a tag. */
    @SuppressWarnings("deprecation")
    public static CompoundTag whole(ValueInput input) {
        return input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
    }

    /** What ItemStack.save(registries, tag) wrote: the stack's fields added to the given tag. */
    public static CompoundTag saveStack(ItemStack stack, HolderLookup.Provider registries, CompoundTag into) {
        ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack).result()
                .ifPresent(encoded -> into.merge((CompoundTag) encoded));
        return into;
    }

    /** ItemStack.parse(registries, tag): unknown keys such as Slot are ignored. */
    public static Optional<ItemStack> parseStack(HolderLookup.Provider registries, CompoundTag tag) {
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result();
    }

    /** What Entity.saveWithoutId(tag) returned before 1.21.6. */
    public static CompoundTag save(net.minecraft.world.entity.Entity entity) {
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(output);
        return output.buildResult();
    }

    /** Entity.load(tag) before 1.21.6. */
    public static void load(net.minecraft.world.entity.Entity entity, CompoundTag tag) {
        entity.load(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }

    /** Runs a ValueOutput writer (such as a public addAdditionalSaveData) and returns what it wrote as a tag. */
    public static CompoundTag write(net.minecraft.world.entity.Entity entity,
                                    java.util.function.Consumer<net.minecraft.world.level.storage.ValueOutput> writer) {
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess());
        writer.accept(output);
        return output.buildResult();
    }

    /** A tag as the ValueInput of a reader such as a public readAdditionalSaveData. */
    public static ValueInput input(net.minecraft.world.entity.Entity entity, CompoundTag tag) {
        return net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), tag);
    }
}
