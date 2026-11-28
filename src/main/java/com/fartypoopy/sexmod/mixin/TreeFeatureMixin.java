package com.fartypoopy.sexmod.mixin;

import com.fartypoopy.sexmod.worldgen.HouseClearance;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** World-generation trees are not placed on or right beside a girl's house (see {@link HouseClearance}). */
@Mixin(TreeFeature.class)
public abstract class TreeFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void sexmod$keepOffHouses(net.minecraft.world.level.WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator,
                                      net.minecraft.util.RandomSource random, net.minecraft.core.BlockPos origin,
                                      CallbackInfoReturnable<Boolean> result) {
        if (HouseClearance.blocksTree(level, origin)) {
            result.setReturnValue(false);
        }
    }
}
