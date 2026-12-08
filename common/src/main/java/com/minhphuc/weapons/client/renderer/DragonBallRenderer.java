package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.entity.dbs.DragonBallEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Renderer 3D quả cầu phát sáng cho Ngọc Rồng Trái Đất (~0.45b) và Ngọc Rồng Siêu Cấp khổng lồ (~2.0b).
 */
public class DragonBallRenderer extends EntityRenderer<DragonBallEntity> {

    private static final ResourceLocation TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    public DragonBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(DragonBallEntity entity) {
        return TEX;
    }

    @Override
    public void render(DragonBallEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        boolean isSuper = entity.isSuperBall();
        float r = isSuper ? 1.0F : 0.24F;
        float bob = Mth.sin((entity.tickCount + partialTicks) * 0.08F) * (isSuper ? 0.15F : 0.03F);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        poseStack.translate(0.0D, r + bob, 0.0D);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f mat = poseStack.last().pose();
            int cr = 255;
            int cg = isSuper ? 215 : 145;
            int cb = isSuper ? 55 : 15;
            drawSphere(mesh, mat, r, cr, cg, cb, 245);
            // Hào quang ngoài
            drawSphere(mesh, mat, r * 1.25F, 255, 225, 90, 65);

            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }
        } catch (Exception ignored) {
        } finally {
            poseStack.popPose();
            RenderSystem.disableBlend();
        }
    }

    private static void drawSphere(com.mojang.blaze3d.vertex.BufferBuilder mesh, Matrix4f mat,
                                   float radius, int r, int g, int b, int a) {
        int rings = 10;
        int segs = 16;
        for (int i = 0; i < rings; i++) {
            double t1 = Math.PI * i / rings;
            double t2 = Math.PI * (i + 1) / rings;
            for (int j = 0; j < segs; j++) {
                double p1 = Math.PI * 2.0 * j / segs;
                double p2 = Math.PI * 2.0 * (j + 1) / segs;
                mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p1)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p1))).setColor(r, g, b, a);
                mesh.addVertex(mat, (float) (radius * Math.sin(t1) * Math.cos(p2)), (float) (radius * Math.cos(t1)), (float) (radius * Math.sin(t1) * Math.sin(p2))).setColor(r, g, b, a);
                mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p2)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p2))).setColor(r, g, b, a);
                mesh.addVertex(mat, (float) (radius * Math.sin(t2) * Math.cos(p1)), (float) (radius * Math.cos(t2)), (float) (radius * Math.sin(t2) * Math.sin(p1))).setColor(r, g, b, a);
            }
        }
    }
}
