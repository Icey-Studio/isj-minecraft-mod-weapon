package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientDbsTravelHandler;
import com.minhphuc.weapons.content.dbs.DragonBallDimensionManager;
import com.mojang.blaze3d.systems.RenderSystem;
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
 * Render Cột Sáng Plasma 3D xoắn ốc bao quanh camera + các hành tinh & 12 quả cầu Vũ Trụ
 * trong 4 chặng du hành không gian; và render các hành tinh vũ trụ trên bầu trời Cung Điện Zeno / Hành Tinh Beerus.
 */
public final class ClientDbsTravelRenderer {

    private ClientDbsTravelRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camPos = camera.getPosition();

        // 1. Render các hành tinh & quả cầu vũ trụ lơ lửng trên bầu trời 2 chiều không gian DBS
        if (DragonBallDimensionManager.isDbsDimension(mc.level) && !ClientDbsTravelHandler.isActive()) {
            renderAmbientCosmicPlanets(poseStack, camPos, mc.level.getGameTime() + partialTicks,
                    DragonBallDimensionManager.isZenoPalace(mc.level));
        }

        // 2. Render 4 chặng bay trong Cột Sáng Plasma 3D
        if (!ClientDbsTravelHandler.isActive()) return;
        float p = ClientDbsTravelHandler.getProgress();
        boolean zeno = ClientDbsTravelHandler.isZenoStyle();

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

            // Ống cột Plasma 3D xoắn ốc bao quanh người chơi đang bay xuyên vũ trụ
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

            // Chặng 2 & 3: Các hành tinh & 12 quả cầu Vũ Trụ lướt ngang qua khi bay
            if (p >= 0.22F && p <= 0.85F) {
                float local = (p - 0.22F) / 0.63F;
                for (int k = 0; k < 6; k++) {
                    double ang = k * 1.05D + local * 2.5D;
                    float px = (float) (Math.cos(ang) * 28.0D);
                    float pz = (float) (Math.sin(ang) * 28.0D);
                    float py = 35.0F - ((local * 90.0F + k * 18.0F) % 80.0F);
                    drawPlanetBox(mesh, mat, px, py, pz, 3.2F + (k % 3) * 1.4F,
                            (k % 2 == 0) ? 100 : 230, (k % 3 == 0) ? 210 : 140, 255, 195);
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

    private static void renderAmbientCosmicPlanets(PoseStack poseStack, Vec3 camPos, float time, boolean isZenoPalace) {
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
            int count = isZenoPalace ? 12 : 6; // 12 quả cầu vũ trụ ở Cung Điện Toàn Vương
            for (int i = 0; i < count; i++) {
                double ang = (2.0 * Math.PI * i) / count + time * 0.0008D;
                float dist = isZenoPalace ? 130.0F : 110.0F;
                float px = (float) (Math.cos(ang) * dist);
                float pz = (float) (Math.sin(ang) * dist);
                float py = 45.0F + Mth.sin(i * 1.7F) * 25.0F;
                int r = (i % 3 == 0) ? 90 : (i % 3 == 1 ? 210 : 120);
                int g = (i % 3 == 0) ? 215 : (i % 3 == 1 ? 120 : 235);
                int b = 255;
                drawPlanetBox(mesh, mat, px, py, pz, isZenoPalace ? 7.5F : 6.0F, r, g, b, 210);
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

    private static void drawPlanetBox(com.mojang.blaze3d.vertex.BufferBuilder mesh, Matrix4f mat,
                                      float cx, float cy, float cz, float r, int cr, int cg, int cb, int ca) {
        mesh.addVertex(mat, cx - r, cy - r, cz + r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx + r, cy - r, cz + r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx + r, cy + r, cz + r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx - r, cy + r, cz + r).setColor(cr, cg, cb, ca);

        mesh.addVertex(mat, cx + r, cy - r, cz - r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx - r, cy - r, cz - r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx - r, cy + r, cz - r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx + r, cy + r, cz - r).setColor(cr, cg, cb, ca);

        mesh.addVertex(mat, cx - r, cy + r, cz + r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx + r, cy + r, cz + r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx + r, cy + r, cz - r).setColor(cr, cg, cb, ca);
        mesh.addVertex(mat, cx - r, cy + r, cz - r).setColor(cr, cg, cb, ca);
    }
}
