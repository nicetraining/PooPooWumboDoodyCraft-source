package com.fartypoopy.sexmod.compat;

import java.util.Collection;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationProcessor;

/** GeckoLib 4.4 hands bones out as {@code CoreGeoBone}; every bone of a baked model is a {@link GeoBone}. */
public final class GeoCompat {
    private GeoCompat() {
    }

    @SuppressWarnings("unchecked")
    public static Collection<GeoBone> bones(AnimationProcessor<?> processor) {
        return (Collection<GeoBone>) (Collection<?>) processor.getRegisteredBones();
    }
}
