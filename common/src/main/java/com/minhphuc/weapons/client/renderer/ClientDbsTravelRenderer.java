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

        // 1. Render vòm sao vũ trụ tinh vân + các quả cầu hành tinh 3D tròn trịa tại 3 chiều không gian DBS
        if (DragonBallDimensionManager.isDbsDimension(mc.level) && !ClientDbsTravelHandler.isActive()) {
            boolean isOuterSpace = DragonBallDimensionManager.isOuterSpace(mc.level);
            boolean isZenoPalace = DragonBallDimensionManager.isZenoPalace(mc.level);
            ClientOrbitalSpaceRenderer.renderAmbientSpaceSky(poseStack, camera, partialTicks, isZenoPalace);
            if (isOuterSpace) {
                renderOuterSpaceCosmos(poseStack, camPos, mc.level.getGameTime() + partialTicks);
            } else {
                renderAmbientCosmicPlanets(poseStack, mc.level.getGameTime() + partialTicks, isZenoPalace);
            }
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
        if (mc.player != null) {
            Vec3 pPos = mc.player.position();
            poseStack.translate(pPos.x - camPos.x, pPos.y - camPos.y, pPos.z - camPos.z);
        }
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();

            int segs = 20;
            float rTube = 2.8F;
            float len = 64.0F;
            int cr = zeno ? 255 : 190;
            int cg = zeno ? 230 : 95;
            int cb = zeno ? 110 : 255;

            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs + p * 12.0;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs + p * 12.0;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

                mesh.addVertex(mat, rTube * c1, -14.0F, rTube * s1).setColor(cr, cg, cb, 145);
                mesh.addVertex(mat, rTube * c2, -14.0F, rTube * s2).setColor(cr, cg, cb, 145);
                mesh.addVertex(mat, rTube * c2, len, rTube * s2).setColor(95, 235, 255, 0);
                mesh.addVertex(mat, rTube * c1, len, rTube * s1).setColor(95, 235, 255, 0);
            }

            // Các lớp mây & hành tinh lướt ngược xuống dưới khi nhân vật bay vút lên vũ trụ
            if (p >= 0.08F && p <= 0.92F) {
                for (int k = 0; k < 10; k++) {
                    double ang = k * 0.628D + p * 3.0D;
                    float px = (float) (Math.cos(ang) * (24.0D + (k % 3) * 12.0D));
                    float pz = (float) (Math.sin(ang) * (24.0D + (k % 3) * 12.0D));
                    float py = 36.0F - ((p * 110.0F + k * 14.0F) % 72.0F);
                    if (p < 0.35F) {
                        // Tầng mây trắng bay ngang
                        drawShadedBox(mesh, mat, px, py, pz, 9.0F, 1.8F, 7.0F, 240, 248, 255, 165);
                    } else {
                        // Hành tinh vũ trụ lướt qua
                        drawShadedSphere(mesh, mat, px, py, pz, 5.2F + (k % 3) * 2.2F,
                                (k % 2 == 0) ? 95 : 220, (k % 3 == 0) ? 215 : 130, 255, 235);
                    }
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

    /**
     * Render Không Gian Vũ Trụ Vô Tận (weapons:outer_space) giống nguyên tác:
     * - Hàng trăm ngôi sao sâu thẳm đa tầng xanh tím
     * - Hành tinh Trái Đất tại tọa độ thế giới (để người chơi thấy to dần khi bay tới và đâm thẳng vào về Overworld)
     * - 18 hành tinh khổng lồ đa sắc (đỏ có vành đai, vàng có vành đai, xanh lam, xanh lục...) trôi hỗn loạn từ từ
     */
    private static void renderOuterSpaceCosmos(PoseStack poseStack, Vec3 camPos, float time) {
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

            // 1. Dải tinh vân & sao dày đặc xung quanh 360 độ
            for (int i = 0; i < 240; i++) {
                double theta = ((i * 73.137D) % 360.0D) * Math.PI / 180.0D;
                double phi = (((i * 139.71D) % 160.0D) - 80.0D) * Math.PI / 180.0D;
                float dist = 210.0F + (i % 5) * 18.0F;
                float sx = (float) (Math.cos(phi) * Math.cos(theta) * dist);
                float sy = (float) (Math.sin(phi) * dist);
                float sz = (float) (Math.cos(phi) * Math.sin(theta) * dist);
                float szBox = (i % 9 == 0) ? 1.55F : (i % 3 == 0 ? 0.95F : 0.55F);
                int sr = (i % 4 == 0) ? 130 : (i % 4 == 1 ? 185 : 240);
                int sg = (i % 4 == 0) ? 180 : (i % 4 == 1 ? 150 : 245);
                int sb = 255;
                drawShadedBox(mesh, mat, sx, sy, sz, szBox, szBox, szBox, sr, sg, sb, 235);
            }

            // 2. Hành Tinh Trái Đất tại tọa độ thế giới (EARTH_SPACE_X/Y/Z) -> đâm vào là về Overworld
            float ex = (float) (DragonBallDimensionManager.EARTH_SPACE_X - camPos.x);
            float ey = (float) (DragonBallDimensionManager.EARTH_SPACE_Y - camPos.y);
            float ez = (float) (DragonBallDimensionManager.EARTH_SPACE_Z - camPos.z);
            float earthR = (float) DragonBallDimensionManager.EARTH_SPACE_RADIUS;
            // Đại dương xanh thẫm
            drawShadedSphere(mesh, mat, ex, ey, ez, earthR, 35, 115, 225, 255);
            // Mảng lục địa xanh lá nổi trên bề mặt
            drawShadedSphere(mesh, mat, ex + earthR * 0.12F, ey + earthR * 0.08F, ez - earthR * 0.1F, earthR * 0.93F, 65, 175, 85, 195);
            // Vầng khí quyển xanh ngọc bao quanh Trái Đất
            drawShadedSphere(mesh, mat, ex, ey, ez, earthR * 1.14F, 110, 210, 255, 72);

            // 3. 36 Hành Tinh Khí Khổng Lồ (bay xuyên qua được) trôi hỗn loạn từ từ theo nhiều hướng trong vũ trụ
            int[][] palette = {
                    {195, 38, 30},   // Đỏ Sao Thổ khổng lồ (như ảnh)
                    {215, 175, 45},  // Vàng kim có vành đai
                    {45, 175, 225},  // Xanh lam đại dương
                    {65, 210, 95},   // Xanh lục Namek
                    {155, 80, 220},  // Tím tinh vân
                    {230, 120, 55}   // Cam khí quyển
            };
            for (int i = 0; i < 36; i++) {
                float baseAng = (float) (i * (Math.PI * 2.0 / 36.0));
                float driftAng = baseAng + time * (0.00045F * ((i % 2 == 0) ? 1.0F : -0.75F)) + Mth.sin(time * 0.002F + i) * 0.18F;
                float dist = 95.0F + (i % 6) * 38.0F + Mth.cos(time * 0.003F + i * 1.7F) * 14.0F;
                float px = Mth.cos(driftAng) * dist;
                float pz = Mth.sin(driftAng) * dist;
                float py = ((i % 7) - 3) * 34.0F + Mth.sin(time * 0.004F + i * 2.3F) * 18.0F;
                float pr = 11.0F + (i % 4) * 6.0F;
                int[] col = palette[i % palette.length];

                drawShadedSphere(mesh, mat, px, py, pz, pr, col[0], col[1], col[2], 240);

                // Hành tinh có vành đai nghiêng (đỏ, vàng, cam)
                if (i % 3 == 0) {
                    float tilt = (i % 2 == 0) ? 0.28F : -0.34F;
                    drawTiltedPlanetRing(mesh, mat, px, py, pz, pr * 1.45F, pr * 2.25F, tilt,
                            Math.min(255, col[0] + 45), Math.min(255, col[1] + 45), Math.min(255, col[2] + 35), 185);
                }
            }

            // 4. 7 Ngọc Rồng Siêu Cấp to bằng cả hành tinh (bay chạm vào để thu thập)
            var mc = Minecraft.getInstance();
            var superBalls = new net.minecraft.world.item.Item[]{
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_1.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_2.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_3.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_4.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_5.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_6.get(),
                    com.minhphuc.weapons.init.ModItems.SUPER_DRAGON_BALL_7.get()
            };
            float sbRadius = (float) DragonBallDimensionManager.SUPER_BALL_RADIUS;
            for (int i = 0; i < DragonBallDimensionManager.SUPER_BALL_COORDS.length; i++) {
                if (mc.player != null && mc.player.getInventory().countItem(superBalls[i]) > 0) continue;
                float bx = (float) (DragonBallDimensionManager.SUPER_BALL_COORDS[i][0] - camPos.x);
                float by = (float) (DragonBallDimensionManager.SUPER_BALL_COORDS[i][1] - camPos.y);
                float bz = (float) (DragonBallDimensionManager.SUPER_BALL_COORDS[i][2] - camPos.z);

                // Lõi Ngọc Rồng vàng cam rực + vầng hào quang
                drawShadedSphere(mesh, mat, bx, by, bz, sbRadius, 255, 195, 25, 255);
                drawShadedSphere(mesh, mat, bx, by, bz, sbRadius * 1.15F, 255, 225, 95, 75);
                // Các ngôi sao đỏ nổi bật quanh tâm viên Ngọc Rồng
                int stars = i + 1;
                for (int st = 0; st < stars; st++) {
                    float a = (float) (2.0 * Math.PI * st / Math.max(1, stars) + time * 0.02F);
                    float sr = (stars == 1) ? 0.0F : 4.8F;
                    drawShadedBox(mesh, mat, bx + Mth.cos(a) * sr, by + Mth.sin(a) * sr, bz,
                            1.9F, 1.9F, sbRadius * 1.03F, 235, 30, 30, 255);
                    drawShadedBox(mesh, mat, bx + Mth.cos(a) * sr, by + Mth.sin(a) * sr, bz,
                            sbRadius * 1.03F, 1.9F, 1.9F, 235, 30, 30, 255);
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

    private static void drawTiltedPlanetRing(BufferBuilder mesh, Matrix4f mat,
                                             float cx, float cy, float cz,
                                             float innerR, float outerR, float tiltRad,
                                             int r, int g, int b, int alpha) {
        int segs = 28;
        float cosT = Mth.cos(tiltRad);
        float sinT = Mth.sin(tiltRad);
        for (int s = 0; s < segs; s++) {
            double a1 = (2.0 * Math.PI * s) / segs;
            double a2 = (2.0 * Math.PI * (s + 1)) / segs;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

            float ix1 = cx + c1 * innerR, iz1 = cz + s1 * innerR * cosT, iy1 = cy + s1 * innerR * sinT;
            float ox1 = cx + c1 * outerR, oz1 = cz + s1 * outerR * cosT, oy1 = cy + s1 * outerR * sinT;
            float ox2 = cx + c2 * outerR, oz2 = cz + s2 * outerR * cosT, oy2 = cy + s2 * outerR * sinT;
            float ix2 = cx + c2 * innerR, iz2 = cz + s2 * innerR * cosT, iy2 = cy + s2 * innerR * sinT;

            mesh.addVertex(mat, ix1, iy1, iz1).setColor(r, g, b, alpha);
            mesh.addVertex(mat, ox1, oy1, oz1).setColor(r, g, b, alpha);
            mesh.addVertex(mat, ox2, oy2, oz2).setColor(r, g, b, alpha);
            mesh.addVertex(mat, ix2, iy2, iz2).setColor(r, g, b, alpha);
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

            if (isZenoPalace) {
                renderCosmicSuperShenron(mesh, mat, time);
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

    /**
     * Vẽ Siêu Rồng Thần Vàng (Super Shenron) siêu khổng lồ dài hơn ~5 lần Trái Đất bay uốn lượn quanh bầu trời Cung Điện Zeno.
     */
    private static void renderCosmicSuperShenron(BufferBuilder mesh, Matrix4f mat, float time) {
        float orbitRadius = 115.0F;
        float baseY = 58.0F;
        float orbitAngle = time * 0.0022F;

        int segments = 64;
        float headX = 0.0F, headY = baseY, headZ = 0.0F;

        for (int i = 0; i < segments; i++) {
            float segAng = orbitAngle - i * 0.058F;
            float radialWave = Mth.sin(i * 0.28F + time * 0.016F) * 24.0F;
            float r = orbitRadius + radialWave;
            float sx = Mth.cos(segAng) * r;
            float sz = Mth.sin(segAng) * r;
            float sy = baseY + Mth.cos(i * 0.22F + time * 0.016F) * 28.0F - i * 0.18F;

            if (i == 0) {
                headX = sx;
                headY = sy;
                headZ = sz;
            }

            float taper = 1.0F - (i / (float) segments) * 0.78F;
            float segSize = 8.4F * taper;

            // Thân vảy vàng rực chủ đạo
            drawShadedBox(mesh, mat, sx, sy, sz, segSize, segSize * 0.92F, segSize, 255, 202, 34, 248);
            // Bụng kem vàng nhạt đặc trưng của Rồng Thần
            drawShadedBox(mesh, mat, sx, sy - segSize * 0.65F, sz, segSize * 0.85F, segSize * 0.45F, segSize * 0.85F, 255, 238, 165, 248);
            // Sống lưng gai đỏ thẫm
            if (i % 2 == 0) {
                drawShadedBox(mesh, mat, sx, sy + segSize * 0.85F, sz, segSize * 0.35F, segSize * 0.42F, segSize * 0.35F, 215, 45, 35, 248);
            }
        }

        // Hướng tiếp tuyến phía trước của đầu rồng
        float tx = -Mth.sin(orbitAngle);
        float tz = Mth.cos(orbitAngle);
        float nx = Mth.cos(orbitAngle);
        float nz = Mth.sin(orbitAngle);

        // Đầu Siêu Rồng Thần Vàng vĩ đại
        drawShadedBox(mesh, mat, headX, headY + 1.5F, headZ, 11.2F, 9.5F, 11.2F, 255, 208, 38, 252);
        // Mõm rồng vươn về phía trước
        float snoutX = headX + tx * 9.8F;
        float snoutZ = headZ + tz * 9.8F;
        drawShadedBox(mesh, mat, snoutX, headY - 0.6F, snoutZ, 8.0F, 6.2F, 8.0F, 255, 218, 60, 252);

        // Hai mắt đỏ rực uy nghiêm
        drawShadedBox(mesh, mat, headX + tx * 7.2F + nx * 6.8F, headY + 3.4F, headZ + tz * 7.2F + nz * 6.8F, 2.4F, 2.0F, 2.4F, 255, 30, 30, 255);
        drawShadedBox(mesh, mat, headX + tx * 7.2F - nx * 6.8F, headY + 3.4F, headZ + tz * 7.2F - nz * 6.8F, 2.4F, 2.0F, 2.4F, 255, 30, 30, 255);

        // Cặp sừng hươu vàng đồng vươn cao
        drawShadedBox(mesh, mat, headX - tx * 2.0F + nx * 6.0F, headY + 13.5F, headZ - tz * 2.0F + nz * 6.0F, 2.0F, 7.8F, 2.0F, 195, 132, 42, 252);
        drawShadedBox(mesh, mat, headX - tx * 2.0F - nx * 6.0F, headY + 13.5F, headZ - tz * 2.0F - nz * 6.0F, 2.0F, 7.8F, 2.0F, 195, 132, 42, 252);

        // Hai râu rồng dài bay lượn hai bên mõm
        for (int w = 1; w <= 6; w++) {
            float waveY = Mth.sin(time * 0.05F + w * 0.7F) * 2.2F;
            float spread = 7.5F + w * 4.5F;
            drawShadedBox(mesh, mat, snoutX + nx * spread, headY - 1.0F + waveY, snoutZ + nz * spread, 2.4F, 1.2F, 2.4F, 255, 232, 95, 245);
            drawShadedBox(mesh, mat, snoutX - nx * spread, headY - 1.0F - waveY, snoutZ - nz * spread, 2.4F, 1.2F, 2.4F, 255, 232, 95, 245);
        }
    }

    private static void drawShadedBox(BufferBuilder mesh, Matrix4f mat,
                                      float cx, float cy, float cz,
                                      float rx, float ry, float rz,
                                      int baseR, int baseG, int baseB, int alpha) {
        float x0 = cx - rx, x1 = cx + rx;
        float y0 = cy - ry, y1 = cy + ry;
        float z0 = cz - rz, z1 = cz + rz;

        // Top (+Y)
        int topR = Math.min(255, (int) (baseR * 1.0F)), topG = Math.min(255, (int) (baseG * 1.0F)), topB = Math.min(255, (int) (baseB * 1.0F));
        mesh.addVertex(mat, x0, y1, z0).setColor(topR, topG, topB, alpha);
        mesh.addVertex(mat, x0, y1, z1).setColor(topR, topG, topB, alpha);
        mesh.addVertex(mat, x1, y1, z1).setColor(topR, topG, topB, alpha);
        mesh.addVertex(mat, x1, y1, z0).setColor(topR, topG, topB, alpha);

        // Bottom (-Y)
        int botR = (int) (baseR * 0.55F), botG = (int) (baseG * 0.55F), botB = (int) (baseB * 0.55F);
        mesh.addVertex(mat, x0, y0, z1).setColor(botR, botG, botB, alpha);
        mesh.addVertex(mat, x0, y0, z0).setColor(botR, botG, botB, alpha);
        mesh.addVertex(mat, x1, y0, z0).setColor(botR, botG, botB, alpha);
        mesh.addVertex(mat, x1, y0, z1).setColor(botR, botG, botB, alpha);

        // North/South (+/-Z)
        int nsR = (int) (baseR * 0.82F), nsG = (int) (baseG * 0.82F), nsB = (int) (baseB * 0.82F);
        mesh.addVertex(mat, x0, y0, z1).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x1, y0, z1).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x1, y1, z1).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x0, y1, z1).setColor(nsR, nsG, nsB, alpha);

        mesh.addVertex(mat, x1, y0, z0).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x0, y0, z0).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x0, y1, z0).setColor(nsR, nsG, nsB, alpha);
        mesh.addVertex(mat, x1, y1, z0).setColor(nsR, nsG, nsB, alpha);

        // East/West (+/-X)
        int ewR = (int) (baseR * 0.70F), ewG = (int) (baseG * 0.70F), ewB = (int) (baseB * 0.70F);
        mesh.addVertex(mat, x1, y0, z1).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x1, y0, z0).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x1, y1, z0).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x1, y1, z1).setColor(ewR, ewG, ewB, alpha);

        mesh.addVertex(mat, x0, y0, z0).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x0, y0, z1).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x0, y1, z1).setColor(ewR, ewG, ewB, alpha);
        mesh.addVertex(mat, x0, y1, z0).setColor(ewR, ewG, ewB, alpha);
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
