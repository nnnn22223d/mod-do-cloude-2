package com.constelarium.client;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

/** Coreografia dos efeitos. Cores em 0xRRGGBB. */
public class ClientFx {
    static float shake, flash;
    static int flashColor;
    private static final RandomSource RAND = RandomSource.create();

    public static void play(Net.FxMsg m) {
        Vec3 p = new Vec3(m.x(), m.y(), m.z()), dir = new Vec3(m.dx(), m.dy(), m.dz());
        switch (m.type()) {
            case CAST -> { burst(ModRegistry.STAR, p, 10, 0.12, 0xBEE8FF); ring(ModRegistry.RUNE, p, 0.5, 8, 0, 0, 0x78E6FF); }
            case IMPACT -> {
                burst(ModRegistry.GLOW, p, 6, 0.05, 0xFFFFFF);
                burst(ModRegistry.STAR, p, 30, 0.35, 0x78E6FF);
                ring(ModRegistry.GLOW, p, 0.2, 20, 0.3, 0, 0x3C78FF);
                feel(p, 0.6f, 0, 0);
            }
            case DASH -> {
                for (int i = 0; i < 40; i++) {
                    Vec3 q = p.add(dir.scale(-i * 0.06)).add(rand(0.3));
                    add(ModRegistry.STAR, q, dir.scale(-0.1), 0xFFD66E);
                }
                ring(ModRegistry.GLOW, p, 0.3, 24, 0.25, 0, 0xFFF0B0);
            }
            case LENS -> { ring(ModRegistry.RUNE, p, 1.0, 16, 0.4, 0, 0xC8D2FF); burst(ModRegistry.GLOW, p, 20, 0.2, 0xA0B4FF); }
            case HEAL -> {
                for (int i = 0; i < 48; i++) {
                    double a = i * 0.45, r = 1.1 - i * 0.012;
                    add(ModRegistry.STAR, p.add(Math.cos(a) * r, i * 0.05, Math.sin(a) * r), new Vec3(0, 0.05, 0),
                            i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0x70FFB0 : 0x78E6FF);
                }
            }
            case AEGIS -> {
                double t = System.currentTimeMillis() / 300.0;
                for (int i = 0; i < 6; i++) {
                    double a = t + i * Math.PI / 3;
                    add(ModRegistry.STAR, p.add(Math.cos(a) * 1.1, 0.4 + 0.25 * i, Math.sin(a) * 1.1), Vec3.ZERO, 0x78E6FF);
                }
                ring(ModRegistry.RUNE, p.add(0, 0.1, 0), 1.2, 6, 0, 0.01, 0xFFD66E);
            }
            case WELL -> {
                for (int i = 0; i < 14; i++) {
                    Vec3 off = rand(1).normalize().scale(3.5);
                    add(ModRegistry.VOID, p.add(off), off.scale(-0.09).add(off.cross(new Vec3(0, 1, 0)).scale(0.04)), 0xB070FF);
                }
                add(ModRegistry.GLOW, p, Vec3.ZERO, 0x6428C8);
            }
            case METEOR_MARK -> { ring(ModRegistry.RUNE, p.add(0, 0.2, 0), 5, 36, 0, 0, 0xFF963C); ring(ModRegistry.GLOW, p, 2.5, 18, 0, 0.03, 0xFFC850); }
            case METEOR_HIT -> {
                burst(ModRegistry.GLOW, p, 14, 0.15, 0xFFF0C8);
                burst(ModRegistry.STAR, p, 60, 0.6, 0xFF8C28);
                ring(ModRegistry.GLOW, p.add(0, 0.2, 0), 0.5, 40, 0.55, 0, 0xE0300A);
                feel(p, 2.0f, 0.25f, 0xFF8030);
            }
            case CHARGE -> {
                for (int i = 0; i < 20; i++) {
                    Vec3 off = rand(1).normalize().scale(4);
                    add(ModRegistry.STAR, p.add(off), off.scale(-0.11), i % 2 == 0 ? 0xFFE6A0 : 0x78E6FF);
                }
                feel(p, 0.4f, 0, 0);
            }
            case SUPERNOVA -> {
                burst(ModRegistry.GLOW, p, 40, 0.3, 0xFFFFFF);
                burst(ModRegistry.STAR, p, 220, 1.3, 0xFFD66E);
                for (int k = 0; k < 3; k++) ring(ModRegistry.GLOW, p, 0.5 + k, 60, 1.1 - k * 0.2, 0, k == 0 ? 0xFFFFFF : k == 1 ? 0x78E6FF : 0x9650E6);
                feel(p, 4f, 0.7f, 0xFFF4D0);
            }
            case RITUAL -> {
                double progress = dir.x;
                double r = 2.2 - 1.6 * progress;
                ring(ModRegistry.RUNE, p.add(0, 0.2 + progress, 0), r, 12, 0, 0.02, 0x78E6FF);
                ring(ModRegistry.STAR, p.add(0, 2.5 * progress, 0), r * 0.6, 8, 0, 0, 0xFFD66E);
                add(ModRegistry.GLOW, p.add(0, 0.5 + progress * 1.5, 0), Vec3.ZERO, 0xBEE8FF);
            }
            case LEARN -> {
                // constelação: estrelas ligadas por linhas de brilho
                Vec3[] stars = new Vec3[6];
                for (int i = 0; i < 6; i++) stars[i] = p.add(Math.cos(i * 1.05) * 1.6, 1.5 + rand(0.8).y, Math.sin(i * 1.05) * 1.6);
                for (int i = 0; i < 6; i++) {
                    burst(ModRegistry.STAR, stars[i], 6, 0.03, 0xFFD66E);
                    for (int s = 1; s < 10; s++) add(ModRegistry.GLOW, stars[i].add(stars[(i + 1) % 6].subtract(stars[i]).scale(s / 10.0)), Vec3.ZERO, 0x5A96FF);
                }
                feel(p, 1f, 0.3f, 0x78E6FF);
            }
            case VOID -> {
                burst(ModRegistry.VOID, p, 35, 0.3, 0xAA46FF);
                ring(ModRegistry.RUNE, p, 0.4, 16, 0.2, 0, 0xE6AAFF);
            }
        }
    }

    private static void feel(Vec3 at, float power, float flashPower, int color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float near = (float) Math.max(0, 1 - mc.player.position().distanceTo(at) / 24);
        float scale = mc.options.screenEffectScale().get().floatValue() * near;
        shake = Math.max(shake, power * scale);
        if (flashPower * scale > flash) { flash = flashPower * scale; flashColor = color; }
    }

    private static Vec3 rand(double s) {
        return new Vec3((RAND.nextDouble() - 0.5) * 2 * s, (RAND.nextDouble() - 0.5) * 2 * s, (RAND.nextDouble() - 0.5) * 2 * s);
    }

    private static void burst(RegistryObject<SimpleParticleType> type, Vec3 p, int n, double speed, int color) {
        for (int i = 0; i < n; i++) add(type, p, rand(speed), color);
    }

    private static void ring(RegistryObject<SimpleParticleType> type, Vec3 c, double r, int n, double out, double up, int color) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, x = Math.cos(a), z = Math.sin(a);
            add(type, c.add(x * r, 0, z * r), new Vec3(x * out, up, z * out), color);
        }
    }

    private static void add(RegistryObject<SimpleParticleType> type, Vec3 p, Vec3 v, int color) {
        Particle particle = Minecraft.getInstance().particleEngine.createParticle(type.get(), p.x, p.y, p.z, v.x, v.y, v.z);
        if (particle != null) particle.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
    }
}
