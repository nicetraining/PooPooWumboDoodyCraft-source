package com.fartypoopy.sexmod.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.state.AnimationTest;
import software.bernie.geckolib.animation.object.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.UUID;

public final class KoboldEggEntity extends PathfinderMob implements GeoEntity {
    public static final int MAX_HATCH_AGE = 12_000;
    private static final String DEFAULT_COLOR = "PURPLE";
    private static final EntityDataAccessor<Integer> DATA_AGE =
            SynchedEntityData.defineId(KoboldEggEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_COLOR =
            SynchedEntityData.defineId(KoboldEggEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Optional<UUID>> DATA_TRIBE =
            SynchedEntityData.defineId(KoboldEggEntity.class, com.fartypoopy.sexmod.registry.ModDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(KoboldEggEntity.class, com.fartypoopy.sexmod.registry.ModDataSerializers.OPTIONAL_UUID);
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private boolean hatching;

    public KoboldEggEntity(EntityType<? extends KoboldEggEntity> type, Level level) {
        super(type, level);
        this.setNoAi(true);
        this.setPersistenceRequired();
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AGE, 0);
        builder.define(DATA_COLOR, DEFAULT_COLOR);
        builder.define(DATA_TRIBE, Optional.empty());
        builder.define(DATA_OWNER, Optional.empty());
    }

    public int hatchAge() {
        return this.entityData.get(DATA_AGE);
    }

    public void setHatchAge(int age) {
        this.entityData.set(DATA_AGE, Math.clamp(age, 0, MAX_HATCH_AGE));
    }

    public String eggColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public void setEggColor(String color) {
        this.entityData.set(DATA_COLOR, color == null ? DEFAULT_COLOR : color);
    }

    public Optional<UUID> tribeId() {
        return this.entityData.get(DATA_TRIBE);
    }

    public void setTribeId(UUID tribeId) {
        this.entityData.set(DATA_TRIBE, Optional.ofNullable(tribeId));
    }

    public Optional<UUID> ownerId() {
        return this.entityData.get(DATA_OWNER);
    }

    public void setOwnerId(UUID ownerId) {
        this.entityData.set(DATA_OWNER, Optional.ofNullable(ownerId));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || this.hatching) {
            return;
        }

        int nextAge = Math.min(MAX_HATCH_AGE, this.hatchAge() + 1);
        this.setHatchAge(nextAge);
        if (nextAge >= MAX_HATCH_AGE) {
            this.hatch((ServerLevel) this.level());
        }
    }

    /** Original i.a(): a new Kobold of the tribe, owned by the tribe master, with the tribe's name. */
    private void hatch(ServerLevel level) {
        this.hatching = true;
        com.fartypoopy.sexmod.tribe.TribeData data = com.fartypoopy.sexmod.tribe.TribeData.get(level.getServer());
        java.util.UUID tribeId = this.tribeId().orElse(UUID.randomUUID());
        com.fartypoopy.sexmod.tribe.KoboldColor color = com.fartypoopy.sexmod.tribe.KoboldColor.byName(this.eggColor());
        com.fartypoopy.sexmod.tribe.Tribe tribe = data.getOrCreate(tribeId, color);
        CompanionEntity kobold = com.fartypoopy.sexmod.tribe.TribeManager.newKobold(
                level, tribeId, (float) (Math.random() * 0.25D), tribe.color);
        if (kobold == null) {
            this.hatching = false;
            return;
        }
        kobold.snapTo(this.getX() + 0.5D, this.getY(), this.getZ() + 0.5D, this.getYRot(), 0.0F);
        tribe.members.put(kobold.getUUID(), kobold.blockPosition());
        if (tribe.master != null) {
            kobold.setMaster(tribe.master);
        }
        for (CompanionEntity member : com.fartypoopy.sexmod.tribe.TribeManager.loadedMembers(level.getServer(), tribe)) {
            if (!"null".equals(member.tribeName())) {
                kobold.setTribeName(member.tribeName());
                break;
            }
        }
        data.touch();
        if (!level.addFreshEntity(kobold)) {
            this.hatching = false;
            return;
        }
        for (int i = 0; i < 30; i++) {
            // original i.a(): 30 explosion puffs at +0.5, each flying off at random(-1..1) on every axis
            level.sendParticles(ParticleTypes.POOF, this.getX() + 0.5D, this.getY() + 0.5D, this.getZ() + 0.5D, 0,
                    (this.random.nextBoolean() ? 1 : -1) * this.random.nextFloat(),
                    (this.random.nextBoolean() ? 1 : -1) * this.random.nextFloat(),
                    (this.random.nextBoolean() ? 1 : -1) * this.random.nextFloat(), 1.0D);
        }
        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.5F, 1.0F);
        if (tribe.master != null) {
            net.minecraft.server.level.ServerPlayer owner = level.getServer().getPlayerList().getPlayer(tribe.master);
            if (owner != null) {
                owner.displayClientMessage(Component.literal(kobold.koboldName() + " ").withStyle(tribe.color.chat())
                        .append(Component.literal("has become a ").withStyle(net.minecraft.ChatFormatting.WHITE))
                        .append(Component.literal("new tribe member").withStyle(net.minecraft.ChatFormatting.RED))
                        .append(Component.literal("!").withStyle(net.minecraft.ChatFormatting.WHITE)), false);
                // original i.a(ff): ENTITY_ARROW_HIT_PLAYER and ENTITY_FIREWORK_TWINKLE_FAR, only to the owner
                notify(owner, SoundEvents.ARROW_HIT_PLAYER);
                notify(owner, SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR);
            }
        }
        this.discard();
    }

