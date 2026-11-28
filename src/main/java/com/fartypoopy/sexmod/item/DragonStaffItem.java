package com.fartypoopy.sexmod.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The tribe control tool. Right-click (on a Kobold or a block) is handled by the Kobold and by {@code TribeEvents};
 * in the air it opens the four-quadrant menu for players that have a tribe. The item has no default use.
 */
public final class DragonStaffItem extends LegacyPurposeItem implements software.bernie.geckolib.animatable.GeoItem {
    private final software.bernie.geckolib.animatable.instance.AnimatableInstanceCache cache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    public DragonStaffItem(Properties properties) {
        super(properties, "dragon_staff", 0);
    }

    /** Original hy.registerControllers: none, the staff geo is static. */
    @Override
    public void registerControllers(software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public software.bernie.geckolib.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            com.fartypoopy.sexmod.client.ClientHooks.openStaffMenu();
        }
        return InteractionResult.FAIL;
    }

    /** 1.21.4: GeckoLib draws the item through its special item model (items/*.json, type geckolib:geckolib). */
    @Override
    public void createGeoRenderer(java.util.function.Consumer<software.bernie.geckolib.animatable.client.GeoRenderProvider> consumer) {
        consumer.accept(new software.bernie.geckolib.animatable.client.GeoRenderProvider() {
            private com.fartypoopy.sexmod.client.DragonStaffRenderer renderer;

            @Override
            public software.bernie.geckolib.renderer.GeoItemRenderer<?> getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new com.fartypoopy.sexmod.client.DragonStaffRenderer();
                }
                return this.renderer;
            }
        });
    }
}
