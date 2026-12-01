package com.fartypoopy.sexmod.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The girls' render types without Minecraft's own face lighting. The original drew a girl with GL_LIGHTING off, so only
 * the light tint (LightTint) shades her, and the renderer sends one fixed upward normal that the entity shader lights fully.
 * Since 1.21.11 the entity pipelines light per face: a triangle seen from behind takes the flipped normal, so every
 * back-facing triangle (the inside-out detail cubes, mirrored faces, the inner faces of her legs) fell to the ambient light
 * alone, about 40 %. That drew a black disc on Jenny's trousers, dark seams between her legs and turned pink parts grey
 * and purple. These are vanilla's translucent and cutout entity pipelines with that lighting switched off.
 */
public final class UnlitTypes {
    private static final RenderPipeline TRANSLUCENT = unlit(RenderPipelines.ENTITY_TRANSLUCENT, "entity_translucent_unlit");
    private static final RenderPipeline CUTOUT = unlit(RenderPipelines.ENTITY_CUTOUT_NO_CULL, "entity_cutout_unlit");

    private static final Function<Identifier, RenderType> TRANSLUCENT_TYPES = Util.memoize(texture -> RenderType.create(
            "sexmod_entity_translucent_unlit", RenderSetup.builder(TRANSLUCENT)
                    .withTexture("Sampler0", texture)
                    .useLightmap()
                    .useOverlay()
                    .affectsCrumbling()
                    .sortOnUpload()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));
    private static final Function<Identifier, RenderType> CUTOUT_TYPES = Util.memoize(texture -> RenderType.create(
            "sexmod_entity_cutout_unlit", RenderSetup.builder(CUTOUT)
                    .withTexture("Sampler0", texture)
                    .useLightmap()
                    .useOverlay()
                    .affectsCrumbling()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                    .createRenderSetup()));

    private UnlitTypes() {
    }

    /** entityTranslucent without the face lighting. */
    public static RenderType translucent(Identifier texture) {
        return TRANSLUCENT_TYPES.apply(texture);
    }

    /** entityCutoutNoCull without the face lighting. */
    public static RenderType cutout(Identifier texture) {
        return CUTOUT_TYPES.apply(texture);
    }

    /** A copy of the pipeline with PER_FACE_LIGHTING swapped for NO_CARDINAL_LIGHTING (the shader then uses the vertex colour as is). */
    private static RenderPipeline unlit(RenderPipeline base, String path) {
        ShaderDefines.Builder defines = ShaderDefines.builder();
        for (Map.Entry<String, String> value : base.getShaderDefines().values().entrySet()) {
            defines.define(value.getKey(), value.getValue());
        }
        for (String flag : base.getShaderDefines().flags()) {
            if (!flag.equals("PER_FACE_LIGHTING")) {
                defines.define(flag);
            }
        }
        defines.define("NO_CARDINAL_LIGHTING");
        RenderPipeline.Builder builder = base.toBuilder().withLocation(Identifier.fromNamespaceAndPath("sexmod", "pipeline/" + path));
        builder.definesBuilder = Optional.of(defines); // made public by the access transformer
        return builder.build();
    }
}
