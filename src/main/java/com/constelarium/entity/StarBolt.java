package com.constelarium.entity;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import com.constelarium.spell.SpellCasting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class StarBolt extends ThrowableProjectile {
    public static final int STAR = 0, METEOR = 1, VOID = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(StarBolt.class, EntityDataSerializers.INT);
    private float damage;

    public StarBolt(EntityType<? extends StarBolt> type, Level level) { super(type, level); }

    public StarBolt(Level level, LivingEntity owner, int kind, float damage) {
        super(ModRegistry.STAR_BOLT.get(), owner, level);
        this.damage = damage;
        entityData.set(KIND, kind);
    }

    public int kind() { return entityData.get(KIND); }

    @Override protected void defineSynchedData() { entityData.define(KIND, STAR); }
    @Override protected float getGravity() { return 0f; }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected boolean canHitEntity(Entity e) { return super.canHitEntity(e) && SpellCasting.canHit(getOwner(), e); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            var type = switch (kind()) { case METEOR -> ModRegistry.GLOW.get(); case VOID -> ModRegistry.VOID.get(); default -> ModRegistry.STAR.get(); };
            Vec3 v = getDeltaMovement();
            for (int i = 0; i < 3; i++) {
                double f = i / 3.0;
                level().addParticle(type, getX() - v.x * f, getY() + 0.2 - v.y * f, getZ() - v.z * f,
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else if (tickCount > 100) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!level().isClientSide && kind() != METEOR) {
            Entity target = hit.getEntity();
            if (target.hurt(damageSources().indirectMagic(this, getOwner()), damage)
                    && getOwner() instanceof net.minecraft.server.level.ServerPlayer p) {
                com.constelarium.spell.Mage.addXp(p, 3);
                Net.sync(p, false);
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            Vec3 at = hit.getLocation();
            if (kind() == METEOR) {
                for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5),
                        x -> SpellCasting.canHit(getOwner(), x))) {
                    e.hurt(damageSources().indirectMagic(this, getOwner()), damage);
                    e.setSecondsOnFire(4);
                }
                Net.fx(server, Net.Fx.METEOR_HIT, at, Vec3.ZERO);
                server.playSound(null, at.x, at.y, at.z, ModRegistry.sound("explosion"), getSoundSource(), 1.5f, 0.9f + random.nextFloat() * 0.3f);
            } else {
                Net.fx(server, kind() == VOID ? Net.Fx.VOID : Net.Fx.IMPACT, at, Vec3.ZERO);
                server.playSound(null, at.x, at.y, at.z, ModRegistry.sound("impact"), getSoundSource(), 1f, 0.9f + random.nextFloat() * 0.3f);
            }
            discard();
        }
    }
}
