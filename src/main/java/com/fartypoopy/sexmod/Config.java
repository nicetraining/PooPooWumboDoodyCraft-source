package com.fartypoopy.sexmod;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The original's config/sexmod.json options as a NeoForge common config. {@code shouldLoadOtherSkins} was written but never
 * read by the original, so it is left out.
 */
public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue SHOULD_GEN_BUILDINGS = BUILDER
            .comment("Generate the mod's structures, goblin halls and wild Kobold tribes in new chunks")
            .define("shouldGenBuildings", true);

    public static final ForgeConfigSpec.BooleanValue ALLOW_FLYING = BUILDER
            .comment("Let the Bee, Allie and Galath player-girl forms fly (original ei.ag)")
            .define("allowFlying", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
