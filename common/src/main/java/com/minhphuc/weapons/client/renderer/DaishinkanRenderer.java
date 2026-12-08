package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.DaishinkanModel;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DaishinkanRenderer extends MobRenderer<DaishinkanEntity, DaishinkanModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/daishinkan.png");

    public DaishinkanRenderer(EntityRendererProvider.Context context) {
        super(context, new DaishinkanModel(context.bakeLayer(DaishinkanModel.LAYER_LOCATION)), 0.4F);
    }

    @Override
    protected void scale(DaishinkanEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.85F, 0.85F, 0.85F); // Cao ~1.6 block chuẩn nguyên tác
    }

    @Override
    public ResourceLocation getTextureLocation(DaishinkanEntity entity) {
        return TEXTURE;
    }
}
