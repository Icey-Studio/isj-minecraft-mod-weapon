package com.minhphuc.weapons.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * RENDER THỰC THỂ RẮN CÓ TEXTURE THẬT CHO ĐÀN BIWA NAKIME & VÔ HẠN THÀNH
 * - Dùng defaultBlendFunc() + depthMask(true) + texture block thật (shoji_wall, castle_dark_pillar, tatami_mat)
 *   để các Cửa Shoji, Tường Ép Nát và Cột Gỗ nhìn đặc, sắc nét như block thật trong Minecraft.
 */
public final class ClientNakimeShojiRenderer {

    private static final ResourceLocation SHOJI_TEX = ResourceLocation.fromNamespaceAndPath("weapons", "textures/block/shoji_wall.png");
    private static final ResourceLocation PILLAR_TEX = ResourceLocation.fromNamespaceAndPath("weapons", "textures/block/castle_dark_pillar.png");

    private ClientNakimeShojiRenderer() {}

    public static void render(PoseStack matrices, Vec3 camPos, ClientCinematicSkillRenderer.ActiveSkillInstance skill, float age) {
        float t = Mth.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        if (t <= 0.0f || t >= 1.0f) return;

        Vec3 pos = skill.center();
        matrices.pushPose();
        matrices.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);

        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        float power = skill.powerMultiplier();
        Matrix4f mat = matrices.last().pose();

        try {
            // 1) Pass Cửa Shoji Rắn (shoji_wall.png)
            RenderSystem.setShaderTexture(0, SHOJI_TEX);
            var shojiMesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            if (power < 0.0f) {
                int doors = 8;
                for (int i = 0; i < doors; i++) {
                    double ang = i * (Math.PI * 2.0 / doors) + age * 0.02;
                    double dist = 10.0 + (i % 3) * 5.0;
                    double dy = Math.sin(age * 0.04 + i * 1.3) * 3.5;
                    Vec3 c = new Vec3(Math.cos(ang) * dist, dy, Math.sin(ang) * dist);
                    addSolidBoxOriented(shojiMesh, mat, c, (float) (ang + age * 0.03), 1.6f, 2.8f, 0.14f);
                }
            } else if (power >= 2.0f) {
                float dropY = (1.0f - Math.min(1.0f, t * 2.2f)) * 18.0f;
                for (int i = 0; i < 6; i++) {
                    double a = i * (Math.PI / 3.0) + 0.3;
                    Vec3 p = new Vec3(Math.cos(a) * 6.5, dropY + 3.0, Math.sin(a) * 6.5);
                    addSolidBoxOriented(shojiMesh, mat, p, (float) a, 1.8f, 3.2f, 0.18f);
                }
            } else {
                int count = 4;
                float spread = Math.max(0.9f, (1.0f - t) * 4.5f) * power;
                for (int i = 0; i < count; i++) {
                    double a = i * (Math.PI * 0.5) + age * 0.06;
                    Vec3 dc = new Vec3(Math.cos(a) * spread, 1.6, Math.sin(a) * spread);
                    addSolidBoxOriented(shojiMesh, mat, dc, (float) a, 1.4f, 2.6f, 0.18f);
                }
            }

            var builtShoji = shojiMesh.build();
            if (builtShoji != null) {
                BufferUploader.drawWithShader(builtShoji);
            }

            // 2) Pass Cột Gỗ Sẫm Rắn (castle_dark_pillar.png) cho Tuyệt Kỹ Vô Hạn Sụp Đổ & Khung Cửa
            if (power >= 2.0f) {
                RenderSystem.setShaderTexture(0, PILLAR_TEX);
                var pillarMesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                float dropY = (1.0f - Math.min(1.0f, t * 2.2f)) * 18.0f;
                for (int i = 0; i < 6; i++) {
                    double a = i * (Math.PI / 3.0) + 0.3;
                    Vec3 p = new Vec3(Math.cos(a) * 6.5, dropY + 5.0, Math.sin(a) * 6.5);
                    addSolidBoxOriented(pillarMesh, mat, p, (float) a, 0.55f, 5.0f, 0.55f);
                }
                var builtPillar = pillarMesh.build();
                if (builtPillar != null) {
                    BufferUploader.drawWithShader(builtPillar);
                }
            }
        } finally {
            matrices.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void addSolidBoxOriented(VertexConsumer v, Matrix4f m, Vec3 center, float yaw, float hw, float hh, float hd) {
        Vec3 r = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)).scale(hw);
        Vec3 f = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).scale(hd);
        Vec3 u = new Vec3(0, hh, 0);

        Vec3 fbl = center.subtract(r).subtract(u).add(f);
        Vec3 fbr = center.add(r).subtract(u).add(f);
        Vec3 ftr = center.add(r).add(u).add(f);
        Vec3 ftl = center.subtract(r).add(u).add(f);

        Vec3 bbl = center.subtract(r).subtract(u).subtract(f);
        Vec3 bbr = center.add(r).subtract(u).subtract(f);
        Vec3 btr = center.add(r).add(u).subtract(f);
        Vec3 btl = center.subtract(r).add(u).subtract(f);

        quad(v, m, fbl, fbr, ftr, ftl, 255, 255, 255); // Front
        quad(v, m, bbr, bbl, btl, btr, 230, 230, 230); // Back
        quad(v, m, bbl, fbl, ftl, btl, 210, 210, 210); // Left
        quad(v, m, fbr, bbr, btr, ftr, 210, 210, 210); // Right
        quad(v, m, ftl, ftr, btr, btl, 245, 245, 245); // Top
        quad(v, m, bbl, bbr, fbr, fbl, 180, 180, 180); // Bottom
    }

    private static void quad(VertexConsumer v, Matrix4f m, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int r, int g, int b) {
        v.addVertex(m, (float) p1.x, (float) p1.y, (float) p1.z).setUv(0.0f, 1.0f).setColor(r, g, b, 255);
        v.addVertex(m, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1.0f, 1.0f).setColor(r, g, b, 255);
        v.addVertex(m, (float) p3.x, (float) p3.y, (float) p3.z).setUv(1.0f, 0.0f).setColor(r, g, b, 255);
        v.addVertex(m, (float) p4.x, (float) p4.y, (float) p4.z).setUv(0.0f, 0.0f).setColor(r, g, b, 255);
    }
}
