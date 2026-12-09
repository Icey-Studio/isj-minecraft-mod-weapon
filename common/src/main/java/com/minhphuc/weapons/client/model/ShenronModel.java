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
 * Mô hình 3D Rồng Thần phương Đông (Shenron / Siêu Rồng Thần) chuẩn nguyên tác:
 * - Đầu rồng mõm dài, hàm dưới há miệng lộ răng nanh trắng sắc nhọn, mắt đỏ rực.
 * - Sừng hươu phân nhánh, bờm gai hai bên má & đỉnh đầu, râu dài uốn lượn 3 khúc.
 * - Thân 22 đốt cuộn vòng chữ S rộng bề thế (lưng vảy xanh/vàng + bụng kem viền đỏ) và 4 chi vuốt sắc.
 */
public class ShenronModel extends EntityModel<ShenronEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WeaponsMod.MOD_ID, "shenron"), "main");

    private static final int SEGMENT_COUNT = 22;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart whiskerR1;
    private final ModelPart whiskerR2;
    private final ModelPart whiskerL1;
    private final ModelPart whiskerL2;
    private final List<ModelPart> segments = new ArrayList<>(SEGMENT_COUNT);

    public ShenronModel(ModelPart root) {
        this.root = root.getChild("root");
        this.head = this.root.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.whiskerR1 = this.head.getChild("whisker_r1");
        this.whiskerR2 = this.whiskerR1.getChild("whisker_r2");
        this.whiskerL1 = this.head.getChild("whisker_l1");
        this.whiskerL2 = this.whiskerL1.getChild("whisker_l2");
        for (int i = 0; i < SEGMENT_COUNT; i++) {
            this.segments.add(this.root.getChild("seg_" + i));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partDef = mesh.getRoot();
        PartDefinition root = partDef.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        // === ĐẦU RỒNG ===
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Hộp sọ chính
                        .texOffs(0, 0).addBox(-6.0F, -6.0F, -9.0F, 12.0F, 8.0F, 11.0F, new CubeDeformation(0.0F))
                        // Mõm trên dài
                        .texOffs(0, 0).addBox(-4.5F, -3.5F, -17.0F, 9.0F, 5.0F, 9.0F, new CubeDeformation(0.0F))
                        // Chân mày gồ uy nghiêm
                        .texOffs(48, 0).addBox(-6.2F, -6.5F, -9.5F, 4.5F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(48, 0).addBox(1.7F, -6.5F, -9.5F, 4.5F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                        // Mắt đỏ phát sáng
                        .texOffs(0, 32).addBox(-5.8F, -4.5F, -9.4F, 3.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 32).addBox(2.8F, -4.5F, -9.4F, 3.0F, 2.5F, 1.0F, new CubeDeformation(0.0F))
                        // Răng hàm trên
                        .texOffs(8, 32).addBox(-4.0F, 1.2F, -16.6F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -58.0F, -3.0F));

        // Hàm dưới há mở lộ răng nanh
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-4.0F, 0.0F, -13.0F, 8.0F, 3.0F, 12.0F, new CubeDeformation(0.0F))
                        .texOffs(8, 32).addBox(-3.5F, -1.8F, -12.6F, 7.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 2.5F, -3.5F, 0.32F, 0.0F, 0.0F));

        // Bờm gai hai bên má & đỉnh đầu
        head.addOrReplaceChild("mane_top", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.0F, -11.0F, -4.0F, 4.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("mane_r", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-5.0F, -3.0F, -2.0F, 5.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(-6.0F, -1.5F, -1.0F, 0.0F, -0.35F, -0.25F));
        head.addOrReplaceChild("mane_l", CubeListBuilder.create()
                .texOffs(48, 0).addBox(0.0F, -3.0F, -2.0F, 5.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(6.0F, -1.5F, -1.0F, 0.0F, 0.35F, 0.25F));

        // Sừng hươu phân nhánh (phải & trái)
        PartDefinition antR = head.addOrReplaceChild("antler_r", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-1.2F, -13.0F, -1.2F, 2.4F, 13.0F, 2.4F),
                PartPose.offsetAndRotation(-4.0F, -6.0F, -2.0F, -0.35F, 0.0F, -0.28F));
        antR.addOrReplaceChild("antler_r_branch", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, 0.55F, 0.0F, -0.55F));

        PartDefinition antL = head.addOrReplaceChild("antler_l", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-1.2F, -13.0F, -1.2F, 2.4F, 13.0F, 2.4F),
                PartPose.offsetAndRotation(4.0F, -6.0F, -2.0F, -0.35F, 0.0F, 0.28F));
        antL.addOrReplaceChild("antler_l_branch", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, 0.55F, 0.0F, 0.55F));

        // Râu rồng dài uốn lượn 2 khúc
        PartDefinition wR1 = head.addOrReplaceChild("whisker_r1", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-10.0F, -0.8F, -0.8F, 10.0F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(-4.5F, 0.0F, -15.5F, 0.0F, 0.45F, 0.2F));
        wR1.addOrReplaceChild("whisker_r2", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-10.0F, -0.6F, -0.6F, 10.0F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(-9.5F, 0.0F, 0.0F, 0.0F, -0.55F, -0.35F));

        PartDefinition wL1 = head.addOrReplaceChild("whisker_l1", CubeListBuilder.create()
                .texOffs(48, 0).addBox(0.0F, -0.8F, -0.8F, 10.0F, 1.6F, 1.6F),
                PartPose.offsetAndRotation(4.5F, 0.0F, -15.5F, 0.0F, -0.45F, -0.2F));
        wL1.addOrReplaceChild("whisker_l2", CubeListBuilder.create()
                .texOffs(48, 0).addBox(0.0F, -0.6F, -0.6F, 10.0F, 1.2F, 1.2F),
                PartPose.offsetAndRotation(9.5F, 0.0F, 0.0F, 0.0F, 0.55F, 0.35F));

        // === 22 ĐỐT THÂN CUỘN VÒNG CHỮ S ===
        for (int i = 0; i < SEGMENT_COUNT; i++) {
            float taper = i >= 15 ? Math.max(0.45F, 1.0F - (i - 14) * 0.08F) : 1.0F;
            float w = 5.0F * taper;
            PartDefinition seg = root.addOrReplaceChild("seg_" + i, CubeListBuilder.create()
                            // Lưng vảy
                            .texOffs(0, 0).addBox(-w, -w * 0.85F, -3.5F, w * 2.0F, w * 1.4F, 7.0F)
                            // Bụng kem viền đỏ
                            .texOffs(0, 40).addBox(-w * 0.85F, w * 0.3F, -3.6F, w * 1.7F, w * 0.65F, 7.2F),
                    PartPose.offset(0.0F, -52.0F, 0.0F));

            // 4 chi cơ bắp với vuốt trắng sắc nhọn
            if (i == 4 || i == 13) {
                PartDefinition armR = seg.addOrReplaceChild("limb_r", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -1.5F, -2.0F, 7.0F, 3.5F, 4.0F),
                        PartPose.offsetAndRotation(-w, 0.0F, 0.0F, 0.3F, -0.3F, -0.4F));
                armR.addOrReplaceChild("claws_r", CubeListBuilder.create()
                        .texOffs(48, 16).addBox(-3.0F, -1.0F, -2.0F, 3.0F, 2.0F, 4.0F), PartPose.offset(-7.0F, 0.5F, 0.0F));

                PartDefinition armL = seg.addOrReplaceChild("limb_l", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(0.0F, -1.5F, -2.0F, 7.0F, 3.5F, 4.0F),
                        PartPose.offsetAndRotation(w, 0.0F, 0.0F, 0.3F, 0.3F, 0.4F));
                armL.addOrReplaceChild("claws_l", CubeListBuilder.create()
                        .texOffs(48, 16).addBox(0.0F, -1.0F, -2.0F, 3.0F, 2.0F, 4.0F), PartPose.offset(7.0F, 0.5F, 0.0F));
            }
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(ShenronEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float bob = Mth.sin(ageInTicks * 0.05F) * 1.2F;
        // Đầu rồng vươn cao, hơi cúi nhìn xuống người triệu hồi uy nghi
        this.head.x = 0.0F;
        this.head.y = -72.0F + bob;
        this.head.z = -14.0F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F) * 0.3F;
        this.head.xRot = 0.28F + Mth.sin(ageInTicks * 0.04F) * 0.05F;
        this.jaw.xRot = 0.26F + Mth.sin(ageInTicks * 0.07F) * 0.08F;

        // Râu uốn lượn mềm mại
        this.whiskerR1.yRot = 0.45F + Mth.sin(ageInTicks * 0.08F) * 0.18F;
        this.whiskerR2.yRot = -0.55F + Mth.cos(ageInTicks * 0.08F) * 0.22F;
        this.whiskerL1.yRot = -0.45F - Mth.sin(ageInTicks * 0.08F) * 0.18F;
        this.whiskerL2.yRot = 0.55F - Mth.cos(ageInTicks * 0.08F) * 0.22F;

        // Dáng chữ S khổng lồ: Đuôi mọc lên từ cột sáng vàng dưới đất (y=20 -> y=-80)
        for (int i = 0; i < this.segments.size(); i++) {
            ModelPart seg = this.segments.get(i);
            float t = (float) i / (float) (SEGMENT_COUNT - 1); // 0 = cổ sát đầu, 1 = chóp đuôi dưới đất
            float sway = Mth.sin(ageInTicks * 0.045F - i * 0.28F) * 1.1F;

            // Vòm cổ uốn lên cao rồi vòng chữ S rộng dần xuống đất
            if (i < 5) {
                float u = i / 4.0F;
                seg.x = -u * 7.0F + sway * 0.4F;
                seg.y = -70.0F - Mth.sin(u * (float) Math.PI * 0.7F) * 14.0F + bob * 0.6F;
                seg.z = -10.0F + u * 12.0F;
                seg.yRot = -0.35F * u;
            } else {
                float u = (i - 5) / (float) (SEGMENT_COUNT - 6); // 0..1 từ vai xuống đuôi
                // 2 vòng uốn chữ S rộng (trái -> phải -> thu về tâm cột sáng)
                float sCurve = Mth.sin(u * (float) Math.PI * 1.65F + 0.6F);
                float envelope = 1.0F - u * 0.85F;
                seg.x = sCurve * 24.0F * envelope + sway;
                seg.z = 2.0F + Mth.cos(u * (float) Math.PI * 1.4F) * 10.0F * envelope;
                seg.y = -76.0F + u * 94.0F; // Kéo dài từ -76 xuống +18 (sát mặt đất)
                seg.yRot = sCurve * 1.1F;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
