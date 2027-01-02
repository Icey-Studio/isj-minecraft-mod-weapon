package com.minhphuc.weapons.client.model;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Mô hình 3D Chibi low-poly của Toàn Vương Zeno (~1.25 block).
 */
public class ZenoModel extends EntityModel<ZenoEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "zeno"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public ZenoModel(ModelPart root) {
        this.root = root.getChild("root");
        this.head = this.root.getChild("head");
        this.body = this.root.getChild("body");
        this.rightArm = this.root.getChild("right_arm");
        this.leftArm = this.root.getChild("left_arm");
        this.rightLeg = this.root.getChild("right_leg");
        this.leftLeg = this.root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partDef = mesh.getRoot();

        PartDefinition root = partDef.addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-5.0F, -8.0F, -4.0F, 10.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(36, 0)
                        .addBox(-6.5F, -5.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(36, 0)
                        .addBox(4.5F, -5.5F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 18)
                        .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(32, 18)
                        .addBox(-3.0F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.0F, -12.5F, 0.0F));

        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(32, 18)
                        .addBox(0.0F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(4.0F, -12.5F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(48, 18)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-2.0F, -4.0F, 0.0F));

        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(48, 18)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(2.0F, -4.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(ZenoEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        int animState = entity.getAnimState();
        float animTick = entity.getAnimTick();

        if (animState == ZenoEntity.ANIM_UNIVERSE_ERASE) {
            float raise = Mth.clamp(animTick / 25.0F, 0.0F, 1.0F);
            this.rightArm.zRot = raise * 2.15F;
            this.leftArm.zRot = -raise * 2.15F;
            this.rightArm.xRot = -raise * 0.45F;
            this.leftArm.xRot = -raise * 0.45F;
            this.rightLeg.xRot = 0.15F;
            this.leftLeg.xRot = 0.15F;
        } else if (animState == ZenoEntity.ANIM_DEPARTURE) {
            this.rightArm.zRot = 2.6F;
            this.leftArm.zRot = -2.6F;
            this.rightLeg.xRot = 0.0F;
            this.leftLeg.xRot = 0.0F;
        } else {
            boolean hovering = !entity.isPalaceHost() || entity.isPalacePlaying();
            float bob = hovering ? Mth.sin(ageInTicks * 0.12F) * 0.85F : 0.0F;
            this.root.y = 24.0F + bob;
            this.rightArm.zRot = 0.16F + Mth.cos(ageInTicks * 0.09F) * 0.07F;
            this.leftArm.zRot = -0.16F - Mth.cos(ageInTicks * 0.09F) * 0.07F;
            this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.45F * limbSwingAmount;
            this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 0.45F * limbSwingAmount;
            if (hovering && limbSwingAmount < 0.15F) {
                this.rightLeg.xRot = 0.22F + Mth.sin(ageInTicks * 0.11F) * 0.10F;
                this.leftLeg.xRot = 0.22F - Mth.sin(ageInTicks * 0.11F) * 0.10F;
            } else {
                this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 0.65F * limbSwingAmount;
                this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.65F * limbSwingAmount;
            }
        }
        if (animState != ZenoEntity.ANIM_NONE) {
            this.root.y = 24.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
