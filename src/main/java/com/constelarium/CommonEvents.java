package com.constelarium;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import com.constelarium.spell.Mage;
import com.constelarium.spell.Spell;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constelarium.ID)
public class CommonEvents {
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        int nofall = p.getPersistentData().getInt("constelarium_nofall");
        if (nofall > 0) p.getPersistentData().putInt("constelarium_nofall", nofall - 1);
        if (p.tickCount % 10 != 0 || Mage.mana(p) >= Mage.maxMana(p)) return;
        float regen = 1f;
        if (p.level().isNight() && p.level().canSeeSky(p.blockPosition().above())) regen *= 2;
        if (p.getOffhandItem().is(ModRegistry.AMULET.get())) regen += 0.5f;
        Mage.setMana(p, Mage.mana(p) + regen);
        Net.sync(p, false);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().getInt("constelarium_nofall") > 0) {
            p.getPersistentData().putInt("constelarium_nofall", 0);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { sync(e); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { sync(e); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e); }

    private static void sync(PlayerEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p, false);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal(Constelarium.ID).requires(s -> s.hasPermission(2))
                .then(Commands.literal("learnall").executes(c -> apply(c.getSource(), p -> {
                    for (Spell s : Spell.values()) Mage.learn(p, s);
                })))
                .then(Commands.literal("refill").executes(c -> apply(c.getSource(), p -> Mage.setMana(p, Mage.maxMana(p)))))
                .then(Commands.literal("attune").then(Commands.argument("rank", IntegerArgumentType.integer(1, 5))
                        .executes(c -> apply(c.getSource(), p -> Mage.setRank(p, IntegerArgumentType.getInteger(c, "rank")))))));
    }

    private static int apply(CommandSourceStack source, java.util.function.Consumer<ServerPlayer> action)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        action.accept(p);
        Net.sync(p, false);
        return 1;
    }
}
