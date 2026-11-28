package com.fartypoopy.sexmod.client.geo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Small helpers for what used to be drawn straight into a buffer and is submitted since 1.21.9. */
public final class Draw {
    private Draw() {
    }

    /** ItemRenderer.renderStatic(entity, stack, context, poseStack, buffers, level, light, overlay, seed) before 1.21.9. */
    public static void item(Entity holder, ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                            SubmitNodeCollector collector, int light) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStackRenderState state = new ItemStackRenderState();
        if (holder instanceof LivingEntity living) {
            Minecraft.getInstance().getItemModelResolver().updateForLiving(state, stack, context, living);
        } else {
            Minecraft.getInstance().getItemModelResolver().updateForNonLiving(state, stack, context, holder);
        }
        state.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    /** RenderUtil.translateToPivotPoint(poseStack, bone) of GeckoLib 5.1. */
    public static void toPivot(PoseStack poseStack, Bone bone) {
        poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
    }

    public static void awayFromPivot(PoseStack poseStack, Bone bone) {
        poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
    }
}
