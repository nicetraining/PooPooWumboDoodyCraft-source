package com.fartypoopy.sexmod.mixin;

import software.bernie.geckolib.cache.animation.Keyframe;
import software.bernie.geckolib.animation.state.AnimationPoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * GeckoLib 5: when an animation's time steps back a little between two frames (the render tick is not always monotonic),
 * AnimationPoint looks for the keyframe backwards and returns the one before the right one. The blend between keyframes
 * is not clamped, so it then runs far past the end: Jenny's eye and mouth pieces, which move one pixel in 0.04 s, were
 * thrown tens of pixels away (a blank face in scenes, goblin eyes flying off). This is the search done right: the last
 * keyframe that starts at or before the time.
 */
@Mixin(value = AnimationPoint.class, remap = false)
public abstract class AnimationPointMixin {
    @Inject(method = "findKeyframePointReverse", at = @At("HEAD"), cancellable = true)
    private static void sexmod$findKeyframePointReverse(Keyframe[] keyframes, double animTime, int startingIndex,
                                                        CallbackInfoReturnable<Integer> result) {
        if (keyframes.length == 0) {
            result.setReturnValue(-2);
            return;
        }
        for (int i = Math.min(Math.max(startingIndex, 0), keyframes.length - 1); i >= 0; i--) {
            if (keyframes[i].startTime() <= animTime) {
                result.setReturnValue(i);
                return;
            }
        }
        result.setReturnValue(-1);
    }
}
