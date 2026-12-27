package com.minhphuc.weapons.entity.jjk;

import com.minhphuc.weapons.WeaponsMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MahitoRenderer extends HumanoidMobRenderer<MahitoEntity, MahitoModel> {

    private static final ResourceLocation TEX_BASE =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/mahito.png");
    private static final ResourceLocation TEX_PHASE2 =
            ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/mahito_instant_spirit.png");

    public MahitoRenderer(EntityRendererProvider.Context context) {
        super(context, new MahitoModel(context.bakeLayer(MahitoModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MahitoEntity entity) {
        return entity.isPhase2() ? TEX_PHASE2 : TEX_BASE;
    }
}
