package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientSkillStateHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * THẤU THỊ MA TỐ (MAGICULE CLAIRVOYANCE - PHONG CÁCH FRIEREN)
 * Render các dải màn sương khí 3D màu trắng-xanh băng nhạt trôi nhẹ nhàng quanh và vươn lên trên
 * các sinh vật xung quanh (và bản thân khi ở góc nhìn thứ 3 F5), kích thước tỷ lệ theo Ma Tố/EP.
 */
public final class ClientMagiculeAuraRenderer {

    private static final ResourceLocation ENERGY_TEXTURE = ResourceLocation.fromNamespaceAndPath("weapons", "atomic_energy");

    private ClientMagiculeAuraRenderer() {}

    public static void render(PoseStack matrices, Camera camera, float partialTicks) {
        if (!ClientSkillStateHandler.isMagiculeClairvoyanceActive()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 camPos = camera.getPosition();
        float time = (float) mc.level.getGameTime() + partialTicks;
        boolean firstPerson = mc.options.getCameraType().isFirstPerson();

        List<LivingEntity> entities = mc.level.getEntitiesOfClass(LivingEntity.class,
                mc.player.getBoundingBox().inflate(36.0D), LivingEntity::isAlive);
        if (entities.isEmpty()) return;

        AtomicRenderer.ensureEnergyTexture();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ENERGY_TEXTURE);

        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            Matrix4f mat = matrices.last().pose();

            for (LivingEntity entity : entities) {
                boolean isSelf = (entity == mc.player);
                if (isSelf && firstPerson) continue;

                float scale = computeAuraScale(entity, isSelf, mc.player.isShiftKeyDown());
                if (scale <= 0.05f) continue;

                Vec3 ePos = entity.getPosition(partialTicks).subtract(camPos);
                renderEntityWispyAura(mesh, mat, ePos, entity.getBbWidth(), entity.getBbHeight(), scale, time, entity.getId());
            }

            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }
    }

    private static float computeAuraScale(LivingEntity entity, boolean isSelf, boolean selfSuppressing) {
        if (isSelf) {
            long ep = Math.max(10_000L, ClientSkillStateHandler.getEp());
            float base = Mth.clamp((float) Math.log10(ep) - 3.0f, 1.0f, 7.0f);
            return selfSuppressing ? base * 0.22f : base;
        }
        float estEp = Math.max(1000.0f, entity.getMaxHealth() * 450.0f);
        return Mth.clamp((float) Math.log10(estEp) - 3.0f, 0.70f, 6.5f);
    }

    private static void renderEntityWispyAura(VertexConsumer v, Matrix4f m, Vec3 base, float bbW, float bbH,
                                              float scale, float time, int seed) {
        int strands = scale > 3.5f ? 10 : 6;
        float radiusBase = Math.max(0.55f, bbW * 0.85f) + scale * 0.38f;
        float totalHeight = bbH + scale * 2.8f;

        for (int s = 0; s < strands; s++) {
            double baseAngle = s * (Math.PI * 2.0 / strands) + time * 0.015 + seed * 0.37;
            int segs = 5;
            for (int seg = 0; seg < segs; seg++) {
                float p0 = seg / (float) segs;
                float p1 = (seg + 1) / (float) segs;

                float y0 = p0 * totalHeight;
                float y1 = p1 * totalHeight;

                double drift0 = Math.sin(time * 0.045 + p0 * 3.0 + s) * (0.22 * scale);
                double drift1 = Math.sin(time * 0.045 + p1 * 3.0 + s) * (0.22 * scale);

                float r0 = radiusBase * (0.95f + p0 * 0.45f) + (float) drift0 * 0.3f;
                float r1 = radiusBase * (0.95f + p1 * 0.45f) + (float) drift1 * 0.3f;

                double a0 = baseAngle + Math.sin(time * 0.03 + p0 * 2.2) * 0.25;
                double a1 = baseAngle + Math.sin(time * 0.03 + p1 * 2.2) * 0.25;

                float halfW0 = (0.35f + scale * 0.22f) * (1.0f - p0 * 0.35f);
                float halfW1 = (0.35f + scale * 0.22f) * (1.0f - p1 * 0.35f);

                Vec3 c0 = base.add(Math.cos(a0) * r0, y0, Math.sin(a0) * r0);
                Vec3 c1 = base.add(Math.cos(a1) * r1, y1, Math.sin(a1) * r1);
                Vec3 tan = new Vec3(-Math.sin(a0), 0.0, Math.cos(a0));

                float alpha0 = (0.34f * (1.0f - p0 * 0.65f)) * (0.85f + 0.15f * (float) Math.sin(time * 0.06 + s));
                float alpha1 = (0.34f * (1.0f - p1 * 0.85f)) * (0.85f + 0.15f * (float) Math.sin(time * 0.06 + s));

                int op0 = Mth.clamp(Math.round(alpha0 * 255.0f), 0, 255);
                int op1 = Mth.clamp(Math.round(alpha1 * 255.0f), 0, 255);

                int r = (s % 2 == 0) ? 224 : 186;
                int g = (s % 2 == 0) ? 247 : 230;
                int b = 253;

                Vec3 p0L = c0.subtract(tan.scale(halfW0));
                Vec3 p0R = c0.add(tan.scale(halfW0));
                Vec3 p1R = c1.add(tan.scale(halfW1));
                Vec3 p1L = c1.subtract(tan.scale(halfW1));

                v.addVertex(m, (float) p0L.x, (float) p0L.y, (float) p0L.z).setUv(0.0f, p0).setColor(r, g, b, op0);
                v.addVertex(m, (float) p0R.x, (float) p0R.y, (float) p0R.z).setUv(1.0f, p0).setColor(r, g, b, op0);
                v.addVertex(m, (float) p1R.x, (float) p1R.y, (float) p1R.z).setUv(1.0f, p1).setColor(r, g, b, op1);
                v.addVertex(m, (float) p1L.x, (float) p1L.y, (float) p1L.z).setUv(0.0f, p1).setColor(r, g, b, op1);
            }
        }
    }
}
