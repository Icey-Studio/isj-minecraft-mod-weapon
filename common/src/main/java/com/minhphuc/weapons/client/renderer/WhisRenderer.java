package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.client.model.WhisModel;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WhisRenderer extends MobRenderer<WhisEntity, WhisModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "textures/entity/whis.png");

    public WhisRenderer(EntityRendererProvider.Context context) {
        super(context, new WhisModel(context.bakeLayer(WhisModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(WhisEntity entity) {
        return TEXTURE;
    }
}
