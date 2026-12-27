package com.minhphuc.weapons.entity.sakamoto;

import com.minhphuc.weapons.WeaponsMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Model 3D cho Takamura kèm vỏ kiếm đen-vàng đeo hông & thanh kiếm rút ra khi giao chiến.
 */
public class TakamuraModel extends HumanoidModel<TakamuraEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "takamura"), "main");

    private final ModelPart sheath;
    private final ModelPart blade;

    public TakamuraModel(ModelPart root) {
        super(root);
        this.sheath = root.getChild("sheath");
        this.blade = this.rightArm.getChild("blade");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Vỏ kiếm đen đeo hông trái
        root.addOrReplaceChild("sheath", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.6F, -0.6F, -7.0F, 1.2F, 1.2F, 15.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(4.5F, 11.5F, 0.0F, -0.35F, 0.15F, 0.0F));

        // Lưỡi kiếm gắn vào tay phải khi rút kiếm
        PartDefinition rArm = root.getChild("right_arm");
        rArm.addOrReplaceChild("blade", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5F, 9.5F, -14.0F, 1.0F, 1.2F, 15.0F, CubeDeformation.NONE),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(TakamuraEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean drawn = entity.isSwordDrawn();
        this.blade.visible = drawn;
        this.sheath.visible = true;
        if (drawn) {
            // Tư thế Iaijutsu hơi cúi người, tay phải vung chớp nhoáng
            this.rightArm.xRot = -1.25F + (float) Math.sin(ageInTicks * 0.45F) * 0.25F;
            this.leftArm.xRot = -0.35F;
        }
    }
}
