package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.entity.KoboldEggEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.fartypoopy.sexmod.client.geo.Bone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

public final class KoboldEggRenderer<R extends net.minecraft.client.renderer.entity.state.EntityRenderState & software.bernie.geckolib.renderer.base.GeoRenderState> extends GeoEntityRenderer<KoboldEggEntity, R> {
    private static final software.bernie.geckolib.constant.dataticket.DataTicket<String> EGG_COLOR =
            software.bernie.geckolib.constant.dataticket.DataTicket.create("sexmod_egg_color", String.class);

    @Override
    public void addRenderData(KoboldEggEntity egg, Void relatedObject, R renderState, float partialTick) {
        renderState.addGeckolibData(EGG_COLOR, egg.eggColor());
    }

    public KoboldEggRenderer(EntityRendererProvider.Context context) {
        super(context, new KoboldEggModel());
        this.shadowRadius = 0.2F;
    }

    /** Original cp.renderRecursively: the shell is tinted (223,206,155), the spots take the tribe colour. */
    @Override
    public void submitRenderTasks(software.bernie.geckolib.renderer.base.RenderPassInfo<R> info,
                                  net.minecraft.client.renderer.OrderedSubmitNodeCollector collector, RenderType baseType) {
        String eggColour = info.renderState().getGeckolibData(EGG_COLOR);
        com.fartypoopy.sexmod.client.geo.StyledWalk.submit(info, collector, baseType, (bone, style, poseStack) -> {
            int alpha = style.colour() & 0xFF000000;
            if (bone.name().equals("shell")) {
                return style.colour(alpha | 0xDFCE9B);
            } else if (bone.name().equals("colorSpots")) {
                return style.colour(alpha | com.fartypoopy.sexmod.tribe.KoboldColor.byName(eggColour).mainRgb());
            }
            return style;
        });
    }
}
