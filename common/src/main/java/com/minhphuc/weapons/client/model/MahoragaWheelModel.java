package com.minhphuc.weapons.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Model 3D Vòng Bát Chánh Mahoraga (V2 - Thanh mảnh & Chuẩn Anime):
 * - Lõi trung tâm đa giác + viên ngọc nổi.
 * - Vành tròn 32 đoạn mượt mà (bán kính 6.6 units).
 * - 8 nan hoa mảnh + cổ khuyên + 8 quả cầu chùy bo tròn cách đều 45 độ.
 */
public class MahoragaWheelModel extends Model {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("weapons", "mahoraga_wheel"), "main");

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("weapons", "textures/entity/mahoraga_wheel.png");

    public final ModelPart wheelRoot;

    public MahoragaWheelModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.wheelRoot = root.getChild("wheel_root");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition wheel = root.addOrReplaceChild("wheel_root", CubeListBuilder.create(), PartPose.ZERO);

        // 1. Lõi trung tâm (Hub): 6 khối xoay 30° tạo đĩa tròn + lõi ngọc nổi
        for (int i = 0; i < 6; i++) {
            float rad = (float) Math.toRadians(i * 30.0);
            wheel.addOrReplaceChild("hub_disc_" + i,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-1.4F, -0.425F, -0.7F, 2.8F, 0.85F, 1.4F),
                    PartPose.rotation(0.0F, rad, 0.0F));
        }
        wheel.addOrReplaceChild("hub_core_a",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-0.7F, -0.625F, -0.7F, 1.4F, 1.25F, 1.4F),
                PartPose.ZERO);
        wheel.addOrReplaceChild("hub_core_b",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-0.7F, -0.625F, -0.7F, 1.4F, 1.25F, 1.4F),
                PartPose.rotation(0.0F, (float) Math.toRadians(45.0), 0.0F));

        // 2. Vành tròn 32 đoạn mượt (R = 6.6F)
        float rimR = 6.6F;
        float segW = (float) (2.0 * rimR * Math.tan(Math.PI / 32.0) + 0.14);
        for (int i = 0; i < 32; i++) {
            double ang = i * (360.0 / 32.0);
            float rad = (float) Math.toRadians(ang);
            float rx = (float) (rimR * Math.sin(rad));
            float rz = (float) (rimR * Math.cos(rad));
            wheel.addOrReplaceChild("rim_" + i,
                    CubeListBuilder.create().texOffs(16, 0)
                            .addBox(-segW / 2.0F, -0.36F, -0.41F, segW, 0.72F, 0.82F),
                    PartPose.offsetAndRotation(rx, 0.0F, rz, 0.0F, rad, 0.0F));
        }

        // 3. 8 Nan hoa + Cổ khuyên + 8 Quả cầu bo tròn (mỗi 45 độ)
        for (int i = 0; i < 8; i++) {
            double ang = i * 45.0;
            float rad = (float) Math.toRadians(ang);
            float sx = (float) Math.sin(rad);
            float sz = (float) Math.cos(rad);

            // Nan hoa mảnh
            wheel.addOrReplaceChild("spoke_" + i,
                    CubeListBuilder.create().texOffs(32, 0)
                            .addBox(-0.26F, -0.26F, -2.65F, 0.52F, 0.52F, 5.3F),
                    PartPose.offsetAndRotation(sx * 3.95F, 0.0F, sz * 3.95F, 0.0F, rad, 0.0F));

            // Vòng khuyên cổ ngoài vành
            wheel.addOrReplaceChild("collar_" + i,
                    CubeListBuilder.create().texOffs(16, 16)
                            .addBox(-0.575F, -0.46F, -0.275F, 1.15F, 0.92F, 0.55F),
                    PartPose.offsetAndRotation(sx * 7.25F, 0.0F, sz * 7.25F, 0.0F, rad, 0.0F));

            // Thân nối ra quả cầu
            wheel.addOrReplaceChild("stem_" + i,
                    CubeListBuilder.create().texOffs(0, 32)
                            .addBox(-0.29F, -0.29F, -0.8F, 0.58F, 0.58F, 1.6F),
                    PartPose.offsetAndRotation(sx * 8.2F, 0.0F, sz * 8.2F, 0.0F, rad, 0.0F));

            // Quả cầu chùy bo tròn 3 lớp tại R = 9.65F
            float kx = sx * 9.65F;
            float kz = sz * 9.65F;
            wheel.addOrReplaceChild("knob_main_" + i,
                    CubeListBuilder.create().texOffs(16, 32)
                            .addBox(-0.725F, -0.725F, -0.725F, 1.45F, 1.45F, 1.45F),
                    PartPose.offsetAndRotation(kx, 0.0F, kz, 0.0F, rad, 0.0F));
            wheel.addOrReplaceChild("knob_x_" + i,
                    CubeListBuilder.create().texOffs(32, 16)
                            .addBox(-0.875F, -0.475F, -0.475F, 1.75F, 0.95F, 0.95F),
                    PartPose.offsetAndRotation(kx, 0.0F, kz, 0.0F, rad, 0.0F));
            wheel.addOrReplaceChild("knob_z_" + i,
                    CubeListBuilder.create().texOffs(32, 16)
                            .addBox(-0.475F, -0.475F, -0.875F, 0.95F, 0.95F, 1.75F),
                    PartPose.offsetAndRotation(kx, 0.0F, kz, 0.0F, rad, 0.0F));
            wheel.addOrReplaceChild("knob_y_" + i,
                    CubeListBuilder.create().texOffs(0, 16)
                            .addBox(-0.475F, -0.875F, -0.475F, 0.95F, 1.75F, 0.95F),
                    PartPose.offsetAndRotation(kx, 0.0F, kz, 0.0F, rad, 0.0F));
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        this.wheelRoot.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }
}
