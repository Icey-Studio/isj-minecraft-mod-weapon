package com.minhphuc.weapons.client.model;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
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

public class DaishinkanModel extends EntityModel<DaishinkanEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "daishinkan"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public DaishinkanModel(ModelPart root) {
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
        head.addOrReplaceChild("hair", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4.2F, -10.2F, -3.5F, 8.4F, 2.8F, 8.0F)
                .texOffs(32, 0).addBox(-3.4F, -11.4F, -1.5F, 6.8F, 1.6F, 6.2F)
                .texOffs(32, 0).addBox(-4.2F, -7.8F, 3.4F, 8.4F, 4.0F, 1.2F), PartPose.ZERO);
        // Vòng hào quang tròn 8 cạnh dựng đứng sau đầu Đại Thiên Sứ
        PartDefinition halo = head.addOrReplaceChild("halo_back", CubeListBuilder.create(), PartPose.offset(0.0F, -6.2F, 5.2F));
        float haloR = 6.2F;
        for (int i = 0; i < 8; i++) {
            float angle = i * ((float) Math.PI / 4.0F);
            halo.addOrReplaceChild("hb_seg_" + i,
                    CubeListBuilder.create().texOffs(0, 48).addBox(-2.6F, -0.55F, -0.5F, 5.2F, 1.1F, 1.0F),
                    PartPose.offsetAndRotation(Mth.cos(angle) * haloR, Mth.sin(angle) * haloR, 0.0F, 0.0F, 0.0F, angle));
        }

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offset(0.0F, -24.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-4.0F, -24.0F, 0.0F));
        rightArm.addOrReplaceChild("right_shoulder", CubeListBuilder.create()
                .texOffs(24, 48).addBox(-4.6F, -0.6F, -2.5F, 5.0F, 4.2F, 5.0F), PartPose.ZERO);
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(0.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(4.0F, -24.0F, 0.0F));
        leftArm.addOrReplaceChild("left_shoulder", CubeListBuilder.create()
                .texOffs(24, 48).addBox(-0.4F, -0.6F, -2.5F, 5.0F, 4.2F, 5.0F), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.0F, -12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(2.0F, -12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DaishinkanEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);
        // Tay buông tự nhiên đung đưa theo bước đi thay vì cứng đơ ra sau
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.7F * limbSwingAmount;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 0.7F * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 0.85F * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.85F * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
