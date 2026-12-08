package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.ZenoGuardModel;
import com.minhphuc.weapons.entity.dbs.ZenoGuardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ZenoGuardRenderer extends MobRenderer<ZenoGuardEntity, ZenoGuardModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/zeno_guard.png");

    public ZenoGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new ZenoGuardModel(context.bakeLayer(ZenoGuardModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    protected void scale(ZenoGuardEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(1.1F, 1.35F, 1.1F);
    }

    @Override
    public ResourceLocation getTextureLocation(ZenoGuardEntity entity) {
        return TEXTURE;
    }
}
