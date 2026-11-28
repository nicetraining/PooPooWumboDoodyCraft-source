package com.fartypoopy.sexmod.client;

import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.fartypoopy.sexmod.item.AlliesLampItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.fartypoopy.sexmod.client.geo.Bone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/**
 * Original f0 + a9: the lamp is the geo model; its two arm bones are drawn with the player's own skin and only while the
 * lamp is being rubbed in first person (the original pasted the skin over the lamp texture, this draws the arms with it).
 */
public class AlliesLampRenderer extends GeoItemRenderer<AlliesLampItem> {
    public AlliesLampRenderer() {
        super(new GeoModel<>() {
            @Override
            public Identifier getModelResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return Identifier.fromNamespaceAndPath("sexmod", "allie/lamp");
            }

            @Override
            public Identifier getTextureResource(software.bernie.geckolib.renderer.base.GeoRenderState renderState) {
                return Identifier.fromNamespaceAndPath("sexmod", "textures/entity/allie/lamp.png");
            }

            @Override
            public Identifier getAnimationResource(AlliesLampItem animatable) {
                return Identifier.fromNamespaceAndPath("sexmod", "allie/lamp");
            }
        });
    }

    @Override
    public void addRenderData(AlliesLampItem animatable, software.bernie.geckolib.renderer.GeoItemRenderer.RenderData data, software.bernie.geckolib.renderer.base.GeoRenderState renderState, float partialTick) {
        renderState.addGeckolibData(ItemStackTicket.STACK, data.itemStack());
    }

    @Override
    public void submitRenderTasks(software.bernie.geckolib.renderer.base.RenderPassInfo<software.bernie.geckolib.renderer.base.GeoRenderState> info,
                                  net.minecraft.client.renderer.OrderedSubmitNodeCollector collector, RenderType baseType) {
        com.fartypoopy.sexmod.client.geo.StyledWalk.submit(info, collector, baseType, (bone, style, poseStack) -> this.style(bone, style));
    }

    private com.fartypoopy.sexmod.client.geo.StyledWalk.Style style(software.bernie.geckolib.cache.model.GeoBone bone,
                                                                    com.fartypoopy.sexmod.client.geo.StyledWalk.Style style) {
        String name = bone.name();
        if (name.equals("leftArm") || name.equals("rightArm")) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean show = minecraft.player != null
                    && minecraft.player.getPersistentData().getBooleanOr(AlliesLampItem.IN_USE_KEY, false)
                    && minecraft.options.getCameraType().isFirstPerson();
            if (!show) {
                return null;
            }
            return style.with(RenderTypes.entityCutoutNoCull(minecraft.player.getSkin().body().texturePath()));
        }
        return style;
    }
}
