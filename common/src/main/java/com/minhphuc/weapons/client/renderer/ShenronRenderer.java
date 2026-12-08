package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.ShenronModel;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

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
        float s = entity.isCosmicAmbient() ? 10.5F : (entity.isSuperShenron() ? 5.2F : 2.1F);
        poseStack.scale(s, s, s);
    }

    @Override
    public void render(ShenronEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, LightTexture.FULL_BRIGHT);
    }
}
