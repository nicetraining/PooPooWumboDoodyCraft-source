package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.entity.PyrocinicalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Original {@code e}: the Pyrocinical is a full-bright 2x2 sprite that always faces the player's view. */
public class PyrocinicalRenderer extends EntityRenderer<PyrocinicalEntity, EntityState<PyrocinicalEntity>> {
    @Override
    public EntityState<PyrocinicalEntity> createRenderState() {
        return new EntityState<>();
    }

    @Override
    public void extractRenderState(PyrocinicalEntity entity, EntityState<PyrocinicalEntity> state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
        state.partialTick = partialTick;
    }

    private static final Identifier STANDING = tex("standing");
    private static final Identifier PRAISING = tex("praising");
    private static final Identifier WALKING_1 = tex("walking1");
    private static final Identifier WALKING_2 = tex("walking2");
    private static final int FAT_FRAMES = 30;

    private Identifier lastTexture;
    private long lastPraise;

    public PyrocinicalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Identifier tex(String path) {
        return Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "textures/entity/pyrocinical/" + path + ".png");
    }

    public Identifier getTextureLocation(PyrocinicalEntity entity) {
        return STANDING;
    }

    @Override
    public void submit(EntityState<PyrocinicalEntity> state, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector buffers,
                       net.minecraft.client.renderer.state.CameraRenderState camera) {
        PyrocinicalEntity entity = state.entity;
        float partial = state.partialTick;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Vec3 here = new Vec3(Mth.lerp(partial, entity.xo, entity.getX()), Mth.lerp(partial, entity.yo, entity.getY()),
                Mth.lerp(partial, entity.zo, entity.getZ()));
        Vec3 you = new Vec3(Mth.lerp(partial, mc.player.xo, mc.player.getX()), Mth.lerp(partial, mc.player.yo, mc.player.getY()),
                Mth.lerp(partial, mc.player.zo, mc.player.getZ()));
        Vec3 offset = here.subtract(you);
        double near = Math.abs(offset.x) + Math.abs(offset.y) + Math.abs(offset.z);

        int hit = entity.localHitTick;
        int fatAge = hit == -1 ? 0 : (int) Mth.clamp((float) (mc.player.tickCount - hit), 1.0F, (float) FAT_FRAMES);
        Identifier texture;
        if (hit != -1) {
            texture = Identifier.fromNamespaceAndPath(FapCraft.MOD_ID, "textures/entity/pyrocinical/fat/" + fatAge + ".png");
        } else if (near < 3.0D) {
            texture = PRAISING;
        } else if (Math.abs(entity.xo - entity.getX()) + Math.abs(entity.yo - entity.getY())
                + Math.abs(entity.zo - entity.getZ()) == 0.0D) {
            texture = STANDING;
        } else {
            texture = Math.sin(mc.player.tickCount * 0.75F) > 0.0D ? WALKING_1 : WALKING_2;
        }
        double bob = (texture == WALKING_1 || texture == WALKING_2) ? Math.sin(mc.player.tickCount * 0.75F) * 0.1D : 0.0D;

        float alpha = 1.0F;
        if (hit != -1) {
            int age = mc.player.tickCount - hit;
            alpha = age > 120 ? 0.0F : 1.0F - (Mth.clamp((float) age, 90.0F, 120.0F) - 90.0F + partial) / 30.0F;
        }
        float grow = hit == -1 ? 0.0F : (fatAge == FAT_FRAMES ? 1.0F : (fatAge + partial) / 30.0F);
        float scale = 1.4F + grow;

        long now = System.currentTimeMillis();
        if (this.lastTexture != PRAISING && texture == PRAISING && now > this.lastPraise + 60000L) {
            com.fartypoopy.sexmod.registry.ModSounds.find("misc.pyro.pyro0").ifPresent(sound ->
                    mc.player.playSound(sound.get(), 1.0F, 1.0F));
            this.lastPraise = now;
        }
        this.lastTexture = texture;

        pose.pushPose();
        pose.translate(0.0D, bob, 0.0D);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - mc.gameRenderer.getMainCamera().yRot()));
        pose.scale(scale, scale, scale);
        int full = 15728880;
        float shown = alpha;
        buffers.submitCustomGeometry(pose, RenderTypes.entityTranslucent(texture), (last, consumer) -> {
            Matrix4f matrix = last.pose();
            vertex(consumer, last, matrix, -1.0F, 0.0F, 0.0F, 1.0F, shown, full);
            vertex(consumer, last, matrix, 1.0F, 0.0F, 1.0F, 1.0F, shown, full);
            vertex(consumer, last, matrix, 1.0F, 2.0F, 1.0F, 0.0F, shown, full);
            vertex(consumer, last, matrix, -1.0F, 2.0F, 0.0F, 0.0F, shown, full);
        });
        pose.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f matrix,
                               float x, float y, float u, float v, float alpha, int light) {
        consumer.addVertex(matrix, x, y, 0.0F)
                .setColor(1.0F, 1.0F, 1.0F, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
