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
        // Tóc trắng dựng cao đặc trưng của Whis
        head.addOrReplaceChild("tall_hair", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-3.5F, -16.0F, -3.0F, 7.0F, 8.0F, 6.0F)
                .texOffs(32, 0).addBox(-2.5F, -19.0F, -1.0F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);

        // Vòng hào quang rỗng nghiêng quanh cổ Whis (4 cạnh khung rỗng)
        PartDefinition halo = root.addOrReplaceChild("halo", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -23.0F, 0.0F, 0.42F, 0.0F, 0.15F));
        halo.addOrReplaceChild("halo_f", CubeListBuilder.create().texOffs(0, 48).addBox(-6.5F, -0.5F, -6.5F, 13.0F, 1.0F, 1.2F), PartPose.ZERO);
        halo.addOrReplaceChild("halo_b", CubeListBuilder.create().texOffs(0, 48).addBox(-6.5F, -0.5F, 5.3F, 13.0F, 1.0F, 1.2F), PartPose.ZERO);
        halo.addOrReplaceChild("halo_r", CubeListBuilder.create().texOffs(0, 48).addBox(-6.5F, -0.5F, -5.3F, 1.2F, 1.0F, 10.6F), PartPose.ZERO);
        halo.addOrReplaceChild("halo_l", CubeListBuilder.create().texOffs(0, 48).addBox(5.3F, -0.5F, -5.3F, 1.2F, 1.0F, 10.6F), PartPose.ZERO);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 14.0F, 4.0F), PartPose.offset(0.0F, -24.0F, 0.0F));
        // Tay 3px (Alex slim) + Quyền Trượng Thiên Sứ trên tay phải
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3.0F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(-4.0F, -24.0F, 0.0F));
        // Thân Quyền Trượng dài thẳng đứng
        rightArm.addOrReplaceChild("staff_shaft", CubeListBuilder.create()
                .texOffs(48, 32).addBox(-2.2F, -10.0F, -2.2F, 1.4F, 28.0F, 1.4F)
                .texOffs(52, 48).addBox(-2.8F, -13.0F, -2.8F, 2.6F, 3.2F, 2.6F), PartPose.ZERO);
        // Quả cầu hắc diện thạch & vòng năng lượng trên đỉnh Quyền Trượng
        rightArm.addOrReplaceChild("staff_orb", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -17.5F, -2.5F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        rightArm.addOrReplaceChild("staff_ring", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-4.2F, -16.8F, -4.2F, 5.4F, 0.8F, 5.4F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.25F, 0.0F, -0.22F));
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
