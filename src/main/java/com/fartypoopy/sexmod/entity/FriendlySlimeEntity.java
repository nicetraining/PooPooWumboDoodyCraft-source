package com.fartypoopy.sexmod.entity;

import com.fartypoopy.sexmod.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;

/**
 * The slime girl's baby (original {@code ay}): a harmless vanilla-looking slime that hops about slowly, never
 * despawns and, after 7 minutes, turns into a new slime girl.
 */
public class FriendlySlimeEntity extends Slime {
    /** Original ay.b: 8400 ticks until she is grown. */
    public static final int GROW_AGE = 8400;

    private static final EntityDataAccessor<Integer> DATA_AGE =
            SynchedEntityData.defineId(FriendlySlimeEntity.class, EntityDataSerializers.INT);

    public FriendlySlimeEntity(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AGE, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // Only floating and random hops: no attacking, no targets.
        this.targetSelector.removeAllGoals(goal -> true);
        this.goalSelector.removeAllGoals(goal -> goal.getClass().getSimpleName().contains("Attack"));
    }

    @Override
    protected boolean isDealsDamage() {
        return false;
    }

    /** Original random hop every 50 to 150 ticks. */
    @Override
    protected int getJumpDelay() {
        return 50 + this.random.nextInt(101);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // 1.21.11: an entity type is kept in peaceful unless it is built notInPeaceful(); the friendly slime never was
    public int ageInTicks() {
        return this.entityData.get(DATA_AGE);
    }

    @Override
    public void tick() {
        super.tick();
        int age = this.ageInTicks() + 1;
        if (this.level() instanceof ServerLevel serverLevel) {
            this.entityData.set(DATA_AGE, age);
            if (age > GROW_AGE) {
                CompanionEntity adult = ModEntities.get(CompanionKind.SLIME).create(serverLevel, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
                if (adult != null) {
                    adult.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
                    serverLevel.addFreshEntity(adult);
                    // original ay: fn.a(ENTITY_EXPERIENCE_ORB_PICKUP) goes through World.playSound(x, y, z, ...), which does
                    // nothing on the server, so growing up is silent
                    this.discard();
                }
            }
        } else if (age > GROW_AGE * 0.95D) {
            this.growParticle(ParticleTypes.CLOUD);
        } else if (age > GROW_AGE * 0.7D && this.tickCount % 10 == 0) {
            this.growParticle(ParticleTypes.HAPPY_VILLAGER);
        }
    }

    /** Original ay.a(EnumParticleTypes): within +-width around her, 0.15 up plus her height, drifting gaussian * 0.02. */
    private void growParticle(net.minecraft.core.particles.SimpleParticleType type) {
        double vx = this.random.nextGaussian() * 0.02D;
        double vy = this.random.nextGaussian() * 0.02D;
        double vz = this.random.nextGaussian() * 0.02D;
        float width = this.getBbWidth();
        this.level().addParticle(type,
                this.getX() + this.random.nextFloat() * width * 2.0F - width,
                this.getY() + 0.15D + this.random.nextFloat() * this.getBbHeight(),
                this.getZ() + this.random.nextFloat() * width * 2.0F - width, vx, vy, vz);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        this.writeTag(tag);
        output.store(tag);
    }

    private void writeTag(CompoundTag tag) {
        tag.putInt("ageInTicks", this.ageInTicks());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        this.readTag(com.fartypoopy.sexmod.compat.TagIO.whole(input));
    }

    private void readTag(CompoundTag tag) {
        this.entityData.set(DATA_AGE, tag.getIntOr("ageInTicks", 0));
    }
}
