package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.FapCraft;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;

/** 1.21.4 item model conditions (items/*.json) in place of the old item property overrides. */
final class ItemConditions {
    private ItemConditions() {
    }

    /** sexmod:wand_active - the girl wand glows while the holder looks at a girl. */
    record WandActive() implements ConditionalItemModelProperty {
        static final MapCodec<WandActive> CODEC = MapCodec.unit(new WandActive());

        @Override
        public boolean get(ItemStack stack, ClientLevel level, LivingEntity holder, int seed, ItemDisplayContext context) {
            return WandClient.activeProperty(stack, level, holder, seed) > 0.0F;
        }

        @Override
        public MapCodec<WandActive> type() {
            return CODEC;
        }
    }

    /** sexmod:luna_cast - Luna's rod shows its line while she has cast it. */
    record LunaCast() implements ConditionalItemModelProperty {
        static final MapCodec<LunaCast> CODEC = MapCodec.unit(new LunaCast());

        @Override
        public boolean get(ItemStack stack, ClientLevel level, LivingEntity holder, int seed, ItemDisplayContext context) {
            return holder instanceof com.fartypoopy.sexmod.entity.CompanionEntity companion && companion.fishCast();
        }

        @Override
        public MapCodec<LunaCast> type() {
            return CODEC;
        }
    }

    static void register(RegisterConditionalItemModelPropertyEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(FapCraft.MOD_ID, "wand_active"), WandActive.CODEC);
        event.register(ResourceLocation.fromNamespaceAndPath(FapCraft.MOD_ID, "luna_cast"), LunaCast.CODEC);
    }
}
