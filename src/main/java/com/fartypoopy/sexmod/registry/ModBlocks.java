package com.fartypoopy.sexmod.registry;

import com.fartypoopy.sexmod.FapCraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The old mod registered a non-ticking fire block used by scripted scenes.
 * Keeping the same ID prevents missing-registry errors in migrated worlds.
 */
public final class ModBlocks {
    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.BLOCKS, FapCraft.MOD_ID);

    public static final RegistryObject<Block> FIRE = BLOCKS.register(
            "fire",
            () -> new CampFireBlock(
            BlockBehaviour.Properties.of()
                    .noCollission()
                    .instabreak()
                    .lightLevel(state -> 15)
                    .sound(SoundType.WOOL)
                    .replaceable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY))
    );

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
