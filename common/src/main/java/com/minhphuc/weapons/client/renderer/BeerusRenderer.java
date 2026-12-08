package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.BeerusModel;
import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BeerusRenderer extends MobRenderer<BeerusEntity, BeerusModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/beerus.png");

    public BeerusRenderer(EntityRendererProvider.Context context) {
        super(context, new BeerusModel(context.bakeLayer(BeerusModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(BeerusEntity entity) {
        return TEXTURE;
    }
}
