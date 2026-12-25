package com.constelarium.entity;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import com.constelarium.spell.Mage;
import com.constelarium.spell.Spell;
import com.constelarium.spell.SpellCasting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Efeito com duração, resolvido no servidor. */
public class SpellField extends Entity {
    public static final int AEGIS = 0, WELL = 1, METEOR = 2, SUPERNOVA = 3, RITUAL = 4, SUMMON = 5;
    private int kind, spell;
    private float power = 1;
    private UUID owner;

    public SpellField(EntityType<?> type, Level level) { super(type, level); noPhysics = true; }

    public static SpellField spawn(ServerPlayer p, Vec3 at, int kind, float power) {
        SpellField f = new SpellField(ModRegistry.SPELL_FIELD.get(), p.level());
        f.kind = kind; f.power = power; f.owner = p.getUUID();
        f.setPos(at.x, at.y, at.z);
        p.level().addFreshEntity(f);
        return f;
    }

    public SpellField spell(Spell s) { spell = s.ordinal(); return this; }
    public boolean isRitual() { return kind == RITUAL || kind == SUMMON; }

    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        ServerPlayer caster = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (caster == null || caster.level() != level) { discard(); return; }
        switch (kind) {
            case AEGIS -> {
                setPos(caster.position());
                if (tickCount % 8 == 1) Net.fx(level, Net.Fx.AEGIS, caster.position(), Vec3.ZERO);
                if (tickCount >= 160 || !caster.isAlive()) discard();
            }
            case WELL -> {
                if (tickCount % 4 == 0) Net.fx(level, Net.Fx.WELL, position().add(0, 1, 0), Vec3.ZERO);
                if (tickCount % 30 == 1) play("vortex", 1f);
                for (LivingEntity e : targets(level, caster, 7)) {
                    Vec3 pull = position().add(0, 1, 0).subtract(e.position());
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(pull.normalize().scale(0.16)));
                    e.hurtMarked = true;
                    if (tickCount % 20 == 0) hit(caster, e, 3f * power);
                }
                if (tickCount >= 100) discard();
            }
            case METEOR -> {
                if (tickCount % 10 == 1) Net.fx(level, Net.Fx.METEOR_MARK, position(), Vec3.ZERO);
                if (tickCount >= 20 && tickCount % 6 == 0) {
                    double x = getX() + random.nextGaussian() * 2.5, z = getZ() + random.nextGaussian() * 2.5;
                    StarBolt m = new StarBolt(level, caster, StarBolt.METEOR, 10f * power);
                    m.setPos(x - 4, getY() + 18, z);
                    Vec3 dir = new Vec3(4, -18, 0);
                    m.shoot(dir.x, dir.y, dir.z, 1.3f, 0);
                    level.addFreshEntity(m);
                    play("meteor", 0.8f + random.nextFloat() * 0.4f);
                }
                if (tickCount >= 80) discard();
            }
            case SUPERNOVA -> {
                setPos(caster.position());
                if (tickCount % 3 == 1) Net.fx(level, Net.Fx.CHARGE, caster.position().add(0, 1, 0), Vec3.ZERO);
                if (tickCount >= 30) {
                    for (LivingEntity e : targets(level, caster, 12)) {
                        hit(caster, e, 30f * power);
                        Vec3 away = e.position().subtract(position()).normalize();
                        e.push(away.x * 1.8, 0.7, away.z * 1.8);
                        e.hurtMarked = true;
                    }
                    Net.fx(level, Net.Fx.SUPERNOVA, position().add(0, 1, 0), Vec3.ZERO);
                    play("explosion", 0.6f);
                    discard();
                }
            }
            case RITUAL, SUMMON -> {
                if (tickCount == 1) play("ritual", 1f);
                if (tickCount % 4 == 0) Net.fx(level, Net.Fx.RITUAL, position(), new Vec3(tickCount / 60.0, 0, 0));
                if (tickCount >= 60) {
                    if (kind == RITUAL) finishRitual(level, caster); else summon(level);
                    discard();
                }
            }
            default -> discard();
        }
    }

    private void finishRitual(ServerLevel level, ServerPlayer caster) {
        Spell s = Spell.byIndex(spell);
        Mage.learn(caster, s);
        Mage.select(caster, s);
        caster.sendSystemMessage(Component.translatable("msg.constelarium.learned", s.title()));
        Net.fx(level, Net.Fx.LEARN, position(), Vec3.ZERO);
        play("learn", 1f);
        Net.sync(caster, false);
    }

    private void summon(ServerLevel level) {
        VoidHerald boss = ModRegistry.VOID_HERALD.get().create(level);
        if (boss == null) return;
        boss.moveTo(getX(), getY() + 3, getZ(), 0, 0);
        level.addFreshEntity(boss);
        Net.fx(level, Net.Fx.SUPERNOVA, boss.position(), Vec3.ZERO);
        play("herald_death", 1.4f);
    }

    private java.util.List<LivingEntity> targets(ServerLevel level, Entity caster, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(r),
                e -> SpellCasting.canHit(caster, e) && e.distanceToSqr(this) <= r * r);
    }

    private void hit(ServerPlayer caster, LivingEntity e, float damage) {
        if (e.hurt(damageSources().indirectMagic(this, caster), damage)) Mage.addXp(caster, 2);
    }

    private void play(String name, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), ModRegistry.sound(name), SoundSource.PLAYERS, 1.2f, pitch);
    }
}
