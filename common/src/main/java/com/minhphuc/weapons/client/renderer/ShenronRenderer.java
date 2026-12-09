package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.ShenronModel;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class ShenronRenderer extends MobRenderer<ShenronEntity, ShenronModel> {

    private static final ResourceLocation EARTH_TEX =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/shenron.png");
    private static final ResourceLocation SUPER_TEX =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/super_shenron.png");

    public ShenronRenderer(EntityRendererProvider.Context context) {
        super(context, new ShenronModel(context.bakeLayer(ShenronModel.LAYER_LOCATION)), 1.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(ShenronEntity entity) {
        return entity.isSuperShenron() ? SUPER_TEX : EARTH_TEX;
    }

    @Override
    protected void scale(ShenronEntity entity, PoseStack poseStack, float partialTickTime) {
        float s = entity.isCosmicAmbient() ? 10.5F : (entity.isSuperShenron() ? 7.5F : 3.6F);
        poseStack.scale(s, s, s);
    }

    @Override
    public void render(ShenronEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (!entity.isCosmicAmbient()) {
            renderGoldenSummonVortex(poseStack, entity.isSuperShenron(), entity.tickCount + partialTicks);
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, LightTexture.FULL_BRIGHT);
    }

    private static void renderGoldenSummonVortex(PoseStack poseStack, boolean isSuper, float time) {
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
            float rBase = isSuper ? 4.2F : 2.1F;
            float height = isSuper ? 16.0F : 8.5F;
            float pulse = 1.0F + 0.12F * Mth.sin(time * 0.2F);
            int segs = 16;
            for (int i = 0; i < segs; i++) {
                double a1 = (2.0 * Math.PI * i) / segs;
                double a2 = (2.0 * Math.PI * (i + 1)) / segs;
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

                mesh.addVertex(mat, rBase * pulse * c1, 0.0F, rBase * pulse * s1).setColor(255, 225, 95, 195);
                mesh.addVertex(mat, rBase * pulse * c2, 0.0F, rBase * pulse * s2).setColor(255, 225, 95, 195);
                mesh.addVertex(mat, rBase * 0.45F * c2, height, rBase * 0.45F * s2).setColor(255, 245, 160, 0);
                mesh.addVertex(mat, rBase * 0.45F * c1, height, rBase * 0.45F * s1).setColor(255, 245, 160, 0);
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
}
