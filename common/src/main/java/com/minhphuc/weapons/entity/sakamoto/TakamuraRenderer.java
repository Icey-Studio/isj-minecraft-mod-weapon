package com.minhphuc.weapons.entity.sakamoto;

import com.minhphuc.weapons.WeaponsMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class TakamuraRenderer extends HumanoidMobRenderer<TakamuraEntity, TakamuraModel> {

    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/takamura.png");

    public TakamuraRenderer(EntityRendererProvider.Context context) {
        super(context, new TakamuraModel(context.bakeLayer(TakamuraModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TakamuraEntity entity) {
        return TEX;
    }
}
