package com.constelarium.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/** Partícula aditiva: nasce clara, ganha a cor, encolhe e some. */
public class MagicParticle extends TextureSheetParticle {
    private static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder b, TextureManager textures) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator t) {
            t.end();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
        }
    };
    private final float baseSize;
    private final boolean spin;

    MagicParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                  SpriteSet sprites, float size, boolean spin) {
        super(level, x, y, z);
        xd = vx; yd = vy; zd = vz;
        this.spin = spin;
        friction = 0.9f;
        hasPhysics = false;
        lifetime = 12 + random.nextInt(12);
        baseSize = size * (0.7f + random.nextFloat() * 0.6f);
        quadSize = baseSize;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float k = (float) age / lifetime;
        quadSize = baseSize * (1 - k * k);
        alpha = 1 - k * k * k;
        oRoll = roll;
        if (spin) roll += 0.15f;
    }

    @Override public ParticleRenderType getRenderType() { return ADDITIVE; }
    @Override protected int getLightColor(float partialTick) { return 0xF000F0; }

    public static ParticleProvider<net.minecraft.core.particles.SimpleParticleType> provider(
            SpriteSet sprites, float size, boolean spin, float r, float g, float b) {
        return (type, level, x, y, z, vx, vy, vz) -> {
            MagicParticle p = new MagicParticle(level, x, y, z, vx, vy, vz, sprites, size, spin);
            p.setColor(r, g, b);
            return p;
        };
    }
}
