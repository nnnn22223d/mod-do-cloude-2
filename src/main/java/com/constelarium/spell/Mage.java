package com.constelarium.spell;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Dados do mago. Ficam em PERSISTED_NBT_TAG, que o Forge preserva na morte. */
public class Mage {
    private static final int[] XP = {0, 60, 180, 400, 800};

    private static CompoundTag data(Player p) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag d = persisted.getCompound("constelarium");
        persisted.put("constelarium", d);
        if (!d.contains("mana")) { d.putFloat("mana", 100); d.putInt("learned", 1); }
        return d;
    }

    public static float mana(Player p) { return data(p).getFloat("mana"); }
    public static void setMana(Player p, float v) { data(p).putFloat("mana", Math.max(0, Math.min(v, maxMana(p)))); }
    public static int maxMana(Player p) { return 100 + 25 * (rank(p) - 1); }
    public static int xp(Player p) { return data(p).getInt("xp"); }

    public static int rank(Player p) {
        int xp = xp(p), r = 1;
        while (r < XP.length && xp >= XP[r]) r++;
        return r;
    }

    public static void addXp(ServerPlayer p, int amount) {
        int before = rank(p);
        data(p).putInt("xp", xp(p) + amount);
        if (rank(p) > before) {
            p.sendSystemMessage(Component.translatable("msg.constelarium.rank", rank(p)));
            p.level().playSound(null, p.blockPosition(), ModRegistry.sound("learn"), SoundSource.PLAYERS, 1f, 1.2f);
        }
    }

    public static void setRank(Player p, int rank) { data(p).putInt("xp", XP[Math.max(1, Math.min(rank, XP.length)) - 1]); }
    public static int learnedMask(Player p) { return data(p).getInt("learned"); }
    public static boolean knows(Player p, Spell s) { return (learnedMask(p) & 1 << s.ordinal()) != 0; }
    public static void learn(Player p, Spell s) { data(p).putInt("learned", learnedMask(p) | 1 << s.ordinal()); }
    public static Spell selected(Player p) { return Spell.byIndex(data(p).getInt("selected")); }
    public static void select(Player p, Spell s) { data(p).putInt("selected", s.ordinal()); }

    /** index < 0: próxima magia conhecida. */
    public static void cycle(ServerPlayer p, int index) {
        if (index >= 0) {
            if (index < Spell.values().length && knows(p, Spell.byIndex(index))) select(p, Spell.byIndex(index));
        } else {
            int cur = selected(p).ordinal();
            for (int i = 1; i <= Spell.values().length; i++) {
                Spell s = Spell.byIndex(cur + i);
                if (knows(p, s)) { select(p, s); break; }
            }
        }
        p.displayClientMessage(selected(p).title(), true);
        Net.sync(p, false);
    }

    public static int cooldownLeft(Player p, Spell s) {
        long end = data(p).getLong("cd_" + s.key());
        long left = end - p.level().getServer().overworld().getGameTime();
        return (int) Math.max(0, Math.min(left, s.cooldown));
    }

    public static void setCooldown(Player p, Spell s, int ticks) {
        data(p).putLong("cd_" + s.key(), p.level().getServer().overworld().getGameTime() + ticks);
    }
}
