package com.fartypoopy.sexmod.client;

import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.item.KoboldEggItem;
import com.fartypoopy.sexmod.tribe.KoboldColor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * Original hn + f6: the item is the egg's geo model; the shell is tinted (223,206,155) and the spots take the tribe
 * colour stored on the stack (the original read it from the item damage).
 */
public class KoboldEggItemRenderer extends GeoItemRenderer<KoboldEggItem> {
    public KoboldEggItemRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return ResourceLocation.fromNamespaceAndPath("sexmod", "kobold/koboldegg");
            }

            @Override
            public ResourceLocation getTextureResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return ResourceLocation.fromNamespaceAndPath("sexmod", "textures/entity/kobold/koboldegg.png");
            }

            @Override
            public ResourceLocation getAnimationResource(KoboldEggItem animatable) {
                return ResourceLocation.fromNamespaceAndPath("sexmod", "kobold/egg");
            }
        });
    }

    @Override
    public void addRenderData(KoboldEggItem animatable, software.bernie.geckolib.renderer.GeoItemRenderer.RenderData data, software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
        renderState.addGeckolibData(ItemStackTicket.STACK, data.itemStack());
    }

    @Override
    public void renderRecursively(software.bernie.geckolib.renderer.base.GeoRenderState renderState, PoseStack poseStack, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                  int packedLight, int packedOverlay, int colour) {
        KoboldEggItem animatable = (KoboldEggItem) renderState.getGeckolibData(software.bernie.geckolib.constant.DataTickets.ITEM);
        float partialTick = renderState.getGeckolibData(software.bernie.geckolib.constant.DataTickets.PARTIAL_TICK);
        ItemStack currentItemStack = renderState.getGeckolibData(ItemStackTicket.STACK);
        int alpha = colour & 0xFF000000;
        if (bone.getName().equals("shell")) {
            colour = alpha | 0xDFCE9B;
        } else if (bone.getName().equals("colorSpots")) {
            CustomData data = currentItemStack == null ? null : currentItemStack.get(DataComponents.CUSTOM_DATA);
            colour = alpha | KoboldColor.byName(data == null ? "" : data.copyTag().getStringOr("tribeColor", "")).mainRgb();
        }
        super.renderRecursively(renderState, poseStack, bone, renderType, bufferSource, buffer, isReRender,
                packedLight, packedOverlay, colour);
    }
}
