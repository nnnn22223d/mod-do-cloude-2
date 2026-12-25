package com.constelarium.entity;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class VoidHerald extends Monster {
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private int attackTimer = 60, pattern;

    public VoidHerald(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 100;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.ARMOR, 8)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    public boolean enraged() { return getHealth() < getMaxHealth() / 2; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity target = getTarget();
        if (target == null) { setDeltaMovement(getDeltaMovement().scale(0.8)); return; }

        double orbit = tickCount * 0.02;
        Vec3 wanted = target.position().add(Math.cos(orbit) * 8, 3.5, Math.sin(orbit) * 8);
        setDeltaMovement(getDeltaMovement().scale(0.85).add(wanted.subtract(position()).normalize().scale(0.05)));
        getLookControl().setLookAt(target, 30, 30);
        setYRot(getYHeadRot());

        if (--attackTimer > 0) return;
        ServerLevel level = (ServerLevel) level();
        switch (pattern++ % 3) {
            case 0 -> {
                int n = enraged() ? 7 : 4;
                for (int i = 0; i < n; i++) {
                    StarBolt b = new StarBolt(level, this, StarBolt.VOID, 7f);
                    Vec3 d = target.getEyePosition().subtract(b.position());
                    b.shoot(d.x, d.y, d.z, 1.1f, enraged() ? 10f : 6f);
                    level.addFreshEntity(b);
                }
                play("cast", 0.5f);
            }
            case 1 -> {
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(16))) {
                    Vec3 pull = position().subtract(p.position()).normalize().scale(1.1);
                    p.push(pull.x, 0.4, pull.z);
                    p.hurtMarked = true;
                    p.hurt(damageSources().indirectMagic(this, this), 5f);
                }
                Net.fx(level, Net.Fx.WELL, position().add(0, 1, 0), Vec3.ZERO);
                play("vortex", 0.7f);
            }
            default -> {
                Net.fx(level, Net.Fx.VOID, position().add(0, 1, 0), Vec3.ZERO);
                randomTeleport(target.getX() + random.nextInt(13) - 6, target.getY() + 3, target.getZ() + random.nextInt(13) - 6, false);
                Net.fx(level, Net.Fx.VOID, position().add(0, 1, 0), Vec3.ZERO);
                play("dash", 0.5f);
            }
        }
        attackTimer = enraged() ? 35 : 55;
    }

    private void play(String name, float pitch) { playSound(ModRegistry.sound(name), 2f, pitch); }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bar.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override protected SoundEvent getAmbientSound() { return ModRegistry.sound("herald_ambient"); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ModRegistry.sound("herald_hurt"); }
    @Override protected SoundEvent getDeathSound() { return ModRegistry.sound("herald_death"); }
}
