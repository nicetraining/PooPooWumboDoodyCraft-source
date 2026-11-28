package com.fartypoopy.sexmod.client;

import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.item.KoboldEggItem;
import com.fartypoopy.sexmod.tribe.KoboldColor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.CustomData;
import com.fartypoopy.sexmod.client.geo.Bone;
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
            public Identifier getModelResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return Identifier.fromNamespaceAndPath("sexmod", "kobold/koboldegg");
            }

            @Override
            public Identifier getTextureResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return Identifier.fromNamespaceAndPath("sexmod", "textures/entity/kobold/koboldegg.png");
            }

            @Override
            public Identifier getAnimationResource(KoboldEggItem animatable) {
                return Identifier.fromNamespaceAndPath("sexmod", "kobold/egg");
            }
        });
    }

    @Override
    public void addRenderData(KoboldEggItem animatable, software.bernie.geckolib.renderer.GeoItemRenderer.RenderData data, software.bernie.geckolib.renderer.base.GeoRenderState renderState, float partialTick) {
        renderState.addGeckolibData(ItemStackTicket.STACK, data.itemStack());
    }

    @Override
    public void submitRenderTasks(software.bernie.geckolib.renderer.base.RenderPassInfo<software.bernie.geckolib.renderer.base.GeoRenderState> info,
                                  net.minecraft.client.renderer.OrderedSubmitNodeCollector collector, RenderType baseType) {
        ItemStack currentItemStack = info.renderState().getGeckolibData(ItemStackTicket.STACK);
        com.fartypoopy.sexmod.client.geo.StyledWalk.submit(info, collector, baseType, (bone, style, poseStack) -> {
            int colour = style.colour();
            int alpha = colour & 0xFF000000;
            if (bone.name().equals("shell")) {
                colour = alpha | 0xDFCE9B;
            } else if (bone.name().equals("colorSpots")) {
                CustomData data = currentItemStack == null ? null : currentItemStack.get(DataComponents.CUSTOM_DATA);
                colour = alpha | KoboldColor.byName(data == null ? "" : data.copyTag().getStringOr("tribeColor", "")).mainRgb();
            }
            return style.colour(colour);
        });
    }
}
