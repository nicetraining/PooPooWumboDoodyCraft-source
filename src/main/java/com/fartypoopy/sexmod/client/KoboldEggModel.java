package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.FapCraft;
import com.fartypoopy.sexmod.entity.KoboldEggEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;

public final class KoboldEggModel extends GeoModel<KoboldEggEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(
            FapCraft.MOD_ID, "kobold/koboldegg");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            FapCraft.MOD_ID, "textures/entity/kobold/koboldegg.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            FapCraft.MOD_ID, "kobold/egg");

    @Override
    public Identifier getModelResource(com.geckolib.renderer.base.GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(com.geckolib.renderer.base.GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(KoboldEggEntity entity) {
        return ANIMATION;
    }
}
