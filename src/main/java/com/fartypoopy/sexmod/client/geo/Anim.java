package com.fartypoopy.sexmod.client.geo;

import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.cache.animation.Animation;
import software.bernie.geckolib.cache.animation.keyframeevent.KeyFrameData;

import javax.annotation.Nullable;

/** GeckoLib 5.1 controller queries the mod relies on, answered from GeckoLib 5.4 (which counts in seconds, not ticks). */
public final class Anim {
    private Anim() {
    }

    /** The baked animation the controller is playing now (5.1: getCurrentAnimation().animation()), or null. */
    @Nullable
    public static Animation current(@Nullable AnimationController<?> controller) {
        if (controller == null || controller.getCurrentAnimationPoint() == null) {
            return null;
        }
        return controller.getCurrentAnimationPoint().animation();
    }

    /** Its name, or "" when nothing plays. */
    public static String currentName(@Nullable AnimationController<?> controller) {
        Animation animation = current(controller);
        return animation == null ? "" : animation.name();
    }

    /** Whether it loops (5.1: getCurrentAnimation().loopType() == LOOP). */
    public static boolean currentLoops(@Nullable AnimationController<?> controller) {
        if (controller == null || controller.getCurrentAnimationPoint() == null) {
            return false;
        }
        return controller.getCurrentAnimationPoint().loopType() == software.bernie.geckolib.animation.object.LoopType.LOOP;
    }

    /** Length in ticks (5.1's unit). */
    public static double lengthTicks(Animation animation) {
        return animation.length() * 20.0D;
    }

    /** A keyframe's start in ticks (5.1: getStartTick()). */
    public static double startTick(KeyFrameData keyframe) {
        return keyframe.getTime() * 20.0D;
    }

    /** How far into its current animation the controller is, in ticks (5.1: the animation tick). */
    public static double animationTick(@Nullable AnimationController<?> controller) {
        return controller == null ? 0.0D : Math.max(0.0D, controller.getCurrentAnimationTime()) * 20.0D;
    }
}
