package com.minhphuc.weapons.client.model;

import com.minhphuc.weapons.WeaponsMod;
import com.minhphuc.weapons.entity.dbs.ShenronEntity;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Mô hình Rồng Thần phương Đông (Shenron / Siêu Rồng Thần) nhiều đốt uốn lượn 3D, có sừng hươu, râu dài và 4 chi vuốt.
 */
public class ShenronModel extends EntityModel<ShenronEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "shenron"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final List<ModelPart> segments = new ArrayList<>();

    public ShenronModel(ModelPart root) {
        this.root = root.getChild("root");
        this.head = this.root.getChild("head");
        for (int i = 0; i < 10; i++) {
            this.segments.add(this.root.getChild("seg_" + i));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partDef = mesh.getRoot();
        PartDefinition root = partDef.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.0F, -8.0F, 9.0F, 8.0F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 16).addBox(-3.5F, -2.5F, -13.0F, 7.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -48.0F, 0.0F));

        // Sừng hươu & râu dài
        head.addOrReplaceChild("antler_r", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(-3.5F, -5.0F, -2.0F, -0.3F, 0.0F, -0.25F));
        head.addOrReplaceChild("antler_l", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(3.5F, -5.0F, -2.0F, -0.3F, 0.0F, 0.25F));
        head.addOrReplaceChild("whisker_r", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-9.0F, -0.5F, -0.5F, 9.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-3.5F, -0.5F, -11.0F, 0.0F, 0.35F, 0.15F));
        head.addOrReplaceChild("whisker_l", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(0.0F, -0.5F, -0.5F, 9.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(3.5F, -0.5F, -11.0F, 0.0F, -0.35F, -0.15F));

        for (int i = 0; i < 10; i++) {
            float y = -40.0F + i * 4.5F;
            PartDefinition seg = root.addOrReplaceChild("seg_" + i, CubeListBuilder.create()
                            .texOffs(0, 16).addBox(-4.0F, -3.5F, -4.0F, 8.0F, 7.0F, 8.0F, new CubeDeformation(0.0F)),
                    PartPose.offset(0.0F, y, 0.0F));
            if (i == 2 || i == 7) {
                seg.addOrReplaceChild("limb_r", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-6.0F, 0.0F, -1.5F, 6.0F, 3.0F, 3.0F), PartPose.offset(-4.0F, 0.0F, 0.0F));
                seg.addOrReplaceChild("limb_l", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(0.0F, 0.0F, -1.5F, 6.0F, 3.0F, 3.0F), PartPose.offset(4.0F, 0.0F, 0.0F));
            }
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(ShenronEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.5F;
        this.head.xRot = Mth.sin(ageInTicks * 0.05F) * 0.08F;

        for (int i = 0; i < this.segments.size(); i++) {
            ModelPart seg = this.segments.get(i);
            float phase = ageInTicks * 0.08F - i * 0.65F;
            seg.x = Mth.sin(phase) * (3.5F + i * 0.7F);
            seg.z = Mth.cos(phase) * (3.5F + i * 0.7F);
            seg.yRot = phase;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
