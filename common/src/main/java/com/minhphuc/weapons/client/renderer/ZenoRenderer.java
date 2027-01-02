package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.ZenoModel;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Renderer 3D cho Toàn Vương Zeno kèm hiệu ứng Xuất hiện (cầu sáng + tia sáng),
 * Hủy Diệt Tất Cả (phát sáng 2 tay + cầu sáng khổng lồ) và Rời đi (cột sáng 3D bay lên trời).
 */
public class ZenoRenderer extends MobRenderer<ZenoEntity, ZenoModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/zeno.png");

    public ZenoRenderer(EntityRendererProvider.Context context) {
        super(context, new ZenoModel(context.bakeLayer(ZenoModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ZenoEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(ZenoEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int anim = entity.getAnimState();
        float animTick = entity.getAnimTick() + partialTicks;

        if (anim == ZenoEntity.ANIM_ARRIVAL) {
            float fade = 1.0F - Mth.clamp(animTick / 30.0F, 0.0F, 1.0F);
            renderArrivalBurst(poseStack, buffer, animTick, fade);
        } else if (anim == ZenoEntity.ANIM_UNIVERSE_ERASE) {
            renderUniverseEraseGlow(poseStack, buffer, animTick);
        } else if (anim == ZenoEntity.ANIM_DEPARTURE) {
            renderDeparturePillar(poseStack, buffer, animTick);
        } else {
            renderMoodAura(poseStack, entity, partialTicks);
        }

        if (anim == ZenoEntity.ANIM_DEPARTURE && animTick > 20.0F) {
            // Hóa thành cột sáng hoàn toàn khi bay lên trời
            return;
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer,
                anim != ZenoEntity.ANIM_NONE ? LightTexture.FULL_BRIGHT : packedLight);
    }

    private void renderMoodAura(PoseStack poseStack, ZenoEntity entity, float partialTicks) {
        var mood = entity.getMood();
        float t = entity.tickCount + partialTicks;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            float pulse = 0.62F + 0.08F * Mth.sin(t * 0.14F);
            int alpha = mood == com.minhphuc.weapons.content.zeno.ZenoMood.ANGRY ? 130 : 75;
            drawPlasmaRing(mesh, mat, 0.12F, pulse, 0.35F, 14, mood.r, mood.g, mood.b, alpha);
            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private void renderArrivalBurst(PoseStack poseStack, MultiBufferSource buffer, float tick, float fade) {
        // Quả cầu chói sáng trắng-xanh + 10 tia sáng dài tỏa tròn chuẩn nguyên tác (khi Nút Triệu Hồi gọi tới)
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        poseStack.translate(0.0D, 0.85D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(tick * 3.5F));
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();

            // Quả cầu lõi chói sáng trắng-xanh ở tâm
            float sphereR = 0.85F * (0.45F + 0.55F * fade);
            int coreAlpha = Math.clamp(Math.round(245 * fade), 0, 255);
            int rings = 10;
            int segs = 16;
            for (int r = 0; r < rings; r++) {
                double t1 = Math.PI * r / rings;
                double t2 = Math.PI * (r + 1) / rings;
                for (int s = 0; s < segs; s++) {
                    double p1 = Math.PI * 2.0 * s / segs;
                    double p2 = Math.PI * 2.0 * (s + 1) / segs;
                    mesh.addVertex(mat, (float) (sphereR * Math.sin(t1) * Math.cos(p1)), (float) (sphereR * Math.cos(t1)), (float) (sphereR * Math.sin(t1) * Math.sin(p1))).setColor(235, 252, 255, coreAlpha);
                    mesh.addVertex(mat, (float) (sphereR * Math.sin(t1) * Math.cos(p2)), (float) (sphereR * Math.cos(t1)), (float) (sphereR * Math.sin(t1) * Math.sin(p2))).setColor(235, 252, 255, coreAlpha);
                    mesh.addVertex(mat, (float) (sphereR * Math.sin(t2) * Math.cos(p2)), (float) (sphereR * Math.cos(t2)), (float) (sphereR * Math.sin(t2) * Math.sin(p2))).setColor(235, 252, 255, coreAlpha);
                    mesh.addVertex(mat, (float) (sphereR * Math.sin(t2) * Math.cos(p1)), (float) (sphereR * Math.cos(t2)), (float) (sphereR * Math.sin(t2) * Math.sin(p1))).setColor(235, 252, 255, coreAlpha);
                }
            }
            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }

        // 10 tia sáng dài tỏa ra xung quanh
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.85D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(tick * 4.5F));
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        int rayAlpha = Math.clamp(Math.round(235 * fade), 0, 255);
        float len = 5.5F * (0.35F + 0.65F * fade);
        for (int i = 0; i < 10; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 36.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees((i % 2 == 0 ? 18.0F : -18.0F)));
            drawBeamQuad(poseStack, vc, 0.18F * fade, len, 210, 248, 255, rayAlpha);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void renderUniverseEraseGlow(PoseStack poseStack, MultiBufferSource buffer, float tick) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.95D, 0.0D);
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        float progress = Mth.clamp(tick / 65.0F, 0.0F, 1.0F);
        float size = 0.4F + progress * 4.5F;
        int alpha = (int) (120 + 135 * progress);
        for (int i = 0; i < 6; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(tick * 5.0F + i * 30.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(i * 40.0F));
            drawBeamQuad(poseStack, vc, size * 0.35F, size * 1.8F, 140, 235, 255, alpha);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void renderDeparturePillar(PoseStack poseStack, MultiBufferSource buffer, float tick) {
        // Cột sáng Plasma 3D nhiều lớp (lõi trắng rực + vỏ plasma vàng-xanh + vòng xoáy năng lượng)
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();

            float height = 38.0F + tick * 1.4F;
            float pulse = 1.0F + 0.14F * Mth.sin(tick * 0.45F);
            int segs = 14;

            // Lõi trắng rực (Inner Core)
            drawPlasmaCylinder(mesh, mat, 0.28F * pulse, 0.22F * pulse, height, segs, 255, 255, 255, 235);
            // Vỏ Plasma vàng kim (Middle Golden Plasma)
            drawPlasmaCylinder(mesh, mat, 0.62F * pulse, 0.48F * pulse, height, segs, 255, 225, 110, 175);
            // Vỏ Plasma xanh ngọc (Outer Cyan Halo)
            drawPlasmaCylinder(mesh, mat, 1.05F * pulse, 0.85F * pulse, height, segs, 95, 235, 255, 110);

            // Các vòng năng lượng xoáy bay dọc theo cột plasma
            for (int ring = 0; ring < 4; ring++) {
                float ry = ((tick * 0.45F + ring * 2.2F) % 10.0F);
                float rr = 0.9F + ring * 0.25F;
                drawPlasmaRing(mesh, mat, ry, rr, 0.28F, segs, 255, 240, 150, 190);
            }

            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void drawPlasmaCylinder(com.mojang.blaze3d.vertex.BufferBuilder mesh, Matrix4f mat,
                                           float rBottom, float rTop, float height, int segs,
                                           int cr, int cg, int cb, int ca) {
        for (int i = 0; i < segs; i++) {
            double a1 = (2.0 * Math.PI * i) / segs;
            double a2 = (2.0 * Math.PI * (i + 1)) / segs;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

            mesh.addVertex(mat, rBottom * c1, -0.2F, rBottom * s1).setColor(cr, cg, cb, ca);
            mesh.addVertex(mat, rBottom * c2, -0.2F, rBottom * s2).setColor(cr, cg, cb, ca);
            mesh.addVertex(mat, rTop * c2, height, rTop * s2).setColor(cr, cg, cb, 0);
            mesh.addVertex(mat, rTop * c1, height, rTop * s1).setColor(cr, cg, cb, 0);
        }
    }

    private static void drawPlasmaRing(com.mojang.blaze3d.vertex.BufferBuilder mesh, Matrix4f mat,
                                       float y, float r, float bandH, int segs,
                                       int cr, int cg, int cb, int ca) {
        for (int i = 0; i < segs; i++) {
            double a1 = (2.0 * Math.PI * i) / segs;
            double a2 = (2.0 * Math.PI * (i + 1)) / segs;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

            mesh.addVertex(mat, r * c1, y, r * s1).setColor(cr, cg, cb, ca);
            mesh.addVertex(mat, r * c2, y, r * s2).setColor(cr, cg, cb, ca);
            mesh.addVertex(mat, r * c2, y + bandH, r * s2).setColor(cr, cg, cb, 0);
            mesh.addVertex(mat, r * c1, y + bandH, r * s1).setColor(cr, cg, cb, 0);
        }
    }

    private static void drawBeamQuad(PoseStack poseStack, VertexConsumer vc, float halfW, float height, int r, int g, int b, int a) {
        Matrix4f mat = poseStack.last().pose();
        vc.addVertex(mat, -halfW, 0.0F, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW, 0.0F, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW * 0.4F, height, 0.0F).setColor(r, g, b, 0);
        vc.addVertex(mat, -halfW * 0.4F, height, 0.0F).setColor(r, g, b, 0);
    }
}
