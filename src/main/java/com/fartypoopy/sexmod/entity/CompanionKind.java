package com.fartypoopy.sexmod.entity;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Locale;

/**
 * Stable character catalogue reconstructed from the original entity registry.
 * Registry paths intentionally match the 1.12.2 JAR so commands, assets, and
 * existing saves have the best possible migration path.
 */
public enum CompanionKind {
    JENNY(
            "jenny", "Jenny",
            "jenny/jennydressed",
            "textures/entity/jenny/jenny.png",
            "jenny/jenny",
            "animation.jenny.idle", "animation.jenny.walk",
            0.49F, 1.95F, 20.0D, 0.50D, 0x322640, 0xC11A85
    ),
    ELLIE(
            "ellie", "Ellie",
            "ellie/dressed",
            "textures/entity/ellie/ellie.png",
            "ellie/ellie",
            "animation.ellie.idle", "animation.ellie.walk",
            0.60F, 1.80F, 20.0D, 0.50D, 0x161616, 0x980000
    ),
    SLIME(
            "slime", "Slime",
            "slime/dressed",
            "textures/entity/slime/slime.png",
            "slime/slime",
            "animation.slime.idle", "animation.slime.walk",
            0.60F, 1.80F, 20.0D, 0.28D, 0xC8ECA4, 0x7DCC6A
    ),
    BIA(
            "bia", "Bia",
            "bia/biadressed",
            "textures/entity/bia/bia.png",
            "bia/bia",
            "animation.bia.idle", "animation.bia.walk",
            0.49F, 1.65F, 20.0D, 0.50D, 0x724530, 0x6EB24B
    ),
    BEE(
            "bee", "Bee",
            "bee/bee",
            "textures/entity/bee/bee.png",
            "bee/bee",
            "animation.bee.idle", "animation.bee.idle",
            0.30F, 1.50F, 12.0D, 0.20D, 0xFED668, 0x43241B
    ),
    LUNA(
            "luna", "Luna",
            "cat/cat",
            "textures/entity/cat/cat.png",
            "cat/cat",
            "animation.cat.idle", "animation.cat.walk",
            0.60F, 1.80F, 20.0D, 0.50D, 0x78443B, 0x792946
    ),
    ALLIE(
            "allie", "Allie",
            "allie/allie",
            "textures/entity/allie/allie.png",
            "allie/allie",
            "animation.allie.null", "animation.allie.null",
            0.50F, 1.00F, 20.0D, 0.28D, 0x5FD5AF, 0xD8B899
    ),
    KOBOLD(
            "kobold", "Kobold",
            "kobold/kobold",
            "textures/entity/kobold/kobold.png",
            "kobold/kobold",
            "animation.kobold.idle", "animation.kobold.walk",
            0.50F, 0.99F, 20.0D, 0.50D, 0x783F69, 0xE7B36E
    ),
    GOBLIN(
            "goblin", "Goblin",
            "goblin/goblin",
            "textures/entity/goblin/goblin.png",
            "goblin/goblin",
            "animation.goblin.idle", "animation.goblin.walk",
            0.50F, 0.99F, 20.0D, 0.50D, 0x009A00, 0x004C00
    ),
    GALATH(
            "galath", "Galath",
            "galath/galath",
            "textures/entity/galath/galath.png",
            "galath/galath",
            "animation.galath.idle", "animation.galath.walk",
            0.60F, 1.80F, 110.0D, 0.60D, 0xFF0000, 0xFF0000
    ),
    MANGLELIE(
            "manglelie", "Manglelie",
            "manglelie/manglelie",
            "textures/entity/manglelie/manglelie.png",
            "manglelie/manglelie",
            "animation.manglelie.idle", "animation.manglelie.walk",
            0.60F, 1.80F, 20.0D, 0.50D, 0xF9F9F9, 0x817AC6
    );

    private final String registryPath;
    private final String displayName;
    private final String modelPath;
    private final String texturePath;
    private final String animationPath;
    private final RawAnimation idleAnimation;
    private final RawAnimation walkAnimation;
    private final String animationPrefix;
    private final java.util.Map<String, RawAnimation> stateAnimations = new java.util.concurrent.ConcurrentHashMap<>();
    private final float width;
    private final float height;
    private final double maxHealth;
    private final double movementSpeed;
    private final int primaryEggColor;
    private final int secondaryEggColor;

    CompanionKind(
            String registryPath,
            String displayName,
            String modelPath,
            String texturePath,
            String animationPath,
            String idleAnimation,
            String walkAnimation,
            float width,
            float height,
            double maxHealth,
            double movementSpeed,
            int primaryEggColor,
            int secondaryEggColor
    ) {
        this.registryPath = registryPath;
        this.displayName = displayName;
        this.modelPath = modelPath;
        this.texturePath = texturePath;
        this.animationPath = animationPath;
        this.idleAnimation = RawAnimation.begin().thenLoop(idleAnimation);
        this.walkAnimation = RawAnimation.begin().thenLoop(walkAnimation);
        this.animationPrefix = idleAnimation.substring(0, idleAnimation.lastIndexOf('.') + 1);
        this.width = width;
        this.height = height;
        this.maxHealth = maxHealth;
        this.movementSpeed = movementSpeed;
        this.primaryEggColor = primaryEggColor;
        this.secondaryEggColor = secondaryEggColor;
    }

