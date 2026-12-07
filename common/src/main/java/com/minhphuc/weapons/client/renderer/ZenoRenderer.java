package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.ZenoModel;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Renderer 3D cho Toàn Vương Zeno kèm hiệu ứng Xuất hiện (cầu sáng + tia sáng),
 * Hủy Diệt Tất Cả (phát sáng 2 tay + cầu sáng khổng lồ) và Rời đi (cột sáng 3D bay lên trời).
 */
public class ZenoRenderer extends MobRenderer<ZenoEntity, ZenoModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/zeno.png");

    public ZenoRenderer(EntityRendererProvider.Context context) {
        super(context, new ZenoModel(context.bakeLayer(ZenoModel.LAYER_LOCATION)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ZenoEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(ZenoEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int anim = entity.getAnimState();
        float animTick = entity.getAnimTick() + partialTicks;

        if (anim == ZenoEntity.ANIM_ARRIVAL) {
            float fade = 1.0F - Mth.clamp(animTick / 30.0F, 0.0F, 1.0F);
            renderArrivalBurst(poseStack, buffer, animTick, fade);
        } else if (anim == ZenoEntity.ANIM_UNIVERSE_ERASE) {
            renderUniverseEraseGlow(poseStack, buffer, animTick);
        } else if (anim == ZenoEntity.ANIM_DEPARTURE) {
            renderDeparturePillar(poseStack, buffer, animTick);
        }

        if (anim == ZenoEntity.ANIM_DEPARTURE && animTick > 20.0F) {
            // Hóa thành cột sáng hoàn toàn khi bay lên trời
            return;
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer,
                anim != ZenoEntity.ANIM_NONE ? LightTexture.FULL_BRIGHT : packedLight);
    }

    private void renderArrivalBurst(PoseStack poseStack, MultiBufferSource buffer, float tick, float fade) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.75D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(tick * 6.0F));
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        int alpha = (int) (220 * fade);
        float len = 2.8F * (0.4F + 0.6F * fade);
        for (int i = 0; i < 8; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * 45.0F));
            drawBeamQuad(poseStack, vc, 0.14F * fade, len, 180, 245, 255, alpha);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void renderUniverseEraseGlow(PoseStack poseStack, MultiBufferSource buffer, float tick) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.95D, 0.0D);
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        float progress = Mth.clamp(tick / 65.0F, 0.0F, 1.0F);
        float size = 0.4F + progress * 4.5F;
        int alpha = (int) (120 + 135 * progress);
        for (int i = 0; i < 6; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(tick * 5.0F + i * 30.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(i * 40.0F));
            drawBeamQuad(poseStack, vc, size * 0.35F, size * 1.8F, 140, 235, 255, alpha);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void renderDeparturePillar(PoseStack poseStack, MultiBufferSource buffer, float tick) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, 0.0D);
        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        float width = 0.55F + Mth.sin(tick * 0.4F) * 0.12F;
        float height = 18.0F + tick * 0.8F;
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 45.0F + tick * 8.0F));
            drawBeamQuad(poseStack, vc, width, height, 255, 235, 130, 220);
            drawBeamQuad(poseStack, vc, width * 0.55F, height, 140, 240, 255, 240);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void drawBeamQuad(PoseStack poseStack, VertexConsumer vc, float halfW, float height, int r, int g, int b, int a) {
        Matrix4f mat = poseStack.last().pose();
        vc.addVertex(mat, -halfW, 0.0F, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW, 0.0F, 0.0F).setColor(r, g, b, a);
        vc.addVertex(mat, halfW * 0.4F, height, 0.0F).setColor(r, g, b, 0);
        vc.addVertex(mat, -halfW * 0.4F, height, 0.0F).setColor(r, g, b, 0);
    }
}
