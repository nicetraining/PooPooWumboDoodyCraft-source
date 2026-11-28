package com.fartypoopy.sexmod.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * 1.21.2 dropped armour materials from armour items: what a piece is made of is read from its equippable component's
 * equipment asset (the look it wears), which is what the girls' material strips and armour table go by.
 */
public enum ArmourKinds {
    LEATHER, GOLD, CHAIN, IRON, DIAMOND, NETHERITE, OTHER;

    /** The material of a worn armour piece, or null when the stack is no armour at all. */
    public static ArmourKinds of(ItemStack stack) {
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.assetId().isEmpty()) {
            return null;
        }
        ResourceKey<EquipmentAsset> asset = equippable.assetId().get();
        if (asset == EquipmentAssets.LEATHER) {
            return LEATHER;
        }
        if (asset == EquipmentAssets.GOLD) {
            return GOLD;
        }
        if (asset == EquipmentAssets.CHAINMAIL) {
            return CHAIN;
        }
        if (asset == EquipmentAssets.IRON) {
            return IRON;
        }
        if (asset == EquipmentAssets.DIAMOND) {
            return DIAMOND;
        }
        if (asset == EquipmentAssets.NETHERITE) {
            return NETHERITE;
        }
        return OTHER;
    }

    /** The slot an armour piece is worn in, or null. */
    public static EquipmentSlot slot(ItemStack stack) {
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? null : equippable.slot();
    }
}
