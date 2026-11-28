package com.fartypoopy.sexmod.client.geo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.util.RenderUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GeckoLib's own model drawing, with a hook per bone (GeckoLib 5.1's renderRecursively override): a bone can change the
 * render type, colour and light it and its children are drawn with, or be skipped with its children.
 */
public final class StyledWalk {
    private StyledWalk() {
    }

    public record Style(RenderType type, int colour, int light) {
        public Style with(RenderType type) {
            return new Style(type, this.colour, this.light);
        }

        public Style colour(int colour) {
            return new Style(this.type, colour, this.light);
        }

        public Style light(int light) {
            return new Style(this.type, this.colour, light);
        }
    }

    @FunctionalInterface
    public interface Styler {
        /** The style for this bone and its children, or null to skip both. */
        @Nullable
        Style style(GeoBone bone, Style inherited, PoseStack poseStack);
    }

    private record Quads(CuboidGeoBone bone, Matrix4f pose, Matrix3f normal, int colour, int light) {
    }

    public static <R extends GeoRenderState> void submit(RenderPassInfo<R> info, OrderedSubmitNodeCollector collector,
                                                         @Nullable RenderType renderType, Styler styler) {
        if (renderType == null) {
            return;
        }
        PoseStack poseStack = info.poseStack();
        Matrix4f toSubmitted = new Matrix4f(poseStack.last().pose()).invert();
        Matrix3f toSubmittedNormal = new Matrix3f(poseStack.last().normal()).invert();
        Map<RenderType, List<Quads>> draws = new LinkedHashMap<>();
        Style root = new Style(renderType, info.renderColor(), info.packedLight());
        info.renderPosed(() -> {
            for (GeoBone bone : info.model().topLevelBones()) {
                walk(bone, poseStack, root, styler, toSubmitted, toSubmittedNormal, draws);
            }
        });
        int overlay = info.packedOverlay();
        for (Map.Entry<RenderType, List<Quads>> group : draws.entrySet()) {
            List<Quads> list = group.getValue();
            collector.submitCustomGeometry(poseStack, group.getKey(), (pose, consumer) -> draw(list, pose, consumer, overlay));
        }
    }

    private static void walk(GeoBone bone, PoseStack poseStack, Style inherited, Styler styler, Matrix4f toSubmitted,
                             Matrix3f toSubmittedNormal, Map<RenderType, List<Quads>> draws) {
        Style style = styler.style(bone, inherited, poseStack);
        if (style == null) {
            return;
        }
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        boolean hidden = bone.frameSnapshot != null && bone.frameSnapshot.isHidden();
        if (!hidden && bone instanceof CuboidGeoBone cuboid && cuboid.cubes.length > 0) {
            draws.computeIfAbsent(style.type(), t -> new ArrayList<>()).add(new Quads(cuboid,
                    new Matrix4f(toSubmitted).mul(poseStack.last().pose()), new Matrix3f(toSubmittedNormal).mul(poseStack.last().normal()),
                    style.colour(), style.light()));
        }
        if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
            for (GeoBone child : bone.children()) {
                walk(child, poseStack, style, styler, toSubmitted, toSubmittedNormal, draws);
            }
        }
        poseStack.popPose();
    }

    private static void draw(List<Quads> list, PoseStack.Pose submitted, VertexConsumer consumer, int overlay) {
        PoseStack poseStack = new PoseStack();
        Vector4f at = new Vector4f();
        for (Quads quads : list) {
            for (GeoCube cube : quads.bone().cubes) {
                poseStack.pushPose();
                poseStack.last().pose().set(new Matrix4f(submitted.pose()).mul(quads.pose()));
                poseStack.last().normal().set(new Matrix3f(submitted.normal()).mul(quads.normal()));
                cube.translateToPivotPoint(poseStack);
                cube.rotate(poseStack);
                cube.translateAwayFromPivotPoint(poseStack);
                Matrix4f pose = poseStack.last().pose();
                Matrix3f normalMatrix = poseStack.last().normal();
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) {
                        continue;
                    }
                    Vector3f normal = normalMatrix.transform(quad.normalVec());
                    RenderUtil.fixInvertedFlatCube(cube, normal);
                    for (GeoVertex vertex : quad.vertices()) {
                        pose.transform(at.set(vertex.posX(), vertex.posY(), vertex.posZ(), 1.0F));
                        consumer.addVertex(at.x(), at.y(), at.z(), quads.colour(), vertex.texU(), vertex.texV(), overlay,
                                quads.light(), normal.x(), normal.y(), normal.z());
                    }
                }
                poseStack.popPose();
            }
        }
    }
}
