package com.minhphuc.weapons.client.model;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class WhisModel extends EntityModel<WhisEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "whis"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public WhisModel(ModelPart root) {
        this.root = root.getChild("root");
        this.head = this.root.getChild("head");
        this.rightArm = this.root.getChild("right_arm");
        this.leftArm = this.root.getChild("left_arm");
        this.rightLeg = this.root.getChild("right_leg");
        this.leftLeg = this.root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -24.0F, 0.0F));
        // Tóc trắng dựng cao đặc trưng + chỏm uốn cong của Whis
        head.addOrReplaceChild("tall_hair", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-3.5F, -16.0F, -3.2F, 7.0F, 8.0F, 6.4F)
                .texOffs(32, 0).addBox(-2.5F, -19.5F, -1.6F, 5.0F, 3.5F, 5.2F)
                .texOffs(32, 0).addBox(-2.0F, -20.5F, -3.2F, 4.0F, 2.0F, 2.2F), PartPose.ZERO);

        // Vòng hào quang tròn 8 cạnh nghiêng quanh cổ Whis
        PartDefinition halo = root.addOrReplaceChild("halo", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -22.5F, 0.0F, 0.32F, 0.0F, 0.14F));
        float haloR = 6.2F;
        for (int i = 0; i < 8; i++) {
            float angle = i * ((float) Math.PI / 4.0F);
            halo.addOrReplaceChild("halo_seg_" + i,
                    CubeListBuilder.create().texOffs(0, 48).addBox(-2.6F, -0.5F, -0.55F, 5.2F, 1.0F, 1.1F),
                    PartPose.offsetAndRotation(Mth.sin(angle) * haloR, 0.0F, Mth.cos(angle) * haloR, 0.0F, angle, 0.0F));
        }

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 14.0F, 4.0F), PartPose.offset(0.0F, -24.0F, 0.0F));
        // Tay 3px (Alex slim) + Quyền Trượng Thiên Sứ cầm thẳng trên tay phải
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3.0F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(-4.0F, -24.0F, 0.0F));
        rightArm.addOrReplaceChild("staff_shaft", CubeListBuilder.create()
                .texOffs(48, 32).addBox(-2.2F, -12.0F, -2.6F, 1.4F, 30.0F, 1.4F), PartPose.ZERO);
        rightArm.addOrReplaceChild("staff_collar", CubeListBuilder.create()
                .texOffs(56, 32).addBox(-2.8F, -15.0F, -3.2F, 2.6F, 3.0F, 2.6F), PartPose.ZERO);
        rightArm.addOrReplaceChild("staff_orb", CubeListBuilder.create()
                .texOffs(56, 44).addBox(-2.7F, -19.0F, -3.1F, 2.4F, 2.4F, 2.4F), PartPose.ZERO);
        rightArm.addOrReplaceChild("staff_ring", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-4.4F, -18.2F, -4.8F, 5.8F, 0.9F, 5.8F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.22F, 0.0F, -0.18F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(0.0F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(4.0F, -24.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.0F, -12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(2.0F, -12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(WhisEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);
        this.rightArm.xRot = -0.35F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.35F * limbSwingAmount;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 0.7F * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 0.85F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.85F * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
