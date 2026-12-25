package com.constelarium.client;

import com.constelarium.Constelarium;
import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import com.constelarium.spell.Spell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientSetup {
    private static final KeyMapping CYCLE = new KeyMapping("key.constelarium.cycle", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G, "key.categories.constelarium");

    @Mod.EventBusSubscriber(modid = Constelarium.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void particles(RegisterParticleProvidersEvent e) {
            e.registerSpriteSet(ModRegistry.STAR.get(), s -> MagicParticle.provider(s, 0.14f, false, 0.75f, 0.92f, 1f));
            e.registerSpriteSet(ModRegistry.GLOW.get(), s -> MagicParticle.provider(s, 0.3f, false, 1f, 0.55f, 0.2f));
            e.registerSpriteSet(ModRegistry.RUNE.get(), s -> MagicParticle.provider(s, 0.13f, true, 0.47f, 0.9f, 1f));
            e.registerSpriteSet(ModRegistry.VOID.get(), s -> MagicParticle.provider(s, 0.2f, true, 0.65f, 0.3f, 1f));
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(ModRegistry.STAR_BOLT.get(), Renderers.Bolt::new);
            e.registerEntityRenderer(ModRegistry.SPELL_FIELD.get(), NoopRenderer::new);
            e.registerEntityRenderer(ModRegistry.VOID_HERALD.get(), Renderers.Herald::new);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(Renderers.HERALD, Renderers.HeraldModel::layer);
        }

        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(CYCLE); }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("hud", (gui, g, partialTick, w, h) -> hud(g, w, h));
        }
    }

    @Mod.EventBusSubscriber(modid = Constelarium.ID, value = Dist.CLIENT)
    public static class GameBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
            ClientState.tick();
            ClientFx.shake *= 0.85f;
            ClientFx.flash *= 0.8f;
            while (CYCLE.consumeClick()) if (Minecraft.getInstance().player != null) Net.select(-1);
        }

        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles e) {
            if (ClientFx.shake < 0.02f) return;
            double t = System.currentTimeMillis() / 18.0;
            e.setPitch(e.getPitch() + (float) Math.sin(t) * ClientFx.shake);
            e.setYaw(e.getYaw() + (float) Math.sin(t * 1.3) * ClientFx.shake * 0.7f);
            e.setRoll(e.getRoll() + (float) Math.sin(t * 0.7) * ClientFx.shake * 0.5f);
        }
    }

    private static void hud(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientFx.flash > 0.02f) g.fill(0, 0, w, h, (int) (ClientFx.flash * 180) << 24 | ClientFx.flashColor);
        Net.Sync d = ClientState.data;
        if (d == null || mc.player == null || mc.options.hideGui) return;
        boolean holding = mc.player.getMainHandItem().getItem() instanceof com.constelarium.item.StaffItem
                || mc.player.getOffhandItem().getItem() instanceof com.constelarium.item.StaffItem;
        if (!holding) return;
        Spell s = Spell.byIndex(d.selected());
        int x = 8, y = h - 40;
        g.blit(Constelarium.id("textures/spell/" + s.key() + ".png"), x, y, 0, 0, 24, 24, 24, 24);
        int cd = ClientState.cooldowns.length > s.ordinal() ? ClientState.cooldowns[s.ordinal()] : 0;
        if (cd > 0) g.fill(x, y + 24 - 24 * cd / s.cooldown, x + 24, y + 24, 0xB0000000);
        g.drawString(mc.font, s.title(), x + 30, y + 1, 0xFFD66E);
        g.fill(x + 29, y + 12, x + 131, y + 20, 0xFF241C50);
        g.fill(x + 30, y + 13, x + 30 + (int) (100 * d.mana() / Math.max(1, d.maxMana())), y + 19, d.mana() >= s.cost ? 0xFF50C8FF : 0xFF80507A);
        g.drawString(mc.font, Component.translatable("gui.constelarium.ether", (int) d.mana(), d.maxMana()), x + 30, y + 22, 0xBEE8FF);
    }
}
