package com.constelarium.client;

import com.constelarium.Constelarium;
import com.constelarium.entity.StarBolt;
import com.constelarium.entity.VoidHerald;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class Renderers {
    public static final ModelLayerLocation HERALD = new ModelLayerLocation(Constelarium.id("void_herald"), "main");

    /** Billboard emissivo pulsante. */
    public static class Bolt extends EntityRenderer<StarBolt> {
        public Bolt(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public ResourceLocation getTextureLocation(StarBolt e) {
            return Constelarium.id("textures/entity/" + switch (e.kind()) {
                case StarBolt.METEOR -> "meteor";
                case StarBolt.VOID -> "void_bolt";
                default -> "star_bolt";
            } + ".png");
        }

        @Override
        public void render(StarBolt e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0, 0.2, 0);
            float size = (e.kind() == StarBolt.METEOR ? 2.4f : 0.9f) * (1 + 0.12f * (float) Math.sin((e.tickCount + pt) * 1.3));
            pose.scale(size, size, size);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + pt) * 18));
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(e)));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            float[][] quad = {{-0.5f, -0.5f, 0, 1}, {0.5f, -0.5f, 1, 1}, {0.5f, 0.5f, 1, 0}, {-0.5f, 0.5f, 0, 0}};
            // frente e verso, para não depender do culling
            for (int face = 0; face < 2; face++) {
                for (int i = 0; i < 4; i++) {
                    float[] v = quad[face == 0 ? i : 3 - i];
                    vc.vertex(m, v[0], v[1], 0).color(255, 255, 255, 255).uv(v[2], v[3]).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(0xF000F0).normal(n, 0, 1, 0).endVertex();
                }
            }
            pose.popPose();
        }
    }

    /** Núcleo com olho e seis estilhaços orbitando. */
    public static class HeraldModel extends HierarchicalModel<VoidHerald> {
        private final ModelPart root, core, orbit;

        HeraldModel(ModelPart root) {
            this.root = root;
            core = root.getChild("core");
            orbit = root.getChild("orbit");
        }

        public static LayerDefinition layer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition core = root.addOrReplaceChild("core",
                    CubeListBuilder.create().texOffs(0, 0).addBox(-6, -6, -6, 12, 12, 12), PartPose.offset(0, 4, 0));
            core.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(52, 0).addBox(-2, -2, -7, 4, 4, 1), PartPose.ZERO);
            core.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 24).addBox(-3, -12, -3, 6, 6, 6),
                    PartPose.rotation(0, 0.785f, 0));
            PartDefinition orbit = root.addOrReplaceChild("orbit", CubeListBuilder.create(), PartPose.offset(0, 4, 0));
            for (int i = 0; i < 6; i++) {
                float a = (float) (i * Math.PI / 3);
                orbit.addOrReplaceChild("shard" + i, CubeListBuilder.create().texOffs(0, 36).addBox(-1.5f, -5, -1.5f, 3, 10, 3),
                        PartPose.offsetAndRotation((float) Math.cos(a) * 13, i % 2 == 0 ? -2 : 4, (float) Math.sin(a) * 13, 0.3f, 0, 0.3f));
            }
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override public ModelPart root() { return root; }

        @Override
        public void setupAnim(VoidHerald e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
            orbit.yRot = age * (e.enraged() ? 0.22f : 0.08f);
            core.y = 4 + (float) Math.sin(age * 0.1f) * 2;
            core.xRot = headPitch * ((float) Math.PI / 180);
        }
    }

    public static class Herald extends MobRenderer<VoidHerald, HeraldModel> {
        public Herald(EntityRendererProvider.Context ctx) { super(ctx, new HeraldModel(ctx.bakeLayer(HERALD)), 0.8f); }

        @Override public ResourceLocation getTextureLocation(VoidHerald e) { return Constelarium.id("textures/entity/void_herald.png"); }

        @Override protected int getBlockLightLevel(VoidHerald e, net.minecraft.core.BlockPos pos) { return 12; }

        @Override protected void scale(VoidHerald e, PoseStack pose, float pt) { pose.scale(1.5f, 1.5f, 1.5f); }
    }
}
