package com.constelarium.spell;

import com.constelarium.entity.SpellField;
import com.constelarium.entity.StarBolt;
import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SpellCasting {
    public static boolean cast(ServerPlayer p, float power, float cooldownScale) {
        Spell s = Mage.selected(p);
        if (!Mage.knows(p, s)) return fail(p, "unknown");
        if (Mage.cooldownLeft(p, s) > 0) return fail(p, "cooldown");
        if (!p.isCreative() && Mage.mana(p) < s.cost) return fail(p, "no_ether");

        if (!p.isCreative()) Mage.setMana(p, Mage.mana(p) - s.cost);
        Mage.setCooldown(p, s, Math.round(s.cooldown * cooldownScale));
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();

        switch (s) {
            case LANCE -> {
                StarBolt bolt = new StarBolt(level, p, StarBolt.STAR, 7f * power);
                bolt.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 2.2f, 0.3f);
                level.addFreshEntity(bolt);
                sound(p, "cast", 1.1f);
                Net.fx(level, Net.Fx.CAST, eye.add(look.scale(0.8)), look);
            }
            case COMET -> {
                Vec3 v = look.scale(1.8 * Math.sqrt(power));
                p.setDeltaMovement(v.x, Math.max(v.y * 0.7, 0.3), v.z);
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
                p.getPersistentData().putInt("constelarium_nofall", 100);
                sound(p, "dash", 1f);
                Net.fx(level, Net.Fx.DASH, p.position().add(0, 1, 0), look);
            }
            case LENS -> {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), x -> x != p)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (200 * power)));
                }
                sound(p, "lens", 1f);
                Net.fx(level, Net.Fx.LENS, eye, look);
            }
            case AEGIS -> {
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, power > 1 ? 2 : 1));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
                SpellField.spawn(p, p.position(), SpellField.AEGIS, power);
                sound(p, "shield", 1f);
            }
            case AURORA -> {
                for (Player ally : level.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8))) {
                    ally.heal(8f * power);
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
                    Net.fx(level, Net.Fx.HEAL, ally.position(), Vec3.ZERO);
                }
                sound(p, "heal", 1f);
            }
            case WELL -> {
                SpellField.spawn(p, aim(p, 24), SpellField.WELL, power);
                sound(p, "cast", 0.7f);
            }
            case METEOR -> {
                SpellField.spawn(p, aim(p, 40), SpellField.METEOR, power);
                sound(p, "ritual", 1.5f);
            }
            case SUPERNOVA -> {
                SpellField.spawn(p, p.position(), SpellField.SUPERNOVA, power);
                sound(p, "charge", 1f);
            }
        }
        Mage.addXp(p, Math.max(1, s.cost / 10));
        Net.sync(p, false);
        return true;
    }

    private static Vec3 aim(ServerPlayer p, double range) {
        HitResult hit = p.pick(range, 1f, false);
        return hit.getLocation();
    }

    private static boolean fail(ServerPlayer p, String why) {
        p.displayClientMessage(Component.translatable("msg.constelarium." + why), true);
        sound(p, "fail", 1f);
        return false;
    }

    public static void sound(Entity at, String name, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), ModRegistry.sound(name), SoundSource.PLAYERS,
                1f, pitch * (0.93f + at.level().random.nextFloat() * 0.14f));
    }

    /** Respeita aliados, pets do conjurador e a regra de PvP. */
    public static boolean canHit(Entity caster, Entity target) {
        if (!(target instanceof LivingEntity) || target == caster || !target.isAlive()) return false;
        if (caster == null) return true;
        if (caster.isAlliedTo(target)) return false;
        if (target instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        return !(caster instanceof Player a && target instanceof Player b) || a.canHarmPlayer(b);
    }
}
