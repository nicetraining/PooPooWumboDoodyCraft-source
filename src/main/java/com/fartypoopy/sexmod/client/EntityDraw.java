package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;

/** Helpers for drawing an entity through its renderer: since 1.21.9 that means extracting a state and submitting it. */
public final class EntityDraw {
    private EntityDraw() {
    }

    public static <E extends Entity, S extends EntityRenderState> void draw(EntityRenderer<? super E, S> renderer, E entity,
            float partialTick, PoseStack poseStack, SubmitNodeCollector collector, int light) {
        S state = renderer.createRenderState(entity, partialTick);
        state.lightCoords = light;
        renderer.submit(state, poseStack, collector, camera());
    }

    /** The camera of the frame being drawn. */
    public static CameraRenderState camera() {
        return Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
    }

    /** The camera's orientation (EntityRenderDispatcher.cameraOrientation() before 1.21.9). */
    public static Quaternionf cameraOrientation() {
        return camera().orientation;
    }

    /** The player a player render state was made from (the state keeps only its id). */
    public static Player player(net.minecraft.client.renderer.entity.state.EntityRenderState renderState) {
        if (!(renderState instanceof AvatarRenderState state)) {
            return null;
        }
        var level = Minecraft.getInstance().level;
        return level != null && level.getEntity(state.id) instanceof Player player ? player : null;
    }
}
