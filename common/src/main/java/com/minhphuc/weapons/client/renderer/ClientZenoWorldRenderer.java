package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientZenoHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.Map;

/**
 * Render hiệu ứng sọc dọc/gạch sẹt xóa sổ siêu nhanh trên thực thể,
 * cầu sáng lan rộng ở Cảnh 1-2, Trái Đất 3D siêu thực ở Cảnh 3,
 * và lớp lóe trắng + chữ "XÓA SỔ" trên màn hình HUD.
 */
public final class ClientZenoWorldRenderer {

    private ClientZenoWorldRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = camera.getPosition();

        // 1. Sọc dọc & gạch sẹt trắng-xanh xóa sổ thực thể siêu nhanh (~0.5s)
        if (!ClientZenoHandler.getErasingEntities().isEmpty()) {
            MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
            VertexConsumer vc = buffer.getBuffer(RenderType.lightning());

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

                float h = entity.getBbHeight() * (1.35F + progress * 3.2F);
                float w = Math.max(0.35F, entity.getBbWidth() * 0.72F);
                int alpha = (int) (255 * (1.0F - Math.max(0.0F, (progress - 0.6F) / 0.4F)));

                // 24 sọc dọc dày đặc xoáy tan biến
                for (int i = 0; i < 24; i++) {
                    double ang = (2.0 * Math.PI * i) / 24.0 + progress * 6.0;
                    float ox = (float) (Math.cos(ang) * w * (1.0F - progress * 0.55F));
                    float oz = (float) (Math.sin(ang) * w * (1.0F - progress * 0.55F));
                    drawStreak(poseStack, vc, ox, 0.0F, oz, 0.038F, h, 200, 248, 255, alpha);
                }

                // Các vệt gạch ngang sẹt sáng cắt ngang thân thể
                for (int j = 0; j < 6; j++) {
                    float sy = (entity.getBbHeight() * ((j + 0.5F) / 6.0F)) + Mth.sin(progress * 18.0F + j) * 0.12F;
                    float sw = w * (1.3F + progress * 1.1F);
                    drawHorizontalSlice(poseStack, vc, sy, sw, 0.04F, 230, 252, 255, alpha);
                }
                poseStack.popPose();
            }
            buffer.endBatch(RenderType.lightning());
        }

        // 2. Cảnh 1 & 2 của Hủy Diệt Vũ Trụ: Cầu sáng tròn trắng-xanh phình to từ người thi triển
        if (ClientZenoHandler.isUniverseCinematicActive() && !ClientZenoHandler.isOrbitalPhase()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            if (sec >= 1.2F && sec < 3.5F) {
                float t = Mth.clamp((sec - 1.2F) / 2.3F, 0.0F, 1.0F);
                Vec3 origin = ClientZenoHandler.getUniverseOrigin();
                renderExpandingSphere(poseStack, camPos, origin.add(0.0, 1.2 + t * 2.5, 0.0), 0.6F + t * t * 38.0F, Math.min(240, (int) (130 + 110 * t)));
            }
        }

        // 3. Cảnh 3: Quỹ đạo Không gian + Trái Đất 3D siêu thực bị ánh sáng Xóa Sổ từ tâm nuốt chửng
        if (ClientZenoHandler.isOrbitalPhase()) {
            ClientOrbitalSpaceRenderer.renderZenoUniverseErase(
                    poseStack, camera, partialTicks,
                    ClientZenoHandler.getUniverseOrigin(),
                    ClientZenoHandler.getOrbitalProgress()
            );
        }
    }

    public static void renderHudOverlay(GuiGraphics graphics) {
        float flash = ClientZenoHandler.getPlayerEraseFlashAlpha();
        boolean showEraseTitle = false;

        if (ClientZenoHandler.isUniverseCinematicActive()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            if (sec >= 2.8F && sec < 3.5F) {
                // Chuyển cảnh sáng lóa từ Cảnh 2 -> Cảnh 3 quỹ đạo
                flash = Math.max(flash, Mth.clamp((sec - 2.8F) / 0.7F, 0.0F, 1.0F));
            } else if (sec >= 3.5F && sec < 4.1F) {
                // Hạ sáng nhanh để lộ Trái Đất 3D ngoài vũ trụ
                flash = Math.max(flash, Mth.clamp(1.0F - (sec - 3.5F) / 0.6F, 0.0F, 1.0F));
            } else if (sec >= 5.1F) {
                // Bùng nổ ánh sáng trắng-xanh nuốt chửng toàn màn hình từ tâm Trái Đất
                float f = sec <= 5.9F
                        ? Mth.clamp((sec - 5.1F) / 0.8F, 0.0F, 1.0F)
                        : Mth.clamp(1.0F - (sec - 5.9F) / 0.6F, 0.0F, 1.0F);
                flash = Math.max(flash, f);
                showEraseTitle = sec >= 4.2F && sec <= 6.2F;
            }
        }

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        if (flash > 0.01F) {
            int a = Math.min(255, (int) (flash * 255));
            int argb = (a << 24) | 0xE8FAFF;
            RenderSystem.enableBlend();
            graphics.fill(0, 0, w, h, argb);
            RenderSystem.disableBlend();
        }
        if (showEraseTitle) {
            var font = Minecraft.getInstance().font;
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2.0F, h / 2.0F - 12.0F, 0.0F);
            graphics.pose().scale(2.5F, 2.5F, 1.0F);
            graphics.drawCenteredString(font, "§b§lXÓA SỔ", 0, 0, 0xFF0B2545);
            graphics.pose().popPose();
        }
    }

    private static void renderExpandingSphere(PoseStack poseStack, Vec3 camPos, Vec3 center, float radius, int alpha) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            int rings = 14;
            int segs = 24;
            for (int r = 0; r < rings; r++) {
                double t1 = Math.PI * r / rings;
                double t2 = Math.PI * (r + 1) / rings;
                for (int s = 0; s < segs; s++) {
                    double p1 = Math.PI * 2.0 * s / segs;
                    double p2 = Math.PI * 2.0 * (s + 1) / segs;
                    mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p1)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p1))).setColor(180, 242, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p2)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p2))).setColor(180, 242, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p2)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p2))).setColor(180, 242, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p1)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p1))).setColor(180, 242, 255, alpha);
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

    private static void drawStreak(PoseStack poseStack, VertexConsumer vc, float x, float y, float z,
                                   float halfW, float height, int r, int g, int b, int a) {
        Matrix4f mat = poseStack.last().pose();
        vc.addVertex(mat, x - halfW, y, z).setColor(r, g, b, a);
        vc.addVertex(mat, x + halfW, y, z).setColor(r, g, b, a);
        vc.addVertex(mat, x + halfW, y + height, z).setColor(255, 255, 255, 0);
        vc.addVertex(mat, x - halfW, y + height, z).setColor(255, 255, 255, 0);
    }

    private static void drawHorizontalSlice(PoseStack poseStack, VertexConsumer vc, float y, float halfW, float halfH,
                                            int r, int g, int b, int a) {
        Matrix4f mat = poseStack.last().pose();
        vc.addVertex(mat, -halfW, y - halfH, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW, y - halfH, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW, y + halfH, 0.0F).setColor(255, 255, 255, a);
        vc.addVertex(mat, -halfW, y + halfH, 0.0F).setColor(255, 255, 255, a);
    }
}
