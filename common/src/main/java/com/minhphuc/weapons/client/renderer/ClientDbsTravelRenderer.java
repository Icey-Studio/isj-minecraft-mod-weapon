package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientDbsTravelHandler;
import com.minhphuc.weapons.content.dbs.DragonBallDimensionManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Render bầu trời tinh vân & 12 quả cầu Vũ Trụ tròn trịa có đổ bóng tại Cung Điện Zeno,
 * 7 Ngọc Rồng Siêu Cấp khổng lồ trên trời Hành Tinh Beerus, và Cột Sáng Plasma 3D 4 chặng du hành.
 */
public final class ClientDbsTravelRenderer {

    private ClientDbsTravelRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camPos = camera.getPosition();

        // 1. Render vòm sao vũ trụ tinh vân + các quả cầu hành tinh 3D tròn trịa tại 2 chiều không gian DBS
        if (DragonBallDimensionManager.isDbsDimension(mc.level) && !ClientDbsTravelHandler.isActive()) {
            boolean isZenoPalace = DragonBallDimensionManager.isZenoPalace(mc.level);
            ClientOrbitalSpaceRenderer.renderAmbientSpaceSky(poseStack, camera, partialTicks, isZenoPalace);
            renderAmbientCosmicPlanets(poseStack, mc.level.getGameTime() + partialTicks, isZenoPalace);
        }

        // 2. Render 4 chặng bay trong Cột Sáng Plasma 3D
        if (!ClientDbsTravelHandler.isActive()) return;
        float p = ClientDbsTravelHandler.getProgress();
        boolean zeno = ClientDbsTravelHandler.isZenoStyle();

        ClientOrbitalSpaceRenderer.renderAmbientSpaceSky(poseStack, camera, partialTicks, zeno);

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

            int segs = 16;
            float rTube = 2.6F;
            float len = 55.0F;
            int cr = zeno ? 255 : 190;
            int cg = zeno ? 230 : 95;
            int cb = zeno ? 110 : 255;

            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs + p * 12.0;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs + p * 12.0;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

                mesh.addVertex(mat, rTube * c1, -18.0F, rTube * s1).setColor(cr, cg, cb, 155);
                mesh.addVertex(mat, rTube * c2, -18.0F, rTube * s2).setColor(cr, cg, cb, 155);
                mesh.addVertex(mat, rTube * c2, len, rTube * s2).setColor(95, 235, 255, 0);
                mesh.addVertex(mat, rTube * c1, len, rTube * s1).setColor(95, 235, 255, 0);
            }

            if (p >= 0.22F && p <= 0.85F) {
                float local = (p - 0.22F) / 0.63F;
                for (int k = 0; k < 6; k++) {
                    double ang = k * 1.05D + local * 2.5D;
                    float px = (float) (Math.cos(ang) * 32.0D);
                    float pz = (float) (Math.sin(ang) * 32.0D);
                    float py = 35.0F - ((local * 90.0F + k * 18.0F) % 80.0F);
                    drawShadedSphere(mesh, mat, px, py, pz, 4.2F + (k % 3) * 1.6F,
                            (k % 2 == 0) ? 95 : 220, (k % 3 == 0) ? 215 : 130, 255, 235);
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
    }

    private static void renderAmbientCosmicPlanets(PoseStack poseStack, float time, boolean isZenoPalace) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();

            int count = isZenoPalace ? 12 : 7;
            for (int i = 0; i < count; i++) {
                double ang = (2.0 * Math.PI * i) / count + time * 0.0004D;
                float dist = isZenoPalace ? 165.0F : 120.0F;
                float px = (float) (Math.cos(ang) * dist);
                float pz = (float) (Math.sin(ang) * dist);
                float py = (isZenoPalace ? 55.0F : 48.0F) + Mth.sin(i * 1.6F) * 24.0F;

                if (isZenoPalace) {
                    // 12 Quả Cầu Vũ Trụ đa sắc có đổ bóng chân thực
                    int r = (i % 3 == 0) ? 85 : (i % 3 == 1 ? 215 : 115);
                    int g = (i % 3 == 0) ? 215 : (i % 3 == 1 ? 125 : 240);
                    int b = 255;
                    drawShadedSphere(mesh, mat, px, py, pz, 11.0F + (i % 3) * 3.5F, r, g, b, 240);
                } else {
                    // 7 Ngọc Rồng Siêu Cấp vàng rực khổng lồ lơ lửng trên trời Hành Tinh Beerus
                    drawShadedSphere(mesh, mat, px, py, pz, 8.5F, 255, 200, 35, 245);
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
            RenderSystem.disableBlend();
        }
    }

    private static void drawShadedSphere(BufferBuilder mesh, Matrix4f mat,
                                         float cx, float cy, float cz, float radius,
                                         int baseR, int baseG, int baseB, int alpha) {
        int rings = 10;
        int segs = 16;
        for (int r = 0; r < rings; r++) {
            double t1 = Math.PI * r / rings;
            double t2 = Math.PI * (r + 1) / rings;
            double sinT1 = Math.sin(t1), cosT1 = Math.cos(t1);
            double sinT2 = Math.sin(t2), cosT2 = Math.cos(t2);

            for (int s = 0; s < segs; s++) {
                double p1 = Math.PI * 2.0 * s / segs;
                double p2 = Math.PI * 2.0 * (s + 1) / segs;

                float x1 = (float) (sinT1 * Math.cos(p1)), y1 = (float) cosT1, z1 = (float) (sinT1 * Math.sin(p1));
                float x2 = (float) (sinT1 * Math.cos(p2)), z2 = (float) (sinT1 * Math.sin(p2));
                float x3 = (float) (sinT2 * Math.cos(p2)), y3 = (float) cosT2, z3 = (float) (sinT2 * Math.sin(p2));
                float x4 = (float) (sinT2 * Math.cos(p1)), z4 = (float) (sinT2 * Math.sin(p1));

                // Tạo chiều sâu ánh sáng mặt trời chiếu chếch (0.5, 0.7, -0.5)
                float shade = Mth.clamp(0.42F + 0.58F * (x1 * 0.5F + y1 * 0.7F - z1 * 0.5F), 0.25F, 1.0F);
                int cr = Math.min(255, (int) (baseR * shade));
                int cg = Math.min(255, (int) (baseG * shade));
                int cb = Math.min(255, (int) (baseB * shade));

                mesh.addVertex(mat, cx + radius * x1, cy + radius * y1, cz + radius * z1).setColor(cr, cg, cb, alpha);
                mesh.addVertex(mat, cx + radius * x2, cy + radius * y1, cz + radius * z2).setColor(cr, cg, cb, alpha);
                mesh.addVertex(mat, cx + radius * x3, cy + radius * y3, cz + radius * z3).setColor(cr, cg, cb, alpha);
                mesh.addVertex(mat, cx + radius * x4, cy + radius * y3, cz + radius * z4).setColor(cr, cg, cb, alpha);
            }
        }
    }
}
