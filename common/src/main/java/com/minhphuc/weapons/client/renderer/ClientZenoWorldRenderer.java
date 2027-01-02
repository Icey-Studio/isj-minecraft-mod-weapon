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
 * Render hiệu ứng sọc dọc/gạch sẹt xóa sổ trên thực thể, 2 cầu sáng trên tay ở Cảnh 1-2,
 * Trái Đất 3D siêu thực ở Cảnh 3, Cột Plasma Zeno rời đi xuyên vũ trụ, và lóe sáng + chữ XÓA SỔ.
 */
public final class ClientZenoWorldRenderer {

    private ClientZenoWorldRenderer() {
    }

    public static void render(PoseStack poseStack, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = camera.getPosition();

        // 1. Sọc dọc & gạch sẹt trắng-xanh xóa sổ thực thể (~0.7s)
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

                float h = entity.getBbHeight() * (1.4F + progress * 3.5F);
                float w = Math.max(0.40F, entity.getBbWidth() * 0.78F);
                int alpha = (int) (255 * (1.0F - Math.max(0.0F, (progress - 0.62F) / 0.38F)));

                // 28 sọc dọc dày nét xoáy tan biến
                for (int i = 0; i < 28; i++) {
                    double ang = (2.0 * Math.PI * i) / 28.0 + progress * 6.0;
                    float ox = (float) (Math.cos(ang) * w * (1.0F - progress * 0.50F));
                    float oz = (float) (Math.sin(ang) * w * (1.0F - progress * 0.50F));
                    drawStreak(poseStack, vc, ox, 0.0F, oz, 0.055F, h, 200, 248, 255, alpha);
                }

                // 8 vệt gạch ngang sẹt sáng cắt ngang thân thể
                for (int j = 0; j < 8; j++) {
                    float sy = (entity.getBbHeight() * ((j + 0.4F) / 8.0F)) + Mth.sin(progress * 20.0F + j) * 0.14F;
                    float sw = w * (1.35F + progress * 1.2F);
                    drawHorizontalSlice(poseStack, vc, sy, sw, 0.052F, 235, 252, 255, alpha);
                }
                poseStack.popPose();
            }
            buffer.endBatch(RenderType.lightning());
        }

        // 2. Cảnh 1 & 2: Hai cầu sáng trên tay người thi triển -> hợp nhất thành cầu sáng khổng lồ
        if (ClientZenoHandler.isUniverseCinematicActive() && !ClientZenoHandler.isOrbitalPhase()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            Vec3 center = ClientZenoHandler.getLiveCasterCenter(partialTicks);
            if (sec < 2.2F) {
                float handGrow = Mth.clamp(sec / 2.2F, 0.0F, 1.0F);
                float handRadius = 0.25F + handGrow * 0.65F;
                int handAlpha = (int) (170 + 80 * handGrow);
                renderGlowingSphere(poseStack, camPos, center.add(-0.95D, 0.45D, 0.0D), handRadius, handAlpha);
                renderGlowingSphere(poseStack, camPos, center.add(0.95D, 0.45D, 0.0D), handRadius, handAlpha);
            } else if (sec < 3.5F) {
                float t = Mth.clamp((sec - 2.2F) / 1.3F, 0.0F, 1.0F);
                renderGlowingSphere(poseStack, camPos, center, 0.8F + t * t * 40.0F, Math.min(245, (int) (160 + 85 * t)));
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

        // 4. Cảnh Zeno rời đi xuyên Trái Đất vào vũ trụ bằng cột Plasma 3D khổng lồ
        if (ClientZenoHandler.isDepartureSpacePhase()) {
            ClientOrbitalSpaceRenderer.renderZenoDepartureSpace(
                    poseStack, camera, partialTicks,
                    ClientZenoHandler.getDepartureOrigin(),
                    ClientZenoHandler.getDepartureProgress()
            );
        }

        // 5. Cột Plasma 3D khổng lồ xuyên tầng mây khi Zeno dịch chuyển đi dạo / trốn tìm (không khóa camera)
        for (ClientZenoHandler.PlasmaLanding landing : ClientZenoHandler.getActivePlasmaLandings()) {
            float progress = ClientZenoHandler.getPlasmaLandingProgress(landing);
            renderMassivePlasmaLandingPillar(poseStack, camPos, landing.pos(), progress);
        }

        // 6. Bản Năng Vô Cực: Hào quang 3D Bạc-Xanh quanh người chơi, Sóng xung kích kích hoạt & Dư ảnh né đòn
        if (mc.player != null && com.minhphuc.weapons.client.ClientSkillStateHandler.isUltraInstinctActive()) {
            double px = Mth.lerp(partialTicks, mc.player.xo, mc.player.getX());
            double py = Mth.lerp(partialTicks, mc.player.yo, mc.player.getY());
            double pz = Mth.lerp(partialTicks, mc.player.zo, mc.player.getZ());
            renderUiPlayerAura(poseStack, camPos, new Vec3(px, py, pz), mc.player.tickCount + partialTicks);
        }
        float uiAct = ClientZenoHandler.getUiActivateProgress();
        if (uiAct >= 0.0F) {
            renderUiShockwave(poseStack, camPos, ClientZenoHandler.getUiActivateOrigin(), uiAct);
        }
        for (ClientZenoHandler.PlasmaLanding img : ClientZenoHandler.getActiveUiAfterimages()) {
            renderUiAfterimage(poseStack, camPos, img.pos(), ClientZenoHandler.getUiAfterimageProgress(img));
        }
    }

    private static void renderMassivePlasmaLandingPillar(PoseStack poseStack, Vec3 camPos, Vec3 pos, float progress) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();

            float fade = 1.0F - Mth.clamp((progress - 0.45F) / 0.55F, 0.0F, 1.0F);
            float height = 160.0F;
            int segs = 16;

            // Lõi trắng rực xuyên tầng mây
            float rCore = 0.65F * fade;
            int aCore = Math.clamp(Math.round(240 * fade), 0, 255);
            // Vỏ plasma vàng-xanh
            float rMid = 1.55F * fade;
            int aMid = Math.clamp(Math.round(165 * fade), 0, 255);
            float rOut = 2.8F * fade;
            int aOut = Math.clamp(Math.round(95 * fade), 0, 255);

            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

                mesh.addVertex(mat, rCore * c1, 0.0F, rCore * s1).setColor(255, 255, 255, aCore);
                mesh.addVertex(mat, rCore * c2, 0.0F, rCore * s2).setColor(255, 255, 255, aCore);
                mesh.addVertex(mat, rCore * c2, height, rCore * s2).setColor(255, 255, 255, aCore / 3);
                mesh.addVertex(mat, rCore * c1, height, rCore * s1).setColor(255, 255, 255, aCore / 3);

                mesh.addVertex(mat, rMid * c1, 0.0F, rMid * s1).setColor(140, 240, 255, aMid);
                mesh.addVertex(mat, rMid * c2, 0.0F, rMid * s2).setColor(140, 240, 255, aMid);
                mesh.addVertex(mat, rMid * c2, height, rMid * s2).setColor(255, 225, 110, 0);
                mesh.addVertex(mat, rMid * c1, height, rMid * s1).setColor(255, 225, 110, 0);

                mesh.addVertex(mat, rOut * c1, 0.0F, rOut * s1).setColor(255, 215, 90, aOut);
                mesh.addVertex(mat, rOut * c2, 0.0F, rOut * s2).setColor(255, 215, 90, aOut);
                mesh.addVertex(mat, rOut * c2, height, rOut * s2).setColor(100, 235, 255, 0);
                mesh.addVertex(mat, rOut * c1, height, rOut * s1).setColor(100, 235, 255, 0);

                // Vòng sóng xung kích lan rộng trên mặt đất khi đáp xuống
                float waveR1 = 0.8F + progress * 9.5F;
                float waveR2 = waveR1 + 0.9F;
                int aWave = Math.clamp(Math.round(210 * (1.0F - progress)), 0, 255);
                mesh.addVertex(mat, waveR1 * c1, 0.12F, waveR1 * s1).setColor(160, 245, 255, aWave);
                mesh.addVertex(mat, waveR1 * c2, 0.12F, waveR1 * s2).setColor(160, 245, 255, aWave);
                mesh.addVertex(mat, waveR2 * c2, 0.12F, waveR2 * s2).setColor(255, 230, 120, 0);
                mesh.addVertex(mat, waveR2 * c1, 0.12F, waveR2 * s1).setColor(255, 230, 120, 0);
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

    public static void renderHudOverlay(GuiGraphics graphics) {
        float flash = ClientZenoHandler.getPlayerEraseFlashAlpha();
        boolean showEraseTitle = false;

        if (ClientZenoHandler.isUniverseCinematicActive()) {
            float sec = ClientZenoHandler.getUniverseElapsedSec();
            if (sec >= 2.85F && sec < 3.5F) {
                flash = Math.max(flash, Mth.clamp((sec - 2.85F) / 0.65F, 0.0F, 1.0F));
            } else if (sec >= 3.5F && sec < 4.05F) {
                flash = Math.max(flash, Mth.clamp(1.0F - (sec - 3.5F) / 0.55F, 0.0F, 1.0F));
            } else if (sec >= 5.15F) {
                float f = sec <= 5.9F
                        ? Mth.clamp((sec - 5.15F) / 0.75F, 0.0F, 1.0F)
                        : Mth.clamp(1.0F - (sec - 5.9F) / 0.6F, 0.0F, 1.0F);
                flash = Math.max(flash, f);
                showEraseTitle = sec >= 4.4F && sec <= 6.2F;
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
            graphics.pose().scale(2.6F, 2.6F, 1.0F);
            graphics.drawCenteredString(font, "§b§lXÓA SỔ", 0, 0, 0xFF0B2545);
            graphics.pose().popPose();
        }
    }

    private static void renderGlowingSphere(PoseStack poseStack, Vec3 camPos, Vec3 center, float radius, int alpha) {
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
            int rings = 12;
            int segs = 20;
            for (int r = 0; r < rings; r++) {
                double t1 = Math.PI * r / rings;
                double t2 = Math.PI * (r + 1) / rings;
                for (int s = 0; s < segs; s++) {
                    double p1 = Math.PI * 2.0 * s / segs;
                    double p2 = Math.PI * 2.0 * (s + 1) / segs;
                    mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p1)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p1))).setColor(190, 246, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p2)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p2))).setColor(190, 246, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p2)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p2))).setColor(190, 246, 255, alpha);
                    mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p1)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p1))).setColor(190, 246, 255, alpha);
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

    private static void renderUiPlayerAura(PoseStack poseStack, Vec3 camPos, Vec3 pos, float time) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        poseStack.pushPose();
        poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            int segs = 18;
            float r = 0.85F + 0.08F * Mth.sin(time * 0.25F);
            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs + time * 0.06;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs + time * 0.06;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
                mesh.addVertex(mat, r * c1, 0.05F, r * s1).setColor(165, 235, 255, 115);
                mesh.addVertex(mat, r * c2, 0.05F, r * s2).setColor(165, 235, 255, 115);
                mesh.addVertex(mat, r * 1.15F * c2, 2.05F, r * 1.15F * s2).setColor(235, 250, 255, 0);
                mesh.addVertex(mat, r * 1.15F * c1, 2.05F, r * 1.15F * s1).setColor(235, 250, 255, 0);
            }
            var built = mesh.build();
            if (built != null) BufferUploader.drawWithShader(built);
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void renderUiShockwave(PoseStack poseStack, Vec3 camPos, Vec3 pos, float progress) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        poseStack.pushPose();
        poseStack.translate(pos.x - camPos.x, pos.y - camPos.y + 0.15D, pos.z - camPos.z);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            int segs = 24;
            float r = 0.6F + progress * 9.5F;
            int alpha = Math.clamp(Math.round(210 * (1.0F - progress)), 0, 255);
            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
                mesh.addVertex(mat, r * c1, 0.0F, r * s1).setColor(210, 245, 255, alpha);
                mesh.addVertex(mat, r * c2, 0.0F, r * s2).setColor(210, 245, 255, alpha);
                mesh.addVertex(mat, r * c2, 1.4F * (1.0F - progress * 0.5F), r * s2).setColor(120, 210, 255, 0);
                mesh.addVertex(mat, r * c1, 1.4F * (1.0F - progress * 0.5F), r * s1).setColor(120, 210, 255, 0);
            }
            var built = mesh.build();
            if (built != null) BufferUploader.drawWithShader(built);
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void renderUiAfterimage(PoseStack poseStack, Vec3 camPos, Vec3 pos, float progress) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        poseStack.pushPose();
        poseStack.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            int segs = 12;
            float r = 0.42F * (1.0F - progress * 0.35F);
            int alpha = Math.clamp(Math.round(175 * (1.0F - progress)), 0, 255);
            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
                mesh.addVertex(mat, r * c1, 0.0F, r * s1).setColor(195, 242, 255, alpha);
                mesh.addVertex(mat, r * c2, 0.0F, r * s2).setColor(195, 242, 255, alpha);
                mesh.addVertex(mat, r * c2, 1.85F, r * s2).setColor(255, 255, 255, 0);
                mesh.addVertex(mat, r * c1, 1.85F, r * s1).setColor(255, 255, 255, 0);
            }
            var built = mesh.build();
            if (built != null) BufferUploader.drawWithShader(built);
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }
}
