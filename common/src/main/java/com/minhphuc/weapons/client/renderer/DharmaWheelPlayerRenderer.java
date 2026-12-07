package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientDharmaWheelHandler;
import com.minhphuc.weapons.client.ClientDharmaWheelHandler.ClientWheelState;
import com.minhphuc.weapons.client.model.MahoragaWheelModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Render Pháp Luân Bát Chánh lơ lửng trên đỉnh đầu người chơi.
 */
public class DharmaWheelPlayerRenderer {

    private static MahoragaWheelModel model;

    private static MahoragaWheelModel getModel() {
        if (model == null) {
            model = new MahoragaWheelModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(MahoragaWheelModel.LAYER_LOCATION)
            );
        }
        return model;
    }

    public static void renderOnPlayer(AbstractClientPlayer player, float partialTicks,
                                      PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (player.isSpectator() || player.isInvisible()) return;

        // Không render che tầm nhìn ở góc nhìn thứ nhất của chính mình
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        renderWheelInternal(player, partialTicks, poseStack, buffer, packedLight, 1.0F);
    }

    public static void renderOnLivingEntity(LivingEntity entity, float partialTicks,
                                            PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity == null || entity instanceof AbstractClientPlayer || entity.isSpectator() || entity.isInvisible()) {
            return;
        }
        float scale = Mth.clamp(entity.getBbWidth() / 0.6F, 0.85F, 2.5F);
        renderWheelInternal(entity, partialTicks, poseStack, buffer, packedLight, scale);
    }

    private static void renderWheelInternal(LivingEntity entity, float partialTicks,
                                            PoseStack poseStack, MultiBufferSource buffer,
                                            int packedLight, float baseScale) {
        ClientWheelState state = ClientDharmaWheelHandler.getState(entity.getUUID());
        if (state == null || !state.active) return;

        MahoragaWheelModel wheelModel = getModel();
        float time = entity.tickCount + partialTicks;
        float bob = Mth.sin(time * 0.08F) * 0.025F;
        boolean spinning = ClientDharmaWheelHandler.isSpinning(state);
        float spinDeg = ClientDharmaWheelHandler.getCurrentRotationDeg(state);
        float bodyYaw = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);

        poseStack.pushPose();
        // Đặt ngay phía trên đỉnh đầu thực thể (+0.28 block), độc lập với hướng nhìn đầu
        poseStack.translate(0.0D, entity.getBbHeight() + 0.28D + bob, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw + spinDeg));

        float totalScale = baseScale * (spinning ? 1.06F : 1.0F);
        if (totalScale != 1.0F) {
            poseStack.scale(totalScale, totalScale, totalScale);
        }

        VertexConsumer baseConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(MahoragaWheelModel.TEXTURE));
        int renderLight = spinning ? LightTexture.FULL_BRIGHT : packedLight;
        wheelModel.renderToBuffer(poseStack, baseConsumer, renderLight, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);

        // Lớp phát sáng nhẹ vàng kim khi đang xoay hoặc đã thích nghi
        if (spinning || !state.categories.isEmpty()) {
            VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(MahoragaWheelModel.TEXTURE));
            int alpha = spinning ? 0xB0FFFFFF : 0x38FFFFFF;
            wheelModel.renderToBuffer(poseStack, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, alpha);
        }

        poseStack.popPose();
    }
}
