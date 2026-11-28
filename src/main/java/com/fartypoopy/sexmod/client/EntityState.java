package com.fartypoopy.sexmod.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/**
 * 1.21.4 renders entities from a render state; the mod's small renderers draw straight from the entity (the original's
 * approach), so their state carries the entity and the frame's partial tick.
 */
public class EntityState<E extends Entity> extends EntityRenderState {
    public E entity;
    public float partialTick;
}