    /** Player.playNotifySound before 1.21.11: a sound only that player hears. */
    private static void notify(net.minecraft.world.entity.player.Player player, net.minecraft.sounds.SoundEvent sound) {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.NEUTRAL,
                    serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), 1.0F, 1.0F, serverPlayer.getRandom().nextLong()));
        }
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        this.writeTag(tag);
        output.store(tag);
    }

    private void writeTag(CompoundTag tag) {
        this.tribeId().ifPresent(tribe -> tag.putString("tribeID", tribe.toString()));
        tag.putString("egg_color", this.eggColor());
        tag.putInt("eggAge", this.hatchAge());
        this.ownerId().ifPresent(owner -> tag.store("FapCraftOwner", net.minecraft.core.UUIDUtil.CODEC, owner));
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        this.readTag(com.fartypoopy.sexmod.compat.TagIO.whole(input));
    }

    private void readTag(CompoundTag tag) {
        this.setTribeId(readUuid(tag, "tribeID").orElse(null));
        if (tag.contains("egg_color")) {
            this.setEggColor(tag.getStringOr("egg_color", ""));
        }
        if (tag.contains("eggAge")) {
            this.setHatchAge(tag.getIntOr("eggAge", 0));
        }
        this.setOwnerId(readUuid(tag, "FapCraftOwner").orElse(null));
        this.setNoAi(true);
    }

    private static Optional<UUID> readUuid(CompoundTag tag, String key) {
        try {
            if (tag.read(key, net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
                return Optional.of(tag.read(key, net.minecraft.core.UUIDUtil.CODEC).orElse(null));
            }
        } catch (RuntimeException ignored) {
            // Malformed UUID arrays from old saves are treated as absent.
        }

        if (tag.contains(key)) {
            try {
                return Optional.of(UUID.fromString(tag.getStringOr(key, "")));
            } catch (IllegalArgumentException ignored) {
                // Invalid legacy UUID strings are treated as absent.
            }
        }
        return Optional.empty();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, this::animationPredicate));
    }

    private PlayState animationPredicate(AnimationTest<KoboldEggEntity> state) {
        int age = this.hatchAge();
        String animation;
        if (MAX_HATCH_AGE - age < 20) {
            animation = "animation.model.hatch";
        } else {
            float progress = (float) age / MAX_HATCH_AGE;
            if (progress > 0.98F) {
                animation = "animation.model.veryfast";
            } else if (progress > 0.85F) {
                animation = "animation.model.fast";
            } else if (progress > 0.75F) {
                animation = "animation.model.medium";
            } else if (progress > 0.5F) {
                animation = "animation.model.slow";
            } else {
                animation = "animation.model.null";
            }
        }
        return state.setAndContinue(RawAnimation.begin().thenLoop(animation));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
