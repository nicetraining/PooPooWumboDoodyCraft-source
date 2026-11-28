package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** 1.21.4 helpers: drawing an entity through its renderer means extracting a render state first. */
public final class EntityDraw {
    private EntityDraw() {
    }

    public static <E extends Entity, S extends EntityRenderState> void draw(EntityRenderer<? super E, S> renderer, E entity,
            float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        S state = renderer.createRenderState(entity, partialTick);
        renderer.render(state, poseStack, buffers, light);
    }

    /** The player a player render state was made from (the state keeps only its id). */
    public static Player player(PlayerRenderState state) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getEntity(state.id) instanceof Player player ? player : null;
    }
}
