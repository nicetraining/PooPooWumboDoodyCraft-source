package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.fartypoopy.sexmod.FapCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Original Jenny payment: the paying player's right arm is held up towards her while the item is shown
 * (keyframes drawItems .. removeItems). Vanilla resets the arm pose every frame, so the real arm is skipped in
 * the player model and a raised copy is drawn by a render layer.
 */
@EventBusSubscriber(modid = FapCraft.MOD_ID, value = Dist.CLIENT)
public final class PaymentArm {
    private static final float RAISE_TICKS = 8.0F;
    /** player -> {game time of the last raise, game time of the last lower} */
    private static final Map<UUID, long[]> STATE = new ConcurrentHashMap<>();

    private PaymentArm() {
    }

    public static void raise(UUID player) {
        STATE.put(player, new long[] {now(), -1L});
    }

    public static void lower(UUID player) {
        long[] state = STATE.get(player);
        if (state != null && state[1] < 0L) {
            state[1] = now();
        }
    }

    private static long now() {
        return Minecraft.getInstance().level == null ? 0L : Minecraft.getInstance().level.getGameTime();
    }

    /** 0 = arm down, 1 = fully raised. */
    static float amount(UUID player, float partial) {
        long[] state = STATE.get(player);
        if (state == null) {
            return 0.0F;
        }
        float time = now() + partial;
        if (state[1] < 0L && time - state[0] > 200.0F) {
            state[1] = state[0] + 200L; // the scene was cut short: let the arm down again
        }
        float up = Mth.clamp((time - state[0]) / RAISE_TICKS, 0.0F, 1.0F);
        if (state[1] < 0L) {
            return up;
        }
        float down = 1.0F - Mth.clamp((time - state[1]) / RAISE_TICKS, 0.0F, 1.0F);
        if (down <= 0.0F) {
            STATE.remove(player);
        }
        return Math.min(up, down);
    }

    /**
     * The raised arm. Since 1.21.9 the player model is drawn after the frame was submitted, so the arm can no longer be
     * swapped for a separately drawn copy around the draw; the player's own right arm takes the forward horn-blowing
     * pose instead (held out in front, following the head's pitch), which is close to the arm the original drew.
     */
    @SubscribeEvent
    public static void raiseArm(RenderPlayerEvent.Pre event) {
        var player = EntityDraw.player(event.getRenderState());
        if (player != null && amount(player.getUUID(), event.getPartialTick()) > 0.5F
                && event.getRenderState() instanceof net.minecraft.client.renderer.entity.state.ArmedEntityRenderState armed) {
            armed.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.TOOT_HORN;
        }
    }
}
