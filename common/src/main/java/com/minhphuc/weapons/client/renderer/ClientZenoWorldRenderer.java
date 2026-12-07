package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientZenoHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * Render hiệu ứng sọc dọc xóa sổ trên thực thể, Trái Đất quỹ đạo khi Hủy Diệt Vũ Trụ,
 * và lớp lóe trắng màn hình trên HUD.
 */
public final class ClientZenoWorldRenderer {

    private ClientZenoWorldRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = camera.getPosition();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());

        // 1. Sọc dọc trắng-xanh xóa sổ thực thể (như bị dịch chuyển/tan biến)
        for (Map.Entry<Integer, Long> entry : ClientZenoHandler.getErasingEntities().entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            if (entity == null) continue;
            float progress = ClientZenoHandler.getEntityEraseProgress(entry.getKey());
            if (progress < 0.0F) continue;

            poseStack.pushPose();
            double ex = Mth.lerp(partialTicks, entity.xo, entity.getX()) - camPos.x;
            double ey = Mth.lerp(partialTicks, entity.yo, entity.getY()) - camPos.y;
            double ez = Mth.lerp(partialTicks, entity.zo, entity.getZ()) - camPos.z;
            poseStack.translate(ex, ey, ez);

            float h = entity.getBbHeight() * (1.2F + progress * 2.8F);
            float w = Math.max(0.35F, entity.getBbWidth() * 0.65F);
            int alpha = (int) (255 * (1.0F - Math.max(0.0F, (progress - 0.65F) / 0.35F)));

            for (int i = 0; i < 14; i++) {
                double ang = (2.0 * Math.PI * i) / 14.0 + progress * 4.0;
                float ox = (float) (Math.cos(ang) * w * (1.0F - progress * 0.4F));
                float oz = (float) (Math.sin(ang) * w * (1.0F - progress * 0.4F));
                drawStreak(poseStack, vc, ox, 0.0F, oz, 0.045F, h, 185, 245, 255, alpha);
            }
            poseStack.popPose();
        }

        // 2. Cảnh Trái Đất & Vũ Trụ bị ánh sáng xóa sổ nuốt chửng ngoài quỹ đạo
        if (ClientZenoHandler.isOrbitalPhase()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            float t = Mth.clamp((sec - 2.1F) / 2.9F, 0.0F, 1.0F);
            Vec3 center = ClientZenoHandler.getUniverseOrigin().add(0.0D, 75.0D, 0.0D);

            poseStack.pushPose();
            poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);

            // Quả cầu Trái Đất 3D thu nhỏ (khối hộp cầu nhiều lớp xanh lam + xanh lục)
            float earthScale = 1.0F - t * 0.35F;
            drawCubeSphere(poseStack, vc, 8.0F * earthScale, 45, 135, 235, (int) (220 * (1.0F - t)));
            drawCubeSphere(poseStack, vc, 8.2F * earthScale, 60, 190, 95, (int) (140 * (1.0F - t)));

            // Cầu ánh sáng xóa sổ trắng-xanh phình to nuốt chửng hành tinh
            float eraseRadius = 1.5F + t * 28.0F;
            drawCubeSphere(poseStack, vc, eraseRadius, 210, 250, 255, 210);
            poseStack.popPose();
        }

        buffer.endBatch(RenderType.lightning());
    }

    public static void renderHudOverlay(GuiGraphics graphics) {
        float flash = ClientZenoHandler.getPlayerEraseFlashAlpha();
        if (ClientZenoHandler.isUniverseCinematicActive()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            if (sec >= 3.8F) {
                float uFlash = sec <= 4.7F
                        ? Mth.clamp((sec - 3.8F) / 0.9F, 0.0F, 1.0F)
                        : Mth.clamp(1.0F - (sec - 4.7F) / 1.1F, 0.0F, 1.0F);
                flash = Math.max(flash, uFlash);
            }
        }
        if (flash > 0.01F) {
            int w = graphics.guiWidth();
            int h = graphics.guiHeight();
            int a = Math.min(255, (int) (flash * 255));
            int argb = (a << 24) | 0xE8FAFF;
            RenderSystem.enableBlend();
            graphics.fill(0, 0, w, h, argb);
            RenderSystem.disableBlend();
        }
    }

    private static void drawStreak(PoseStack poseStack, VertexConsumer vc, float x, float y, float z,
                                   float halfW, float height, int r, int g, int b, int a) {
        Matrix4f mat = poseStack.last().pose();
        vc.addVertex(mat, x - halfW, y, z).setColor(r, g, b, a);
        vc.addVertex(mat, x + halfW, y, z).setColor(r, g, b, a);
        vc.addVertex(mat, x + halfW, y + height, z).setColor(255, 255, 255, 0);
        vc.addVertex(mat, x - halfW, y + height, z).setColor(255, 255, 255, 0);
    }

    private static void drawCubeSphere(PoseStack poseStack, VertexConsumer vc, float r, int cr, int cg, int cb, int ca) {
        Matrix4f mat = poseStack.last().pose();
        // Vẽ 6 mặt khối phát sáng đại diện hành tinh / cầu sáng
        vc.addVertex(mat, -r, -r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, -r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, -r, r, r).setColor(cr, cg, cb, ca);

        vc.addVertex(mat, r, -r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, -r, -r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, -r, r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, r, -r).setColor(cr, cg, cb, ca);

        vc.addVertex(mat, -r, r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, -r, r, -r).setColor(cr, cg, cb, ca);

        vc.addVertex(mat, -r, -r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, -r, -r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, r, -r, r).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, -r, -r, r).setColor(cr, cg, cb, ca);
    }
}