    public String registryPath() {
        return this.registryPath;
    }

    public String displayName() {
        return this.displayName;
    }

    public ResourceLocation modelResource() {
        return ResourceLocation.fromNamespaceAndPath("sexmod", this.modelPath);
    }

    public ResourceLocation modelResource(OutfitMode outfit) {
        String selectedPath = switch (outfit) {
            case ALTERNATE -> switch (this) {
                case JENNY -> "jenny/jennynude";
                case ELLIE -> "ellie/nude";
                case SLIME -> "slime/nude";
                case BIA -> "bia/bianude";
                default -> this.modelPath;
            };
            case ARMORED -> switch (this) {
                case ALLIE -> "allie/armored";
                case BEE -> "bee/armored";
                case SLIME -> "slime/armored";
                case KOBOLD -> "kobold/armored";
                case GOBLIN -> "goblin/armored";
                default -> this.modelPath;
            };
            default -> this.modelPath;
        };

        return ResourceLocation.fromNamespaceAndPath("sexmod", selectedPath);
    }

    public ResourceLocation textureResource() {
        return ResourceLocation.fromNamespaceAndPath("sexmod", this.texturePath);
    }

    public ResourceLocation animationResource() {
        return ResourceLocation.fromNamespaceAndPath("sexmod", this.animationPath);
    }

    public RawAnimation idleAnimation() {
        return this.idleAnimation;
    }

    public RawAnimation walkAnimation() {
        return this.walkAnimation;
    }

    public float width() {
        return this.width;
    }

    public float height() {
        return this.height;
    }

    public double maxHealth() {
        return this.maxHealth;
    }

    public double movementSpeed() {
        return this.movementSpeed;
    }

    public int primaryEggColor() {
        return this.primaryEggColor;
    }

    public int secondaryEggColor() {
        return this.secondaryEggColor;
    }

    public String spawnEggPath() {
        return this.registryPath + "_spawn_egg";
    }

    public boolean supportsOutfit(OutfitMode outfit) {
        return switch (outfit) {
            case DEFAULT -> true;
            case ALTERNATE -> this == JENNY
                    || this == ELLIE
                    || this == SLIME
                    || this == BIA;
            case ARMORED -> this == ALLIE
                    || this == BEE
                    || this == SLIME
                    || this == KOBOLD
                    || this == GOBLIN;
        };
    }

    public int appearanceVariants() {
        return switch (this) {
            case KOBOLD -> 8;
            case GOBLIN -> 8;
            case GALATH, MANGLELIE -> 2;
            default -> 1;
        };
    }

    /** Luna's equipment screen has an extra fishing-rod slot (original 7-slot menu). */
    public boolean hasFishingRodSlot() {
        return this == LUNA;
    }

    /** Kinds with the original 27-slot storage chest (Kobold and Bee). */
    public boolean hasStorage() {
        return this == KOBOLD || this == BEE;
    }

    /**
     * Jenny, Ellie, Bia and Luna share the original's master logic: follow, fight, get downed, heal,
     * go home. The other kinds have their own AI in the original and get it when they are ported.
     */
    public boolean hasMasterAI() {
        return this == JENNY || this == ELLIE || this == BIA || this == LUNA;
    }

    /** Jenny, Ellie and Bia can be stripped and dressed again; nudity is not saved (as in the original). */
    public boolean hasClothingToggle() {
        return this == JENNY || this == ELLIE || this == BIA;
    }

    /** Translation key of the line said when she is following somebody else (Luna is never busy). */
    public String busyDialogue() {
        return switch (this) {
            case JENNY -> "jenny.dialogue.busy";
            case ELLIE -> "ellie.dialogue.busy";
            case BIA -> "bia.dialogue.busy";
            default -> null;
        };
    }

    /** "animation.<model>." of this kind. */
    public String animationPrefix() {
        return this.animationPrefix;
    }

    /** Looping animation of this kind for a base state such as "downed" or "fastwalk". */
    public RawAnimation stateAnimation(String suffix) {
        return this.stateAnimations.computeIfAbsent(suffix, key -> HELD_STATES.contains(key)
                ? RawAnimation.begin().thenPlayAndHold(this.animationPrefix + key)
                : RawAnimation.begin().thenLoop(this.animationPrefix + key));
    }

    /** Original em.a(name, false, ...): these state animations hold their last frame, every other one loops. */
    private static final java.util.Set<String> HELD_STATES = java.util.Set.of(
            "attack", "attack0", "attack1", "attack2", "bowcharge", "throwpearl", "summon", "strip", "wait");

    /** The original let any player open a Kobold's (paid) action menu, owned or not. */
    public boolean opensMenuToStrangers() {
        return this == KOBOLD;
    }

    public boolean canFly() {
        return this == BEE;
    }

    public static CompanionKind byName(String value) {
        if (value == null || value.isBlank()) {
            return JENNY;
        }

        String normalized = value.toLowerCase(Locale.ROOT);
        for (CompanionKind kind : values()) {
            if (kind.registryPath.equals(normalized) || kind.name().equalsIgnoreCase(value)) {
                return kind;
            }
        }

        return JENNY;
    }
}
