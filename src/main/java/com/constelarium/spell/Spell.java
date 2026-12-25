package com.constelarium.spell;

import com.constelarium.registry.ModRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/** A ordem define o bit salvo e o ícone; acrescente novas magias no fim. */
public enum Spell {
    LANCE(10, 16, 1, 0, () -> Items.AIR),
    COMET(15, 80, 1, 2, () -> Items.FEATHER),
    LENS(15, 240, 1, 2, () -> Items.GOLDEN_CARROT),
    AEGIS(30, 400, 2, 4, () -> Items.SHIELD),
    AURORA(35, 360, 2, 5, () -> Items.GLISTERING_MELON_SLICE),
    WELL(40, 280, 3, 7, () -> Items.ENDER_PEARL),
    METEOR(55, 400, 4, 10, () -> Items.FIRE_CHARGE),
    SUPERNOVA(100, 1200, 5, 15, () -> ModRegistry.STAR_HEART.get());

    public final int cost, cooldown, rank, levels;
    private final Supplier<Item> catalyst;

    Spell(int cost, int cooldown, int rank, int levels, Supplier<Item> catalyst) {
        this.cost = cost; this.cooldown = cooldown; this.rank = rank; this.levels = levels; this.catalyst = catalyst;
    }

    public Item catalyst() { return catalyst.get(); }
    public String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    public Component title() { return Component.translatable("spell.constelarium." + key()); }
    public Component description() { return Component.translatable("spell.constelarium." + key() + ".desc"); }
    public static Spell byIndex(int i) { return values()[Math.floorMod(i, values().length)]; }
}
