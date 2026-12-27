package com.minhphuc.weapons.entity.jjk;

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
 * Model 3D cho Mahito kèm bím tóc buộc lệch và hiệu ứng biến hình tay (Roi / Búa).
 */
public class MahitoModel extends HumanoidModel<MahitoEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "mahito"), "main");

    private final ModelPart ponytail;

    public MahitoModel(ModelPart root) {
        super(root);
        this.ponytail = this.head.getChild("ponytail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");

        // Bím tóc buộc lệch bên phải/sau gáy
        head.addOrReplaceChild("ponytail", CubeListBuilder.create()
                        .texOffs(24, 8).addBox(2.2F, -2.0F, 2.5F, 2.5F, 8.0F, 2.5F, CubeDeformation.NONE),
                PartPose.rotation(0.25F, 0.0F, -0.15F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(MahitoEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.ponytail.zRot = -0.15F + (float) Math.sin(ageInTicks * 0.12F) * 0.08F;

        int form = entity.getArmForm();
        if (form == 1) {
            // Roi tay vươn dài
            this.rightArm.xScale = 0.7F;
            this.rightArm.yScale = 2.4F;
            this.rightArm.zScale = 0.7F;
            this.rightArm.xRot = -1.5F;
        } else if (form == 2) {
            // Búa khổng lồ
            this.rightArm.xScale = 2.2F;
            this.rightArm.yScale = 1.6F;
            this.rightArm.zScale = 2.2F;
            this.rightArm.xRot = -1.8F;
        } else {
            this.rightArm.xScale = 1.0F;
            this.rightArm.yScale = 1.0F;
            this.rightArm.zScale = 1.0F;
        }
    }
}
