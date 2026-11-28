package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.custommodel.CustomModelConfig;
import com.fartypoopy.sexmod.custommodel.CustomModels;
import com.fartypoopy.sexmod.custommodel.Lighting;
import com.fartypoopy.sexmod.entity.CompanionEntity;
import com.fartypoopy.sexmod.network.CustomModelNetwork;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibResources;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.util.RenderUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Original b (custom model renderer) and d_.a(Boolean, boolean) (bones hidden by worn models): a worn custom model hangs
 * from its girl bone with that bone's pose (rotation point kept), shifted back by the custom model's own root pivot.
 */
public final class CustomModelRender {
    public static final Identifier CROSS_MODEL = Identifier.fromNamespaceAndPath("sexmod", "cross");
    public static final Identifier CROSS_TEXTURE = Identifier.fromNamespaceAndPath("sexmod", "textures/cross.png");
    /** Singleplayer clean-up already asked for, per entity, so the request is not repeated every frame. */
    private static final Map<Integer, String> STRIPPED = new HashMap<>();

    private CustomModelRender() {
    }

    /** One worn model captured during the girl's bone pass. */
    public record Attachment(Matrix4f pose, Matrix3f normal, String model) {
    }

    /** Original d_.a(Boolean, boolean) and b.render's early outs: which worn models draw, which girl bones hide. */
    public static void prepare(CompanionEntity girl, Set<String> hiddenBones, Map<String, List<String>> byBone) {
        hiddenBones.clear();
        byBone.clear();
        if (CustomModels.loadFailed) {
            return;
        }
        Set<String> worn = girl.wornModels();
        if (worn.isEmpty()) {
            return;
        }
        List<String> missing = new ArrayList<>();
        for (String name : worn) {
            CustomModelConfig config = CustomModels.get(name);
            if (config == null) {
                missing.add(name);
                continue;
            }
            if (!config.enableWhenNude && girl.isNude()) {
                continue;
            }
            hiddenBones.addAll(config.bonesToHide);
            if (CustomModelClient.model(name) != null && CustomModelClient.texture(name) != null) {
                byBone.computeIfAbsent(config.attachBone(), bone -> new ArrayList<>()).add(name);
            }
        }
        if (!missing.isEmpty() && CustomModelClient.serverHost() == null) {
            // original b.d(cy): in singleplayer a model that no longer exists is taken off the girl
            Set<String> kept = new java.util.LinkedHashSet<>(worn);
            missing.forEach(kept::remove);
            String code = CustomModels.toCode(kept);
            if (!code.equals(STRIPPED.get(girl.getId()))) {
                STRIPPED.put(girl.getId(), code);
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new CustomModelNetwork.SetModelCode(code, girl.getUUID(), List.of()));
            }
        }
    }

    /**
     * Capture the pose a model on this bone hangs from (original em.a(String, false): parents, then the bone without moving
     * back): the walk over the girl's bones calls this with the bone's pivot as the current pose.
     */
    public static void capture(PoseStack poseStack, List<String> models, List<Attachment> into) {
        for (String model : models) {
            into.add(new Attachment(new Matrix4f(poseStack.last().pose()), new Matrix3f(poseStack.last().normal()), model));
        }
    }

    /** Original b.doRender for a worn model. */
    public static void draw(Attachment attachment, net.minecraft.client.renderer.OrderedSubmitNodeCollector collector, int packedLight) {
        draw(attachment, collector, packedLight, null);
    }

    /** As above; with which_lighting=SEXMOD the quads get the girl's light tint (original b with gx.a and cj.a). */
    public static void draw(Attachment attachment, net.minecraft.client.renderer.OrderedSubmitNodeCollector collector, int packedLight,
                            org.joml.Vector3f girlLight) {
        CustomModelConfig config = CustomModels.get(attachment.model());
        BakedGeoModel model = CustomModelClient.model(attachment.model());
        Identifier texture = CustomModelClient.texture(attachment.model());
        if (config == null || model == null || texture == null) {
            return;
        }
        PoseStack poseStack = new PoseStack();
        poseStack.last().pose().set(attachment.pose());
        poseStack.last().normal().set(attachment.normal());
        boolean tinted = girlLight != null && config.lighting == Lighting.SEXMOD;
        int light = light(config, packedLight);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutNoCull(texture), (pose, buffer) -> {
            PoseStack at = new PoseStack();
            at.last().set(pose);
            Matrix3f toModel = tinted ? new Matrix3f(pose.normal()).invert() : null;
            drawModel(at, model, buffer, light, toModel, girlLight);
        });
    }

    /**
     * Original b.a(br.b, cy, float): DEFAULT keeps the normal lighting; SEXMOD and NONE switched GL lighting off and never
     * went darker than light level 10.
     */
    private static int light(CustomModelConfig config, int packedLight) {
        if (config.lighting == Lighting.DEFAULT) {
            return packedLight;
        }
        return LightTexture.pack(Math.max(10, LightTexture.block(packedLight)), Math.max(10, LightTexture.sky(packedLight)));
    }

    /** Every root bone is moved back by its own pivot, then drawn with its children. */
    public static void drawModel(PoseStack poseStack, BakedGeoModel model, VertexConsumer buffer, int packedLight) {
        drawModel(poseStack, model, buffer, packedLight, null, null);
    }

    private static void drawModel(PoseStack poseStack, BakedGeoModel model, VertexConsumer buffer, int packedLight,
                                  Matrix3f tintToModel, Vector3f tintLight) {
        for (GeoBone root : model.topLevelBones()) {
            poseStack.pushPose();
            poseStack.translate(-root.pivotX() / 16.0F, -root.pivotY() / 16.0F, -root.pivotZ() / 16.0F);
            drawBone(poseStack, root, buffer, packedLight, tintToModel, tintLight);
            poseStack.popPose();
        }
    }

    private static void drawBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight,
                                 Matrix3f tintToModel, Vector3f tintLight) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        if (bone instanceof software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                poseStack.pushPose();
                drawCube(poseStack, cube, buffer, packedLight, tintToModel, tintLight);
                poseStack.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            drawBone(poseStack, child, buffer, packedLight, tintToModel, tintLight);
        }
        poseStack.popPose();
    }

    private static void drawCube(PoseStack poseStack, GeoCube cube, VertexConsumer buffer, int packedLight,
                                 Matrix3f tintToModel, Vector3f tintLight) {
        cube.translateToPivotPoint(poseStack);
        cube.rotate(poseStack);
        cube.translateAwayFromPivotPoint(poseStack);
        Matrix3f normalMatrix = poseStack.last().normal();
        Matrix4f poseMatrix = new Matrix4f(poseStack.last().pose());
        for (GeoQuad quad : cube.quads()) {
            if (quad == null) {
                continue;
            }
            Vector3f normal = normalMatrix.transform(quad.normalVec());
            RenderUtil.fixInvertedFlatCube(cube, normal);
            int colour = tintToModel == null ? 0xFFFFFFFF : LightTint.tint(0xFFFFFFFF, normal, tintToModel, tintLight);
            for (GeoVertex vertex : quad.vertices()) {
                Vector4f at = poseMatrix.transform(new Vector4f(vertex.posX(), vertex.posY(), vertex.posZ(), 1.0F));
                buffer.addVertex(at.x(), at.y(), at.z(), colour, vertex.texU(), vertex.texV(),
                        OverlayTexture.NO_OVERLAY, packedLight, normal.x(), normal.y(), normal.z());
            }
        }
    }

    /** The cross shown for an empty wardrobe slot (original o with cy.f). */
    public static BakedGeoModel crossModel() {
        return GeckoLibResources.getBakedModels().cache().get(CROSS_MODEL);
    }
}
