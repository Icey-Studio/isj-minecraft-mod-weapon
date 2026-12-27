package com.minhphuc.weapons.client.renderer;

import com.minhphuc.weapons.client.ClientCinematicSkillHandler;
import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.content.tensura.DimensionalSanctuaryAbility;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CLIENT OPENGL ADDITIVE BLENDING RENDERER: TỔNG KHO KỈ XẢO ĐIỆN ẢNH 3D CHO TOÀN BỘ KỸ NĂNG
 * 1. Linh Tử Băng Hoại (Disintegration): 5 Hồi chuẩn nguyên tác Hinata (Thất sắc quang kiếm, 7 cột plasma cầu vồng, siêu quang trụ 384m, bụi vàng thăng thiên).
 * 2. Tà Khứ Vũ Thê Tử (Jacob's Ladder): Thang trời xoắn ốc 256m, 12 cánh thiên thần ảo ảnh đập cánh, thánh quang hoàng kim.
 * 3. Phép Màu Thần Linh (Purification Pillar): Trụ pha lê bát giác 180m xoay tròn, 12 tơ ánh sáng DNA, hồ thánh thủy lục giác.
 * 4. Đức Tin & Ân Sủng (Faith and Grace): Mái vòm thánh đường ánh sáng Gothic 48m che chở toàn đội.
 * 5. Bạo Thực Vương (Beelzebuth): Hắc động thôn phệ 4 tầng, đĩa bồi tụ xoay tít, 8 xúc tu hư không cào xé không gian (ổn định, giảm rung lắc).
 * 6. Long Tinh Bộc Viêm Bá (Dragon Nova): Cầu plasma Starlight hạt nhân nén cực hạn rồi bung nổ sóng xung kích cầu 72m.
 * 7. Tuyệt Diệt Tinh Tú (Megiddo): Hàng trăm thấu kính nước tầng mây hội tụ chùm tia laser mặt trời bắn tỉa dồn dập.
 * 8. Thị Thực (Seer Flesh): Nâng cấp hình dạng cũ thành cấu trúc ma nhãn 3D phát quang lập thể đa chiều bí ẩn.
 * 9. Diệt Thế Tà Tinh (Alkaid): Đại thiên thạch 36m dung nham tím rực cháy đuôi sao băng 120m.
 * 10. Cú Bắn Granit (Granite Blast): Pháo nón năng lượng siêu thanh 100m kèm 6 vòng sóng nổ Mach Rings.
 * 11. Nghịch Thời Nhất Trảm: Không gian ngưng đọng trắng đen với vệt kiếm nứt vỡ không gian tím.
 * 12. Bạt Đao Thuật Vận Tốc Ngược: 3 dư ảnh kiếm trận tốc biến tam giác.
 * 13. Đa Trùng Kết Giới: Nâng cấp hình dạng yêu thích thành 8 lớp khiên lục lăng lồng nhau xoay so le 3D cực đẹp.
 * 14. Lồng Giam Vô Hạn: Khối đa diện kim cương 20 mặt lấp lánh cầu vồng giam cầm vĩnh cửu.
 * 15. Cảm Nhận Vạn Năng: Sóng Sonar Topology Radar quét xanh ngọc.
 * 16. Uriel Defense: Tam trùng vành đai thái dương hỏa quầng hộ thân.
 * 17. Rykuzin Sinka: Bóng ma dự đoán tương lai 3D xuất hiện trước 0.5s.
 * 18. Zone Track: Chùm tử quang lượng tử 150m xuyên thủng không gian.
 * 19. Phong Sát Kĩ Năng: Vòng tròn chân không 64m quét phẳng triệt tiêu mọi kết giới.
 */
public final class ClientCinematicSkillRenderer {

    private static final ResourceLocation ENERGY_TEXTURE = ResourceLocation.fromNamespaceAndPath("weapons", "atomic_energy");

    public record ActiveSkillInstance(
            int skillId,
            UUID casterUuid,
            Vec3 center,
            Vec3 direction,
            int totalTicks,
            long startTick,
            float powerMultiplier
    ) {
        public float getAge(float partialTicks) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return -1;
            if (skillId == SkillVisualConfig.SKILL_SPATIAL_TELEPORT && direction != null && (int) Math.round(direction.x) == 3
                    && ClientCinematicSkillHandler.isWaitingForTerrain()) {
                return 0.0f;
            }
            return (float) (mc.level.getGameTime() - startTick) + partialTicks;
        }

        public boolean isExpired(float partialTicks) {
            float age = getAge(partialTicks);
            return age < 0 || age >= totalTicks;
        }
    }

    public record SkillInstanceKey(int skillId, UUID casterUuid, int blockX, int blockY, int blockZ) {
        public static SkillInstanceKey of(int skillId, UUID caster, Vec3 pos) {
            if (skillId >= SkillVisualConfig.SKILL_CQC_TECHNIQUE) {
                return new SkillInstanceKey(skillId, caster, (int) Math.round(pos.x), (int) (System.nanoTime() & 0x7FFFFFFFL), (int) Math.round(pos.z));
            }
            if (skillId == SkillVisualConfig.SKILL_MULTILAYER_BARRIER || skillId == SkillVisualConfig.SKILL_INFINITE_DRAGON_PRISON) {
                return new SkillInstanceKey(skillId, null, (int) Math.round(pos.x), (int) Math.round(pos.y), (int) Math.round(pos.z));
            }
            if (skillId == SkillVisualConfig.SKILL_SPATIAL_MARK || skillId == SkillVisualConfig.SKILL_SPATIAL_TELEPORT) {
                return new SkillInstanceKey(skillId, caster, 0, 0, 0);
            }
            return new SkillInstanceKey(skillId, caster, (int) Math.round(pos.x), (int) Math.round(pos.y), (int) Math.round(pos.z));
        }
    }

    private static final Map<SkillInstanceKey, ActiveSkillInstance> activeSkills = new ConcurrentHashMap<>();

    public static void receive(int skillId, UUID caster, Vec3 center, Vec3 dir, int durationTicks, float power) {
        if (!SkillVisualConfig.isCinematicEnabled(skillId)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        SkillInstanceKey key = SkillInstanceKey.of(skillId, caster, center);
        long startT = mc.level.getGameTime();
        Vec3 storedDir = dir;
        float storedPower = power;
        if (skillId == SkillVisualConfig.SKILL_SPATIAL_MARK) {
            int markSlot = (dir != null) ? Math.max(0, (int) Math.round(dir.y)) : 0;
            key = new SkillInstanceKey(skillId, caster, 0, markSlot, 0);
            if (dir != null && dir.z >= 0.5) {
                // Đồng bộ ngầm: giữ nguyên startTick nếu vòng trận này đã tồn tại và dọn slot cũ nếu bị dồn chỉ số
                SkillInstanceKey finalKey = key;
                java.util.Iterator<Map.Entry<SkillInstanceKey, ActiveSkillInstance>> it = activeSkills.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<SkillInstanceKey, ActiveSkillInstance> entry = it.next();
                    SkillInstanceKey k = entry.getKey();
                    if (k.skillId() == SkillVisualConfig.SKILL_SPATIAL_MARK
                            && k.casterUuid().equals(caster)
                            && entry.getValue().center().distanceToSqr(center) <= 0.5) {
                        startT = entry.getValue().startTick();
                        if (!k.equals(finalKey)) {
                            it.remove();
                        }
                    }
                }
            }
        } else if (skillId == SkillVisualConfig.SKILL_SPATIAL_TELEPORT && dir != null) {
            int mode = (int) Math.round(dir.x);
            if (mode == 2) {
                ActiveSkillInstance old = activeSkills.get(key);
                if (old != null && old.direction() != null && (int) Math.round(old.direction().x) == 2 && old.center().distanceToSqr(center) < 1.0) {
                    startT = old.startTick();
                }
            } else if (mode == 3) {
                boolean consumeMark = dir.y >= 0.5;
                if (consumeMark) {
                    // Nếu trên mặt đất đã có sẵn Ma Pháp Trận Đánh Dấu Chiến Thuật -> gộp thành 1 trận duy nhất, tránh vẽ đè
                    SkillInstanceKey markKey = new SkillInstanceKey(SkillVisualConfig.SKILL_SPATIAL_MARK, caster, 0, 0, 0);
                    ActiveSkillInstance existingMark = activeSkills.get(markKey);
                    if (existingMark != null && existingMark.center().distanceToSqr(center) <= 9.0) {
                        activeSkills.remove(markKey);
                        storedDir = new Vec3(dir.x, dir.y, 1.0); // Cờ alreadyDeployedFromMark = true
                        storedPower = existingMark.powerMultiplier();
                    }
                } else {
                    // Nếu đang dịch chuyển tới Ấn Ký Vĩnh Viễn (slot 1..5) -> giữ nguyên Ấn Ký trên mặt đất, chỉ vẽ tia sáng đến
                    for (int slot = 1; slot <= 5; slot++) {
                        SkillInstanceKey anchorKey = new SkillInstanceKey(SkillVisualConfig.SKILL_SPATIAL_MARK, caster, 0, slot, 0);
                        ActiveSkillInstance existingAnchor = activeSkills.get(anchorKey);
                        if (existingAnchor != null && existingAnchor.center().distanceToSqr(center) <= 9.0) {
                            storedDir = new Vec3(dir.x, dir.y, 2.0); // skipGroundCircle = true
                            storedPower = existingAnchor.powerMultiplier();
                            break;
                        }
                    }
                }
            }
        }
        if (skillId == SkillVisualConfig.SKILL_INFINITE_DRAGON_PRISON) {
            ActiveSkillInstance existing = activeSkills.get(key);
            if (existing != null && !existing.isExpired(0f) && existing.center().distanceToSqr(center) <= 2.0D) {
                startT = mc.level.getGameTime() - 20L; // Giữ vòm 3D ổn định không nhấp nháy animation bung lại
            }
        }
        activeSkills.put(key, new ActiveSkillInstance(
                skillId, caster, center, storedDir, durationTicks, startT, storedPower
        ));
    }

    public static void stop(int skillId) {
        activeSkills.entrySet().removeIf(entry -> entry.getKey().skillId() == skillId);
    }

    public static void stop(int skillId, Vec3 pos) {
        if (pos == null || pos.lengthSqr() < 0.01) {
            stop(skillId);
            return;
        }
        activeSkills.entrySet().removeIf(entry -> {
            if (entry.getKey().skillId() != skillId) return false;
            return entry.getValue().center().distanceToSqr(pos) <= 64.0;
        });
    }

    public static void triggerImpact(int skillId, Vec3 impactPos) {
        // Impact hook
    }

    public static void reset() {
        activeSkills.clear();
    }

    public static boolean isLookingAtDimensionalGate(net.minecraft.world.entity.player.Player player) {
        if (player == null || activeSkills.isEmpty()) return false;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        for (ActiveSkillInstance instance : activeSkills.values()) {
            if (instance.skillId() != SkillVisualConfig.SKILL_DIMENSIONAL_SANCTUARY) continue;
            if (instance.isExpired(0f)) continue;

            Vec3 gateCenter = instance.center().add(0, 2.35, 0);
            double dist = eye.distanceTo(gateCenter);
            if (dist > 9.0) continue;
            if (dist < 1.8) return true;

            Vec3 toGate = gateCenter.subtract(eye);
            double proj = toGate.dot(look);
            if (proj < 0) continue;

            Vec3 closest = eye.add(look.scale(proj));
            double horizErr = Math.hypot(closest.x - gateCenter.x, closest.z - gateCenter.z);
            double vertErr = Math.abs(closest.y - gateCenter.y);
            if (horizErr <= 2.3 && vertErr <= 2.9) {
                return true;
            }
        }
        return false;
    }

    public static boolean isInsidePrison(Vec3 pos) {
        if (activeSkills.isEmpty() || pos == null) return false;
        for (ActiveSkillInstance instance : activeSkills.values()) {
            if (instance.skillId() == SkillVisualConfig.SKILL_INFINITE_DRAGON_PRISON && !instance.isExpired(0f)) {
                Vec3 c = instance.center();
                float r = instance.powerMultiplier() > 0.1f ? instance.powerMultiplier() : 12.0f;
                Vec3 params = instance.direction();
                float h = (params != null && params.x >= r) ? (float) params.x : r;
                float skirt = (params != null && params.y >= 1.0) ? (float) params.y : 4.0f;

                double dx = pos.x - c.x;
                double dz = pos.z - c.z;
                double horizDist = Math.hypot(dx, dz);
                double dy = pos.y - c.y;

                double normDist;
                if (dy >= 0.0D) {
                    normDist = Math.hypot(horizDist / r, dy / h);
                } else if (dy >= -skirt) {
                    normDist = horizDist / r;
                } else {
                    normDist = 2.0D;
                }
                if (normDist <= 1.05D) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int getPrisonRoofY(int x, int z) {
        if (activeSkills.isEmpty()) return Integer.MIN_VALUE;
        int maxRoof = Integer.MIN_VALUE;
        for (ActiveSkillInstance instance : activeSkills.values()) {
            if (instance.skillId() == SkillVisualConfig.SKILL_INFINITE_DRAGON_PRISON && !instance.isExpired(0f)) {
                Vec3 c = instance.center();
                float r = instance.powerMultiplier() > 0.1f ? instance.powerMultiplier() : 12.0f;
                Vec3 params = instance.direction();
                float h = (params != null && params.x >= r) ? (float) params.x : r;

                double dx = (x + 0.5) - c.x;
                double dz = (z + 0.5) - c.z;
                double distSq = dx * dx + dz * dz;
                if (distSq <= r * r) {
                    double normR = Math.sqrt(distSq) / r;
                    double roof = c.y + h * Math.sqrt(Math.max(0.0, 1.0 - normR * normR));
                    maxRoof = Math.max(maxRoof, (int) Math.ceil(roof));
                }
            }
        }
        return maxRoof;
    }

    public static void render(PoseStack matrices, Camera camera, float tickDelta) {
        ClientMagiculeAuraRenderer.render(matrices, camera, tickDelta);
        if (activeSkills.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camPos = camera.getPosition();
        AtomicRenderer.ensureEnergyTexture();

        // Dọn dẹp các instance đã hết hạn
        activeSkills.entrySet().removeIf(entry -> entry.getValue().isExpired(tickDelta));

        Vec3 camLook = mc.player != null ? mc.player.getViewVector(tickDelta) : null;

        for (ActiveSkillInstance instance : activeSkills.values()) {
            float age = instance.getAge(tickDelta);
            if (age < 0 || age >= instance.totalTicks()) continue;

            double dx = instance.center().x - camPos.x;
            double dy = instance.center().y - camPos.y;
            double dz = instance.center().z - camPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;

            // 1. Distance Culling: Bỏ qua nếu cách xa hơn 320m
            if (distSq > 320.0 * 320.0) continue;

            // 2. Camera Backface / Frustum Culling:
            // Nếu người chơi nhìn hướng ngược lại hoàn toàn với chiêu thức
            // và khoảng cách đủ xa (> 20m) để không rơi vào rìa màn hình
            if (camLook != null && distSq > 400.0) {
                double invDist = 1.0 / Math.sqrt(distSq);
                double dot = (dx * camLook.x + dy * camLook.y + dz * camLook.z) * invDist;
                if (dot < -0.38) {
                    continue; // Culled! Bỏ qua lệnh vẽ, tiết kiệm GPU cực lớn!
                }
            }

            if (instance.skillId() == SkillVisualConfig.SKILL_NAKIME_SHOJI) {
                ClientNakimeShojiRenderer.render(matrices, camPos, instance, age);
                continue;
            }

            renderSingleSkill(matrices, camPos, instance, age);
        }
    }

    private static void renderSingleSkill(PoseStack matrices, Vec3 camPos, ActiveSkillInstance skill, float age) {
        Vec3 pos = skill.center();
        matrices.pushPose();
        matrices.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ENERGY_TEXTURE);

        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            Matrix4f mat = matrices.last().pose();

            switch (skill.skillId()) {
                case SkillVisualConfig.SKILL_DISINTEGRATION -> renderDisintegration(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_JACOBS_LADDER -> renderJacobsLadder(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_PURIFICATION_PILLAR -> renderPurificationPillar(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_FAITH_AND_GRACE -> renderFaithAndGrace(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_BEELZEBUTH -> renderBeelzebuth(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_DRAGON_NOVA -> renderDragonNova(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_EXTINCTION_STARS -> renderMegiddo(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_SEER_FLESH -> renderSeerFlesh(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_SPATIAL_MARK, SkillVisualConfig.SKILL_SPATIAL_TELEPORT -> renderSpatialMagicCircle(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_GRANITE_BLAST -> renderGraniteBlast(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_REVERSE_TIME_SLASH -> renderReverseTimeSlash(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_REVERSE_VELOCITY_IAI -> renderReverseVelocityIai(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_INFINITE_DRAGON_PRISON -> renderDragonPrison(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_MULTILAYER_BARRIER -> renderMultilayerBarrier(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_UNIVERSAL_SENSE -> renderUniversalSense(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_URIEL_DEFENSE -> renderUrielDefense(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_RYKUZIN_SINKA -> renderRykuzinSinka(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_ZONE_TRACK -> renderZoneTrack(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_NULLIFICATION -> renderNullification(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_HELLFLARE -> renderHellflare(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_PRIMORDIAL_DEMON -> renderPrimordialDemon(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_DIMENSIONAL_SANCTUARY -> renderDimensionalGate(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_SPIRITRON_OUTBURST -> renderSpiritronOutburst(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_CHROMATIC_PILLAR -> renderChromaticPillar(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_CQC_TECHNIQUE -> renderCqcTechnique(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_DEAD_END_RAINBOW -> renderDeadEndRainbow(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_HINATA_THOUGHT_ACCEL -> renderHinataThoughtAccel(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_DEMON_LORD_HAKI -> renderDemonLordHaki(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_VELDORA_TEMPEST_CANNON -> renderVeldoraTempestCannon(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_CHAOS_STAR_BUSTER -> renderChaosStarBuster(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_WHITE_FLAME -> renderWhiteFlame(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_UZUMAKI -> renderUzumaki(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_TAKAMURA_SLASH -> renderTakamuraSlash(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_MAHITO_DOMAIN -> renderMahitoDomain(mesh, mat, skill, age);
                case SkillVisualConfig.SKILL_BLACK_LIGHTNING -> renderBlackLightning(mesh, mat, skill, age);
            }

            var built = mesh.build();
            if (built != null) {
                BufferUploader.drawWithShader(built);
            }

            // Pass 2: Non-additive (GL_ONE_MINUS_SRC_ALPHA) cho lõi đen tuyền của Hắc Lôi Giông & vòm/bàn tay đặc của Lãnh Địa Mahito
            if (skill.skillId() == SkillVisualConfig.SKILL_BLACK_LIGHTNING
                    || skill.skillId() == SkillVisualConfig.SKILL_MAHITO_DOMAIN) {
                RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                var solidMesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                if (skill.skillId() == SkillVisualConfig.SKILL_BLACK_LIGHTNING) {
                    renderBlackLightningSolid(solidMesh, mat, skill, age);
                } else {
                    renderMahitoDomainSolid(solidMesh, mat, skill, age);
                }
                var solidBuilt = solidMesh.build();
                if (solidBuilt != null) {
                    BufferUploader.drawWithShader(solidBuilt);
                }
            }
        } finally {
            matrices.popPose();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }
    }

    // =========================================================================
    // 1. LINH TỬ BĂNG HOẠI (DISINTEGRATION - 5 HỒI & MA TRẬN VÒNG TRÒN XẾP CHỒNG NHAU)
    // =========================================================================
    private static void renderDisintegration(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float rMax = 18.0f * skill.powerMultiplier(); // Bán kính mở rộng lên 18m
        float hMax = 384.0f; // Cột quang xuyên thẳng tầng bình lưu

        // Hồi 1 & 2 (0 -> 48t): 3 Tầng Vòng Tròn Ma Thuật Tròn Mượt (Thay thế đa giác thô)
        if (age < 48.0f) {
            float progress = Math.min(1.0f, age / 26.0f);
            float curR = rMax * progress;

            float[] ringHeights = {0.08f, 3.6f, 7.2f};
            float[] ringRadii = {curR, curR * 0.78f, curR * 0.56f};
            for (int c = 0; c < ringHeights.length; c++) {
                float y = ringHeights[c];
                float r = ringRadii[c];
                float rot = (c % 2 == 0 ? 1 : -1) * (age * (0.04f + c * 0.01f));
                int color = (c % 2 == 0) ? 0xFFEA00 : 0xFFD700;
                // Vành tròn đồng tâm mượt mà
                ring(v, m, y, r, 0.32f, color, 0.90f * progress);
                ring(v, m, y, r * 0.86f, 0.16f, 0xFFFFFF, 0.75f * progress);

                // Cổ ngữ hình sao 6 cánh & 8 cánh mảnh xoay đều bên trong vòng tròn
                int pts = (c == 1) ? 8 : 6;
                int step = (c == 1) ? 3 : 2;
                for (int st = 0; st < pts; st++) {
                    double a1 = st * (Math.PI * 2.0 / pts) + rot;
                    double a2 = (st + step) * (Math.PI * 2.0 / pts) + rot;
                    Vec3 sp1 = new Vec3(Math.cos(a1) * r * 0.85, y, Math.sin(a1) * r * 0.85);
                    Vec3 sp2 = new Vec3(Math.cos(a2) * r * 0.85, y, Math.sin(a2) * r * 0.85);
                    stroke(v, m, sp1, sp2, 0.10f, 0.75f * progress, 0xFFF59D);
                }
            }

            // 8 Sợi tia sáng thánh vực mảnh nối 3 tầng vòng tròn
            if (age >= 12.0f) {
                float cageProg = Math.min(1.0f, (age - 12.0f) / 20.0f);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI * 2.0 / 8.0;
                    Vec3 bot = new Vec3(Math.cos(a) * curR, 0.08, Math.sin(a) * curR);
                    Vec3 top = new Vec3(Math.cos(a) * ringRadii[2], ringHeights[2] + 32.0f * cageProg, Math.sin(a) * ringRadii[2]);
                    stroke(v, m, bot, top, 0.14f, 0.65f * cageProg, 0xFFEA00);
                }
            }
        }
        // Hồi 3 (48 -> 72t): Thất Kiếm Trảm Không (7 Vệt chém Thất Sắc rạch trời vẽ Thất Tinh Trận)
        if (age >= 38.0f && age < 80.0f) {
            float slashProgress = Math.min(1.0f, (age - 38.0f) / 24.0f);
            int[] rainbowColors = {0xFF1744, 0xFF9100, 0xFFEA00, 0x00E676, 0x00E5FF, 0x2979FF, 0xD500F9};
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2.0 / 7.0 + age * 0.02;
                Vec3 p1 = new Vec3(Math.cos(a) * (rMax * 1.8), 85.0 - slashProgress * 45.0, Math.sin(a) * (rMax * 1.8));
                Vec3 p2 = new Vec3(Math.cos(a + Math.PI) * (rMax * 0.4), 8.0, Math.sin(a + Math.PI) * (rMax * 0.4));
                stroke(v, m, p1, p2, 0.35f, 0.95f, rainbowColors[i]);
            }
        }
        // Hồi 4 (72 -> 100t): Thất Sắc Hợp Nhất & Siêu Quang Trụ Diệt Nguyên Tử 384m (32-Sided Smooth GPU Cylinder)
        if (age >= 68.0f && age < 105.0f) {
            float beamProg = Math.min(1.0f, (age - 68.0f) / 10.0f);
            float fade = (age < 95.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 95.0f) / 10.0f);

            // 1. Cột lõi siêu năng lượng trắng chói lòa xóa sạch nguyên tử
            cylinder(v, m, rMax * 0.45f * beamProg, hMax, 0.98f * fade, 0xFFFFFF, age);
            // 2. Vỏ quang trụ vàng kim rực rỡ
            cylinder(v, m, rMax * 0.85f * beamProg, hMax, 0.75f * fade, 0xFFEA00, age + 5);
            // 3. Vầng hào quang Thất Sắc cầu vồng đa tầng
            cylinder(v, m, rMax * 1.35f * beamProg, hMax, 0.35f * fade, 0x00E5FF, age + 10);

            // 12 Đĩa sóng xung kích giáng lâm dồn dập từ trời cao
            for (int k = 0; k < 4; k++) {
                float ringY = ((age * 4.5f + k * 18.0f) % 65.0f);
                float ringR = rMax * (1.0f + (65.0f - ringY) / 65.0f * 0.6f);
                ring(v, m, ringY, ringR, 0.45f, 0xFFEA00, fade * 0.85f);
            }
        }
        // Hồi 5 (96 -> 125t): Tinh thể bụi vàng thăng thiên (Golden Spiritron Ascension)
        if (age >= 96.0f) {
            float spiritFade = (float) Math.max(0.0, 1.0 - (age - 96.0f) / 29.0f);
            for (int s = 0; s < 48; s++) {
                double a = s * 0.61803398875 * Math.PI * 2.0;
                double dist = (s % 5) * (rMax / 5.0) + (age - 96.0f) * 0.15;
                double spY = ((age - 96.0f) * 2.5 + s * 1.8) % 55.0;
                billboardDisc(v, m, new Vec3(Math.cos(a) * dist, spY, Math.sin(a) * dist), 0.45f, 0xFFD700, spiritFade * 0.8f);
            }
        }
    }



    // =========================================================================
    // 2. TÀ KHỨ VŨ THÊ TỬ (JACOB'S LADDER - SPIRAL STAIRWAY & 12 ANGEL WINGS)
    // =========================================================================
    private static void renderJacobsLadder(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float h = 256.0f;
        float fade = (age < skill.totalTicks() - 12) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 12.0f);

        // 1. Tụ đại ma trận thánh trên bầu trời (Y = 42m)
        float skyY = 42.0f;
        float chargeProg = Math.min(1.0f, age / 12.0f);
        ring(v, m, skyY, 14.0f * chargeProg, 0.45f, 0xFFD700, 0.90f * fade);
        ring(v, m, skyY, 9.5f * chargeProg, 0.35f, 0x00E5FF, 0.85f * fade);
        for (int s = 0; s < 6; s++) {
            double a1 = s * (Math.PI / 3.0) + age * 0.05;
            double a2 = a1 + (Math.PI * 2.0 / 3.0);
            stroke(v, m,
                    new Vec3(Math.cos(a1) * 13.5 * chargeProg, skyY, Math.sin(a1) * 13.5 * chargeProg),
                    new Vec3(Math.cos(a2) * 13.5 * chargeProg, skyY, Math.sin(a2) * 13.5 * chargeProg),
                    0.25f, 0.85f * fade, 0xFFFFFF);
        }

        // 2. Giáng 1 đại quang trụ thánh thiên bắn thẳng từ trên trời xuống (từ Tick 10 trở đi)
        if (age >= 10.0f) {
            float beamProg = Math.min(1.0f, (age - 10.0f) / 6.0f);
            cylinder(v, m, 3.8f * beamProg, h, 0.95f * fade, 0xFFFFFF, age);
            cylinder(v, m, 7.2f * beamProg, h, 0.65f * fade, 0xFFEA00, age + 4);
            cylinder(v, m, 11.5f * beamProg, h, 0.32f * fade, 0x00E5FF, age + 8);

            // 3 Vòng sóng xung kích lan tỏa trên mặt đất khi cột sáng chạm đất
            for (int k = 0; k < 3; k++) {
                float waveR = ((age - 10.0f) * 1.4f + k * 7.5f) % 22.0f;
                float waveAlpha = (1.0f - waveR / 22.0f) * fade * 0.85f;
                ring(v, m, 0.15f + k * 0.08f, waveR, 0.45f, 0xFFD700, waveAlpha);
            }
        }
    }

    // =========================================================================
    // 3. PHÉP MÀU THẦN LINH (PURIFICATION PILLAR - OCTAGONAL CRYSTAL & SACRED POOL)
    // =========================================================================
    private static void renderPurificationPillar(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float r = 20.0f * skill.powerMultiplier();
        float h = 180.0f;
        float fade = (age < skill.totalTicks() - 15) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 15.0f);

        // 1. Hồ thánh thủy lục giác phản xạ sóng gợn trên mặt đất
        for (int i = 0; i < 3; i++) {
            float poolR = ((age * 1.5f + i * 6.0f) % r);
            float poolAlpha = (1.0f - poolR / r) * fade * 0.75f;
            renderHexagonRing(v, m, 0.06f + i * 0.04f, poolR, 0.35f, 0x76FF03, poolAlpha, age * 0.02f);
        }

        // 2. Trụ pha lê bát giác 3D xoay tròn
        cylinder(v, m, 5.0f, h, 0.92f * fade, 0xFFFFFF, age);
        cylinder(v, m, 9.5f, h, 0.65f * fade, 0x76FF03, age + 5);
        cylinder(v, m, 15.0f, h, 0.30f * fade, 0x00E676, age + 10);

        // 3. 12 Sợi tơ ánh sáng bạc DNA xoắn quanh thân trụ
        for (int i = 0; i < 6; i++) {
            double a1 = i * Math.PI / 3.0 + age * 0.05;
            double a2 = a1 + Math.PI;
            for (int k = 0; k < 12; k++) {
                double y1 = k * (h / 12.0);
                double y2 = (k + 1) * (h / 12.0);
                Vec3 p1 = new Vec3(Math.cos(a1 + k * 0.4) * 9.8, y1, Math.sin(a1 + k * 0.4) * 9.8);
                Vec3 p2 = new Vec3(Math.cos(a1 + (k + 1) * 0.4) * 9.8, y2, Math.sin(a1 + (k + 1) * 0.4) * 9.8);
                stroke(v, m, p1, p2, 0.15f, 0.85f * fade, 0xFFFFFF);
            }
        }
    }



    // =========================================================================
    // 4. ĐỨC TIN & ÂN SỦNG (FAITH AND GRACE - 3D GRAND CATHEDRAL OF LIGHT)
    // =========================================================================
    private static void renderFaithAndGrace(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float r = 48.0f * skill.powerMultiplier();
        float h = 38.0f;
        float fade = (age < skill.totalTicks() - 15) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 15.0f);

        // 1. Hồ thánh quang trên sàn đất
        for (int i = 0; i < 4; i++) {
            float poolR = ((age * 1.8f + i * 12.0f) % r);
            float poolAlpha = (1.0f - poolR / r) * fade * 0.65f;
            renderHexagonRing(v, m, 0.08f, poolR, 0.45f, 0xFFD700, poolAlpha, age * 0.015f);
        }

        // 2. 4 Tháp chuông quang trụ thánh đường ở 4 góc chính (North, South, East, West) cao 38m
        float[] spireX = {r * 0.72f, -r * 0.72f, 0, 0};
        float[] spireZ = {0, 0, r * 0.72f, -r * 0.72f};
        for (int sp = 0; sp < 4; sp++) {
            cylinderOffset(v, m, spireX[sp], spireZ[sp], 1.4f, h, fade * 0.85f, 0xFFD700);
            cylinderOffset(v, m, spireX[sp], spireZ[sp], 0.6f, h + 6.0f, fade * 0.95f, 0xFFFFFF); // Mũi chóp nhọn
        }

        // 3. Vòm Gothic nối các tháp chuông
        for (int sp = 0; sp < 4; sp++) {
            int nextSp = (sp + 1) % 4;
            Vec3 p1 = new Vec3(spireX[sp], h * 0.75, spireZ[sp]);
            Vec3 p2 = new Vec3(spireX[nextSp], h * 0.75, spireZ[nextSp]);
            Vec3 apexArch = new Vec3((spireX[sp] + spireX[nextSp]) * 0.5, h, (spireZ[sp] + spireZ[nextSp]) * 0.5);
            stroke(v, m, p1, apexArch, 0.35f, fade * 0.80f, 0xFFD700);
            stroke(v, m, apexArch, p2, 0.35f, fade * 0.80f, 0xFFD700);
        }

        // 4. Mái vòm thánh đường ánh sáng Gothic
        int ribs = 12;
        for (int i = 0; i < ribs; i++) {
            double a = i * Math.PI * 2.0 / ribs;
            Vec3 base = new Vec3(Math.cos(a) * r, 0.1, Math.sin(a) * r);
            Vec3 mid = new Vec3(Math.cos(a) * (r * 0.75), h * 0.65, Math.sin(a) * (r * 0.75));
            Vec3 top = new Vec3(0, h, 0);
            stroke(v, m, base, mid, 0.28f, 0.75f * fade, 0xFF4081);
            stroke(v, m, mid, top, 0.28f, 0.85f * fade, 0xFFD700);
        }

        // 5. Thập Tự Giá Thánh Quang và Vòng Nhẫn Hào Quang trên đỉnh mái vòm
        ring(v, m, h, 6.5f, 0.40f, 0xFFD700, 0.95f * fade);
        ring(v, m, h + 2.5f, 3.8f, 0.30f, 0xFFFFFF, 0.98f * fade);
        // Thập tự giá
        stroke(v, m, new Vec3(0, h - 1.0, 0), new Vec3(0, h + 8.0, 0), 0.35f, fade * 0.98f, 0xFFFFFF);
        stroke(v, m, new Vec3(-3.0, h + 5.0, 0), new Vec3(3.0, h + 5.0, 0), 0.35f, fade * 0.98f, 0xFFFFFF);

        // 6. Vũ điệu lông vũ thánh quang và hạt thánh giá rơi lơ lửng bên trong
        for (int f = 0; f < 24; f++) {
            double fa = f * 1.618 * Math.PI * 2.0;
            double fDist = (f % 6) * (r / 6.5);
            double fy = ((age * 0.8f + f * 3.5f) % h);
            billboardDisc(v, m, new Vec3(Math.cos(fa) * fDist, h - fy, Math.sin(fa) * fDist), 0.55f, 0xFFFFFF, fade * 0.85f);
        }
    }

    // =========================================================================
    // 5. BẠO THỰC VƯƠNG (BEELZEBUTH - ANIME TORNADO & HORIZONTAL CONICAL VOID MAW)
    // =========================================================================
    private static void renderBeelzebuth(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float mult = skill.powerMultiplier() > 0.1f ? skill.powerMultiplier() : 1.0f;
        float fade = (age < 8.0f) ? (age / 8.0f) : ((age < skill.totalTicks() - 12) ? 1.0f : Math.max(0.0f, (skill.totalTicks() - age) / 12.0f));
        int op = (int) (fade * 220.0f);

        Vec3 dir = skill.direction();
        boolean isHorizontalFunnel = (dir != null && Math.abs(dir.y) < 0.92D && dir.lengthSqr() > 1e-4);

        if (isHorizontalFunnel) {
            // HÌNH THÁI 2: HẮC ĐỘNG THÔN PHỆ (PHỄU HƯ KHÔNG VƯƠN NGANG TỪ TAY)
            Vec3 f = dir.normalize();
            Vec3 tempUp = Math.abs(f.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 r = f.cross(tempUp).normalize();
            Vec3 u = r.cross(f).normalize();

            float len = 38.0f * mult;
            float rBase = 1.2f * mult;
            float rMouth = 14.0f * mult;
            int slices = 16;
            int segments = 16;

            // 1. Thân phễu xoắn ốc tím thẫm vươn dài theo hướng nhìn
            for (int s = 0; s < slices; s++) {
                float t0 = (float) s / slices;
                float t1 = (float) (s + 1) / slices;
                float d0 = t0 * len;
                float d1 = t1 * len;

                float rad0 = (rBase + t0 * (rMouth - rBase)) * (1.0f + 0.08f * (float) Math.sin(t0 * 10.0f + age * 0.25f));
                float rad1 = (rBase + t1 * (rMouth - rBase)) * (1.0f + 0.08f * (float) Math.sin(t1 * 10.0f + age * 0.25f));

                float rot0 = age * 0.18f + s * 0.12f;
                float rot1 = age * 0.18f + (s + 1) * 0.12f;

                for (int seg = 0; seg < segments; seg++) {
                    double a00 = rot0 + (seg * 2.0 * Math.PI / segments);
                    double a01 = rot0 + ((seg + 1) * 2.0 * Math.PI / segments);
                    double a10 = rot1 + (seg * 2.0 * Math.PI / segments);
                    double a11 = rot1 + ((seg + 1) * 2.0 * Math.PI / segments);

                    Vec3 p00 = f.scale(d0).add(r.scale(Math.cos(a00) * rad0)).add(u.scale(Math.sin(a00) * rad0));
                    Vec3 p01 = f.scale(d0).add(r.scale(Math.cos(a01) * rad0)).add(u.scale(Math.sin(a01) * rad0));
                    Vec3 p10 = f.scale(d1).add(r.scale(Math.cos(a10) * rad1)).add(u.scale(Math.sin(a10) * rad1));
                    Vec3 p11 = f.scale(d1).add(r.scale(Math.cos(a11) * rad1)).add(u.scale(Math.sin(a11) * rad1));

                    int col = (seg % 2 == 0) ? 0x2A0845 : 0x4A148C;
                    if ((s + seg) % 3 == 0) col = 0x6A1B9A;
                    quad(v, m, p00, p01, p11, p10, col, op);
                }
            }

            // 2. 4 Dải ruy băng xoắn ốc lam ngọc quấn quanh thân phễu
            int ribbonSteps = 28;
            for (int rIdx = 0; rIdx < 4; rIdx++) {
                double startAngle = rIdx * (Math.PI / 2.0);
                for (int step = 0; step < ribbonSteps; step++) {
                    float ta = (float) step / ribbonSteps;
                    float tb = (float) (step + 1) / ribbonSteps;
                    float da = ta * len;
                    float db = tb * len;

                    double thetaA = startAngle + (ta * 2.2 * Math.PI * 2.0) - (age * 0.22);
                    double thetaB = startAngle + (tb * 2.2 * Math.PI * 2.0) - (age * 0.22);

                    float ra = (rBase + ta * (rMouth - rBase)) + 0.8f + 0.4f * (float) Math.sin(ta * 8.0f + age * 0.3f);
                    float rb = (rBase + tb * (rMouth - rBase)) + 0.8f + 0.4f * (float) Math.sin(tb * 8.0f + age * 0.3f);

                    Vec3 pa = f.scale(da).add(r.scale(Math.cos(thetaA) * ra)).add(u.scale(Math.sin(thetaA) * ra));
                    Vec3 pb = f.scale(db).add(r.scale(Math.cos(thetaB) * rb)).add(u.scale(Math.sin(thetaB) * rb));

                    stroke(v, m, pa, pb, 0.55f, fade * 0.95f, 0x00E5FF);
                    stroke(v, m, pa.add(f.scale(0.2)), pb.add(f.scale(0.2)), 0.30f, fade * 0.98f, 0xE0F7FA);
                }
            }

            // 3. Vành Miệng Phễu Hư Không Phát Quang Lam Sáng (Glowing Cyan Open Mouth Rim)
            Vec3 mouthCenter = f.scale(len);
            for (int seg = 0; seg < 24; seg++) {
                double a0 = (seg * 2.0 * Math.PI / 24);
                double a1 = ((seg + 1) * 2.0 * Math.PI / 24);

                Vec3 ma0 = mouthCenter.add(r.scale(Math.cos(a0) * rMouth)).add(u.scale(Math.sin(a0) * rMouth));
                Vec3 ma1 = mouthCenter.add(r.scale(Math.cos(a1) * rMouth)).add(u.scale(Math.sin(a1) * rMouth));
                stroke(v, m, ma0, ma1, 0.75f, fade * 0.98f, 0x00E5FF);

                Vec3 maOuter0 = mouthCenter.add(r.scale(Math.cos(a0) * (rMouth + 1.2f))).add(u.scale(Math.sin(a0) * (rMouth + 1.2f)));
                Vec3 maOuter1 = mouthCenter.add(r.scale(Math.cos(a1) * (rMouth + 1.2f))).add(u.scale(Math.sin(a1) * (rMouth + 1.2f)));
                stroke(v, m, maOuter0, maOuter1, 0.45f, fade * 0.90f, 0x80DEEA);
            }

            // 4. Các luồng tia hút thực thể bay thẳng vào miệng phễu
            for (int k = 0; k < 12; k++) {
                double a = k * (Math.PI / 6.0) + (age * 0.08);
                float inDist = ((age * 1.5f + k * 2.5f) % 16.0f);
                Vec3 startPt = mouthCenter.add(f.scale(16.0f - inDist)).add(r.scale(Math.cos(a) * (rMouth * 0.9f))).add(u.scale(Math.sin(a) * (rMouth * 0.9f)));
                Vec3 endPt = startPt.add(f.scale(-2.5));
                stroke(v, m, startPt, endPt, 0.35f, fade * 0.85f, 0x00FFFF);
            }
            return;
        }

        // HÌNH THÁI 1: VỰC TOÀN HƯ KHÔNG (CỘT LỐC XOÁY BÃO TỐ THẲNG ĐỨNG 42M)
        float h = 42.0f * mult;

        // 1. Sóng gợn nước xoáy dưới mặt hồ / đại dương (Base Concentric Water Ripple Rings)
        for (int i = 0; i < 4; i++) {
            float rippleR = ((age * 2.2f + i * 5.0f) % (20.0f * mult));
            float rippleAlpha = (1.0f - rippleR / (20.0f * mult)) * fade * 0.85f;
            ring(v, m, 0.10f + i * 0.04f, rippleR, 0.45f, 0x00E5FF, rippleAlpha);
        }

        // 2. Lõi Lốc Xoáy Hư Không Tím Đen Khổng Lồ
        int slices = 16;
        int segments = 16;
        float baseR = 3.8f * mult;
        float topR = 13.5f * mult;

        for (int s = 0; s < slices; s++) {
            float t0 = (float) s / slices;
            float t1 = (float) (s + 1) / slices;
            float y0 = t0 * h;
            float y1 = t1 * h;

            float r0 = (baseR + t0 * (topR - baseR)) * (1.0f + 0.08f * (float) Math.sin(t0 * 10.0f + age * 0.25f));
            float r1 = (baseR + t1 * (topR - baseR)) * (1.0f + 0.08f * (float) Math.sin(t1 * 10.0f + age * 0.25f));

            float rot0 = age * 0.15f + t0 * 1.2f;
            float rot1 = age * 0.15f + t1 * 1.2f;

            for (int seg = 0; seg < segments; seg++) {
                double a00 = rot0 + (seg * 2.0 * Math.PI / segments);
                double a01 = rot0 + ((seg + 1) * 2.0 * Math.PI / segments);
                double a10 = rot1 + (seg * 2.0 * Math.PI / segments);
                double a11 = rot1 + ((seg + 1) * 2.0 * Math.PI / segments);

                float x00 = (float) Math.cos(a00) * r0;
                float z00 = (float) Math.sin(a00) * r0;
                float x01 = (float) Math.cos(a01) * r0;
                float z01 = (float) Math.sin(a01) * r0;

                float x10 = (float) Math.cos(a10) * r1;
                float z10 = (float) Math.sin(a10) * r1;
                float x11 = (float) Math.cos(a11) * r1;
                float z11 = (float) Math.sin(a11) * r1;

                int col = (seg % 2 == 0) ? 0x2A0845 : 0x4A148C;
                if ((s + seg) % 3 == 0) col = 0x6A1B9A;
                quad(v, m, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, col, op);
            }
        }

        cylinder(v, m, baseR * 0.6f, h, 0.95f * fade, 0x0E0018, age);

        // 3. 4 Dải Ruy Băng Nước Xoáy Màu Lam Ngọc
        int ribbonSteps = 32;
        for (int rIdx = 0; rIdx < 4; rIdx++) {
            double startAngle = rIdx * (Math.PI / 2.0);
            for (int step = 0; step < ribbonSteps; step++) {
                float ta = (float) step / ribbonSteps;
                float tb = (float) (step + 1) / ribbonSteps;
                float ya = ta * h;
                float yb = tb * h;

                double thetaA = startAngle + (ta * 2.4 * Math.PI * 2.0) - (age * 0.22);
                double thetaB = startAngle + (tb * 2.4 * Math.PI * 2.0) - (age * 0.22);

                float ra = (baseR + ta * (topR - baseR)) + 1.2f + 0.5f * (float) Math.sin(ta * 8.0f + age * 0.3f);
                float rb = (baseR + tb * (topR - baseR)) + 1.2f + 0.5f * (float) Math.sin(tb * 8.0f + age * 0.3f);

                Vec3 pa = new Vec3(Math.cos(thetaA) * ra, ya, Math.sin(thetaA) * ra);
                Vec3 pb = new Vec3(Math.cos(thetaB) * rb, yb, Math.sin(thetaB) * rb);

                stroke(v, m, pa, pb, 0.65f, fade * 0.95f, 0x00E5FF);
                stroke(v, m, pa.add(0, 0.25, 0), pb.add(0, 0.25, 0), 0.35f, fade * 0.98f, 0xE0F7FA);
            }
        }

        // 4. Các Đĩa Phẳng Cộng Hưởng Hư Không Cắt Ngang
        float[] discHeights = { 0.22f * h, 0.46f * h, 0.70f * h, 0.88f * h };
        for (int d = 0; d < discHeights.length; d++) {
            float dy = discHeights[d];
            float frac = dy / h;
            float discInnerR = (baseR + frac * (topR - baseR));
            float discOuterR = discInnerR * 1.55f;

            ring(v, m, dy, discOuterR, 0.55f, 0x80DEEA, fade * 0.85f);
            ring(v, m, dy + 0.15f, discInnerR, 0.40f, 0xBA68C8, fade * 0.90f);

            int discSegments = 16;
            for (int seg = 0; seg < discSegments; seg++) {
                double a0 = (seg * 2.0 * Math.PI / discSegments) + (age * 0.05f * (d % 2 == 0 ? 1 : -1));
                double a1 = ((seg + 1) * 2.0 * Math.PI / discSegments) + (age * 0.05f * (d % 2 == 0 ? 1 : -1));

                float xi0 = (float) Math.cos(a0) * discInnerR;
                float zi0 = (float) Math.sin(a0) * discInnerR;
                float xi1 = (float) Math.cos(a1) * discInnerR;
                float zi1 = (float) Math.sin(a1) * discInnerR;

                float xo0 = (float) Math.cos(a0) * discOuterR;
                float zo0 = (float) Math.sin(a0) * discOuterR;
                float xo1 = (float) Math.cos(a1) * discOuterR;
                float zo1 = (float) Math.sin(a1) * discOuterR;

                quad(v, m, xi0, dy, zi0, xi1, dy, zi1, xo1, dy, zo1, xo0, dy, zo0, 0x311B92, (int) (fade * 180));
            }
        }

        // 5. Đỉnh Hư Không Chân Trời Sự Kiện
        billboardDisc(v, m, new Vec3(0, h, 0), topR * 1.4f, 0x0A0012, fade * 0.98f);
        ring(v, m, h, topR * 1.45f, 0.6f, 0x9C27B0, fade * 0.90f);

        // 6. Tinh thể bọt nước & tia sét hư không bay lên trời
        for (int p = 0; p < 16; p++) {
            double pa = p * 2.4 + age * 0.08;
            float py = ((age * 1.2f + p * 2.8f) % h);
            float pr = (baseR + (py / h) * (topR - baseR)) + (float) Math.sin(p + age * 0.2) * 1.5f;
            billboardDisc(v, m, new Vec3(Math.cos(pa) * pr, py, Math.sin(pa) * pr), 0.45f, (p % 2 == 0 ? 0x00E5FF : 0xBA68C8), fade * 0.85f);
        }
    }



    // =========================================================================
    // 6. LONG TINH BỘC VIÊM BÁ (DRAGON NOVA - CHÙM PLASMA ĐỎ 3D CHUẨN LỜI CHÚC TỬ VONG)
    // =========================================================================
    private static void renderDragonNova(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxRange = 75.0f * skill.powerMultiplier();
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();

        // GIAI ĐOẠN 1: TỤ NĂNG LƯỢNG LONG TINH (Ticks 0 -> 30) - Tụ linh tử & khối cầu nén
        if (age < 30.0f) {
            float progress = age / 30.0f;
            float coreR = 3.5f + (1.0f - progress) * 8.0f;
            Vec3 chestPos = new Vec3(0, 1.2, 0).add(d.scale(1.5));

            // Quả cầu ngưng tụ năng lượng Starlight rực lửa
            billboardDisc(v, m, chestPos, coreR, 0xFF1744, 0.95f);
            billboardDisc(v, m, chestPos, coreR * 0.65f, 0xFF3D00, 0.98f);
            billboardDisc(v, m, chestPos, coreR * 0.35f, 0xFFFFFF, 1.0f);

            // 3 Vành ma pháp trận xoay đa trục nén năng lượng
            renderHexagonRing(v, m, 1.2f, coreR * 1.4f, 0.35f, 0xFF1744, progress * 0.85f, age * 0.08f);
            renderHexagonRing(v, m, 1.2f, coreR * 1.8f, 0.25f, 0xFF3D00, progress * 0.75f, -age * 0.06f);
        }
        // GIAI ĐOẠN 2: KHAI HỎA CHÙM PLASMA ĐỎ 3D 75M CHUẨN LỜI CHÚC TỬ VONG (Ticks 30 -> 55)
        else if (age < 55.0f) {
            float beamAge = age - 30.0f;
            float beamFade = (beamAge < 20.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (beamAge - 20.0f) / 5.0f);
            Vec3 origin = new Vec3(0, 1.2, 0);

            Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = d.cross(up).normalize();
            Vec3 w = d.cross(u).normalize();

            // 1. CỘT PLASMA ĐỎ 3D ĐA TẦNG VOLUMETRIC CYLINDERS CHUẨN LỜI CHÚC TỬ VONG (48 radial slices x 12 segments)
            // Lớp 1: Lõi Plasma Trắng Tinh Khiết Cực Sáng (White Hot Singularity Core - 1.4m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 1.4f, 0xFFFFFF, beamFade * 0.98f, age, 0.0f);
            // Lớp 2: Thân Chùm Plasma Huyết Sắc Rực Cháy (Crimson Red Plasma - 3.2m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 3.2f, 0xFF1744, beamFade * 0.85f, age, 2.0f);
            // Lớp 3: Lớp Plasma Nhiệt Hạch Long Hỏa (Solar Flame Shroud - 5.6m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 5.6f, 0xFF3D00, beamFade * 0.60f, age, 4.0f);
            // Lớp 4: Quầng Năng Lượng Đỏ Thẫm Vực Thẳm (Deep Crimson Corona Aura - 8.5m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 8.5f, 0xB71C1C, beamFade * 0.35f, age, 6.0f);
            // Lớp 5: Trường Lực Dragon Nova Khổng Lồ (Giant Outer Dragon Flare - 11.0m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 11.0f, 0x880015, beamFade * 0.18f, age, 8.0f);

            // 2. 36 NHÁNH LÔI ĐIỆN XOẮN ỐC 3D XÉ RÁCH KHÔNG GIAN (SPIRALING FRACTAL LIGHTNING TENDRILS)
            int numTendrils = 36;
            int tendrilNodes = 14;
            for (int i = 0; i < numTendrils; i++) {
                double baseAngle = i * (Math.PI * 2.0 / numTendrils) + age * 0.08;
                Vec3 last = null;
                for (int j = 0; j <= tendrilNodes; j++) {
                    double dist = j * (maxRange / (double) tendrilNodes);
                    double angle = baseAngle + (j * 0.55);
                    double jitter = Math.sin(i * 18.23 + j * 8.3 + age * 0.28) * 0.55;
                    double r = 4.2 + (j % 3) * 1.5 + jitter;
                    Vec3 curr = origin.add(d.scale(dist))
                            .add(u.scale(Math.cos(angle) * r))
                            .add(w.scale(Math.sin(angle) * r));
                    if (last != null) {
                        int tendrilCol = (i % 3 == 0) ? 0xFFFFFF : ((i % 3 == 1) ? 0xFFD600 : 0xFF1744);
                        float strokeW = (i % 3 == 0) ? 0.22f : 0.16f;
                        stroke(v, m, last, curr, strokeW, beamFade * (i % 2 == 0 ? 0.95f : 0.70f), tendrilCol);
                    }
                    last = curr;
                }
            }

            // 3. 8 VÒNG SÓNG NỔ MACH RINGS PHÓNG DỌC THÂN PHÁO
            for (int k = 1; k <= 8; k++) {
                double machDist = ((beamAge * 6.0 + k * 9.5) % maxRange);
                Vec3 ringCenter = origin.add(d.scale(machDist));
                float ringR = 5.2f + (float) (Math.sin(machDist * 0.25 + age * 0.2) * 1.8f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR, 0.40f, 0xFF1744, beamFade * 0.85f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR * 0.65f, 0.25f, 0xFFFFFF, beamFade * 0.95f);
            }

            // 4. HỌNG PHÁO ĐẦU NÒNG KHAI HỎA (MUZZLE BLAST & RUNIC RINGS)
            Vec3 muzzle1 = origin.add(d.scale(1.0));
            Vec3 muzzle2 = origin.add(d.scale(2.2));
            renderDirectionalRing(v, m, muzzle1, u, w, 8.5f, 0.55f, 0xFF1744, beamFade * 0.95f);
            renderDirectionalRing(v, m, muzzle1, u, w, 5.5f, 0.38f, 0xFFFFFF, beamFade * 0.98f);
            renderDirectionalRing(v, m, muzzle2, u, w, 6.8f, 0.45f, 0xFF3D00, beamFade * 0.88f);
            billboardDisc(v, m, muzzle1, 6.5f, 0xFF1744, beamFade * 0.90f);
            billboardDisc(v, m, muzzle1, 3.5f, 0xFFFFFF, beamFade * 0.98f);

            // 5. ĐIỂM VA CHẠM BÙNG NỔ TRỰC DIỆN (IMPACT CRATER BLAST)
            Vec3 impactCenter = origin.add(d.scale(maxRange));
            billboardDisc(v, m, impactCenter, 14.0f, 0xFF1744, beamFade * 0.92f);
            billboardDisc(v, m, impactCenter, 8.0f, 0xFFFFFF, beamFade * 0.98f);
            renderDirectionalRing(v, m, impactCenter, u, w, 15.0f, 0.9f, 0xFF1744, beamFade * 0.85f);
            renderDirectionalRing(v, m, impactCenter, u, w, 10.0f, 0.6f, 0xFF3D00, beamFade * 0.90f);
        }
        // GIAI ĐOẠN 3: ĐẠI VỤ NỔ SIÊU TÂN TINH (Ticks 55 -> 75: CRATER SUPERNOVA EXPLOSION)
        else {
            float blastAge = age - 55.0f;
            float progress = Math.min(1.0f, blastAge / 20.0f);
            float curR = 72.0f * progress;
            float fade = (float) Math.max(0.0, 1.0 - progress);
            Vec3 impactCenter = new Vec3(0, 1.2, 0).add(d.scale(maxRange));

            // Sóng nổ hình cầu đa tầng bộc phát
            ring(v, m, 1.5f, curR, 0.85f, 0xFF1744, fade * 0.95f);
            ring(v, m, 1.5f, curR * 0.72f, 0.65f, 0xFF3D00, fade * 0.90f);
            ring(v, m, 1.5f, curR * 0.45f, 0.45f, 0xFFFFFF, fade * 0.98f);

            // Trụ plasma đỏ phụt ngược lên trời tại tâm vụ nổ
            cylinderOffset(v, m, (float) (d.x * maxRange), (float) (d.z * maxRange), 9.0f * (1.0f - progress * 0.5f), 120.0f, fade * 0.90f, 0xFF1744);
            cylinderOffset(v, m, (float) (d.x * maxRange), (float) (d.z * maxRange), 4.5f * (1.0f - progress * 0.5f), 140.0f, fade * 0.98f, 0xFFFFFF);

            // 24 Nhánh sét nổ tung tại tâm vụ nổ
            for (int l = 0; l < 24; l++) {
                double baseA = l * Math.PI / 12.0 + age * 0.05;
                Vec3 p0 = impactCenter.add(0, 1.5, 0);
                for (int seg = 1; seg <= 5; seg++) {
                    double dist = seg * (curR / 5.0);
                    double jX = Math.sin(age * 0.9 + l * 4.0 + seg * 2.0) * 2.0;
                    double jY = Math.abs(Math.cos(age * 0.7 + l * 3.0 + seg * 1.7) * 2.0);
                    double jZ = Math.cos(age * 0.8 + l * 2.5 + seg * 2.2) * 2.0;
                    Vec3 pNext = impactCenter.add(Math.cos(baseA) * dist + jX, 1.5 + jY, Math.sin(baseA) * dist + jZ);
                    stroke(v, m, p0, pNext, 0.35f, fade * 0.92f, (l % 2 == 0 ? 0xFFFFFF : 0xFF1744));
                    p0 = pNext;
                }
            }
        }
    }

    // =========================================================================
    // 6B. ĐẠI PHÁO PLASMA BẠO PHONG 3D (VELDORA TEMPEST CANNON)
    // =========================================================================
    private static void renderVeldoraTempestCannon(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxRange = 80.0f * skill.powerMultiplier();
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();

        if (age < 35.0f) {
            float beamFade = (age < 26.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 26.0f) / 9.0f);
            Vec3 origin = Vec3.ZERO;

            Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = d.cross(up).normalize();
            Vec3 w = d.cross(u).normalize();

            // 1. CỘT PLASMA 3D ĐA TẦNG VOLUMETRIC CYLINDERS CHUẨN ĐIỆN ẢNH BẠO PHONG LONG (CYAN & GOLD)
            // Lớp 1: Lõi Plasma Trắng Sấm Sét Siêu Sáng (1.6m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 1.6f, 0xFFFFFF, beamFade * 0.98f, age, 0.0f);
            // Lớp 2: Thân Chùm Plasma Lam Ngọc Bạo Phong Chân Long (3.6m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 3.6f, 0x00E5FF, beamFade * 0.88f, age, 2.0f);
            // Lớp 3: Sấm Sét Hoàng Kim Cực Đại (6.0m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 6.0f, 0xFFD700, beamFade * 0.65f, age, 4.0f);
            // Lớp 4: Lốc Xoáy Khí Quyển Bão Tố Điện Từ (9.0m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 9.0f, 0x00B0FF, beamFade * 0.40f, age, 6.0f);
            // Lớp 5: Trường Lực Bạo Phong Long Khổng Lồ (12.5m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 12.5f, 0x0D47A1, beamFade * 0.20f, age, 8.0f);

            // 2. 36 NHÁNH LÔI ĐIỆN HOÀNG KIM & CYAN XOẮN ỐC 3D
            int numTendrils = 36;
            int tendrilNodes = 14;
            for (int i = 0; i < numTendrils; i++) {
                double baseAngle = i * (Math.PI * 2.0 / numTendrils) + age * 0.10;
                Vec3 last = null;
                for (int j = 0; j <= tendrilNodes; j++) {
                    double dist = j * (maxRange / (double) tendrilNodes);
                    double angle = baseAngle + (j * 0.60);
                    double jitter = Math.sin(i * 15.3 + j * 7.5 + age * 0.32) * 0.6;
                    double r = 4.5 + (j % 3) * 1.6 + jitter;
                    Vec3 curr = origin.add(d.scale(dist))
                            .add(u.scale(Math.cos(angle) * r))
                            .add(w.scale(Math.sin(angle) * r));
                    if (last != null) {
                        int tendrilCol = (i % 3 == 0) ? 0xFFFFFF : ((i % 3 == 1) ? 0xFFD700 : 0x00E5FF);
                        float strokeW = (i % 3 == 0) ? 0.24f : 0.18f;
                        stroke(v, m, last, curr, strokeW, beamFade * (i % 2 == 0 ? 0.95f : 0.75f), tendrilCol);
                    }
                    last = curr;
                }
            }

            // 3. 8 VÒNG SÓNG NỔ MACH RINGS CYAN & GOLD PHÓNG DỌC THÂN PHÁO
            for (int k = 1; k <= 8; k++) {
                double machDist = ((age * 6.5 + k * 10.0) % maxRange);
                Vec3 ringCenter = origin.add(d.scale(machDist));
                float ringR = 5.5f + (float) (Math.sin(machDist * 0.25 + age * 0.2) * 1.8f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR, 0.45f, 0x00E5FF, beamFade * 0.88f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR * 0.65f, 0.28f, 0xFFD700, beamFade * 0.95f);
            }

            // 4. HỌNG PHÁO ĐẦU NÒNG KHAI HỎA TẠI MIỆNG RỒNG
            Vec3 muzzle1 = origin.add(d.scale(1.2));
            renderDirectionalRing(v, m, muzzle1, u, w, 9.0f, 0.60f, 0x00E5FF, beamFade * 0.95f);
            renderDirectionalRing(v, m, muzzle1, u, w, 6.0f, 0.40f, 0xFFD700, beamFade * 0.98f);
            billboardDisc(v, m, muzzle1, 7.0f, 0x00E5FF, beamFade * 0.92f);
            billboardDisc(v, m, muzzle1, 4.0f, 0xFFFFFF, beamFade * 0.98f);

            // 5. ĐIỂM VA CHẠM BÙNG NỔ TRỰC DIỆN (IMPACT BLAST)
            Vec3 impactCenter = origin.add(d.scale(maxRange));
            billboardDisc(v, m, impactCenter, 15.0f, 0x00E5FF, beamFade * 0.92f);
            billboardDisc(v, m, impactCenter, 9.0f, 0xFFFFFF, beamFade * 0.98f);
            renderDirectionalRing(v, m, impactCenter, u, w, 16.0f, 1.0f, 0xFFD700, beamFade * 0.88f);
        } else {
            // VỤ NỔ SIÊU TÂN TINH BÃO TỐ (Ticks 35 -> 48)
            float blastAge = age - 35.0f;
            float progress = Math.min(1.0f, blastAge / 13.0f);
            float curR = 75.0f * progress;
            float fade = (float) Math.max(0.0, 1.0 - progress);

            ring(v, m, 1.5f, curR, 0.90f, 0x00E5FF, fade * 0.95f);
            ring(v, m, 1.5f, curR * 0.70f, 0.70f, 0xFFD700, fade * 0.90f);
            cylinderOffset(v, m, (float) (d.x * maxRange), (float) (d.z * maxRange), 9.0f * (1.0f - progress * 0.5f), 130.0f, fade * 0.92f, 0x00E5FF);
        }
    }

    // =========================================================================
    // 6C. ĐẠI PHÁO PLASMA HỖN ĐỘN DIỆT TINH TỨC 3D (CHAOS STAR BUSTER)
    // =========================================================================
    private static void renderChaosStarBuster(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxRange = 80.0f * skill.powerMultiplier();
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();

        if (age < 35.0f) {
            float beamFade = (age < 26.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 26.0f) / 9.0f);
            Vec3 origin = Vec3.ZERO;

            Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = d.cross(up).normalize();
            Vec3 w = d.cross(u).normalize();

            // 1. CỘT PLASMA 3D ĐA TẦNG HỖN ĐỘN HƯ KHÔNG (MAGENTA & DEEP PURPLE)
            // Lớp 1: Lõi Plasma Trắng Hồng Tinh Tú (1.6m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 1.6f, 0xFFFFFF, beamFade * 0.98f, age, 0.0f);
            // Lớp 2: Plasma Hồng Tím Neon Hỗn Mang (3.8m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 3.8f, 0xFF00FF, beamFade * 0.88f, age, 2.0f);
            // Lớp 3: Hư Không Tím Ma Pháp Cực Đại (6.2m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 6.2f, 0x8A2BE2, beamFade * 0.65f, age, 4.0f);
            // Lớp 4: Vực Thẳm Tối Tăm Ma Tố (9.5m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 9.5f, 0x4B0082, beamFade * 0.40f, age, 6.0f);
            // Lớp 5: Quầng Hỗn Độn Long Vô Biên (13.0m)
            renderDirectionalPlasmaCylinder(v, m, origin, d, maxRange, 13.0f, 0x2E0854, beamFade * 0.20f, age, 8.0f);

            // 2. 36 NHÁNH MA TỐ HẮC LÔI TÍM HỒNG XOẮN ỐC 3D
            int numTendrils = 36;
            int tendrilNodes = 14;
            for (int i = 0; i < numTendrils; i++) {
                double baseAngle = i * (Math.PI * 2.0 / numTendrils) + age * 0.10;
                Vec3 last = null;
                for (int j = 0; j <= tendrilNodes; j++) {
                    double dist = j * (maxRange / (double) tendrilNodes);
                    double angle = baseAngle + (j * 0.60);
                    double jitter = Math.sin(i * 14.7 + j * 7.8 + age * 0.30) * 0.6;
                    double r = 4.8 + (j % 3) * 1.6 + jitter;
                    Vec3 curr = origin.add(d.scale(dist))
                            .add(u.scale(Math.cos(angle) * r))
                            .add(w.scale(Math.sin(angle) * r));
                    if (last != null) {
                        int tendrilCol = (i % 3 == 0) ? 0xFFFFFF : ((i % 3 == 1) ? 0xFF00FF : 0x8A2BE2);
                        float strokeW = (i % 3 == 0) ? 0.24f : 0.18f;
                        stroke(v, m, last, curr, strokeW, beamFade * (i % 2 == 0 ? 0.95f : 0.75f), tendrilCol);
                    }
                    last = curr;
                }
            }

            // 3. 8 VÒNG SÓNG NỔ MACH RINGS HỖN ĐỘN
            for (int k = 1; k <= 8; k++) {
                double machDist = ((age * 6.5 + k * 10.0) % maxRange);
                Vec3 ringCenter = origin.add(d.scale(machDist));
                float ringR = 5.6f + (float) (Math.sin(machDist * 0.25 + age * 0.2) * 1.8f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR, 0.45f, 0xFF00FF, beamFade * 0.88f);
                renderDirectionalRing(v, m, ringCenter, u, w, ringR * 0.65f, 0.28f, 0x8A2BE2, beamFade * 0.95f);
            }

            // 4. HỌNG PHÁO ĐẦU NÒNG KHAI HỎA
            Vec3 muzzle1 = origin.add(d.scale(1.2));
            renderDirectionalRing(v, m, muzzle1, u, w, 9.2f, 0.60f, 0xFF00FF, beamFade * 0.95f);
            renderDirectionalRing(v, m, muzzle1, u, w, 6.0f, 0.40f, 0x8A2BE2, beamFade * 0.98f);
            billboardDisc(v, m, muzzle1, 7.2f, 0xFF00FF, beamFade * 0.92f);
            billboardDisc(v, m, muzzle1, 4.0f, 0xFFFFFF, beamFade * 0.98f);

            // 5. ĐIỂM VA CHẠM BÙNG NỔ TRỰC DIỆN
            Vec3 impactCenter = origin.add(d.scale(maxRange));
            billboardDisc(v, m, impactCenter, 15.0f, 0xFF00FF, beamFade * 0.92f);
            billboardDisc(v, m, impactCenter, 9.0f, 0xFFFFFF, beamFade * 0.98f);
            renderDirectionalRing(v, m, impactCenter, u, w, 16.0f, 1.0f, 0x8A2BE2, beamFade * 0.88f);
        } else {
            // VỤ NỔ SIÊU TÂN TINH HƯ KHÔNG (Ticks 35 -> 48)
            float blastAge = age - 35.0f;
            float progress = Math.min(1.0f, blastAge / 13.0f);
            float curR = 75.0f * progress;
            float fade = (float) Math.max(0.0, 1.0 - progress);

            ring(v, m, 1.5f, curR, 0.90f, 0xFF00FF, fade * 0.95f);
            ring(v, m, 1.5f, curR * 0.70f, 0.70f, 0x4B0082, fade * 0.90f);
            cylinderOffset(v, m, (float) (d.x * maxRange), (float) (d.z * maxRange), 9.0f * (1.0f - progress * 0.5f), 130.0f, fade * 0.92f, 0xFF00FF);
        }
    }

    // =========================================================================
    // 7. THẦN NỘ: TUYỆT DIỆT TINH TÚ (MEGIDDO - STRATOSPHERIC WATER LENSES & SOLAR LASER BARRAGE)
    // =========================================================================
    private static void renderMegiddo(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float r = 36.0f * skill.powerMultiplier();
        float fade = (age < skill.totalTicks() - 15) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 15.0f);

        // Chuẩn nguyên tác Tensura: Hàng chục thấu kính giọt nước (water droplet lenses) lơ lửng trên tầng mây hội tụ ánh sáng mặt trời
        int lenses = 20;
        for (int i = 0; i < lenses; i++) {
            double a = i * Math.PI * 2.0 / lenses + age * 0.008;
            double lensDist = 8.0 + (i % 4) * 7.5;
            double lensY = 48.0 + (i % 3) * 3.5;
            Vec3 lensPos = new Vec3(Math.cos(a) * lensDist, lensY, Math.sin(a) * lensDist);

            // Thấu kính giọt nước khúc xạ ánh sáng 3D
            billboardDisc(v, m, lensPos, 2.2f, 0x80DEEA, fade * 0.85f);
            billboardDisc(v, m, lensPos.add(0, 0.4, 0), 1.2f, 0xE0F7FA, fade * 0.95f);

            // Ánh sáng mặt trời hội tụ từ đỉnh trời chiếu vào thấu kính
            stroke(v, m, lensPos.add(0, 30.0, 0), lensPos, 0.22f, fade * 0.55f, 0xFFF59D);

            // Chùm tia laser nhiệt mặt trời bắn tỉa dồn dập xuống mặt đất theo chu kỳ (Pinpoint Solar Sniper Laser)
            if ((age + i * 3) % 10 < 4) {
                double targetA = a + 0.4;
                Vec3 groundHit = new Vec3(Math.cos(targetA) * (lensDist * 0.6), 0.08, Math.sin(targetA) * (lensDist * 0.6));
                stroke(v, m, lensPos, groundHit, 0.20f, fade * 0.98f, 0xFFFFFF);
                stroke(v, m, lensPos, groundHit, 0.45f, fade * 0.65f, 0xFFEB3B);
                ring(v, m, 0.12f, 2.2f, 0.22f, 0xFFEB3B, fade * 0.90f);
            }
        }
    }



    // =========================================================================
    // 8. THỊ THỰC (SEER FLESH - SỬ DỤNG LẠI THỊ THỰC CŨ SINH VẬT NHẦY NHỤA CHUẨN DARK GATHERING)
    // =========================================================================
    private static void renderSeerFlesh(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        // Giữ nguyên bản chất 1 sinh vật nhầy nhụa bằng mô hình Blockbench TAISUI_SEER_FLESH 3D
        // Không vẽ đè các khối hình đĩa nhân tạo làm mất bản chất sinh vật gốc
        float fade = (age < skill.totalTicks() - 10) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 10.0f);
        ring(v, m, 0.08f, 1.8f, 0.20f, 0x880015, fade * 0.50f);
    }

    // =========================================================================
    // 9. MA PHÁP TRẬN ĐÁNH DẤU & DỊCH CHUYỂN 3D (CHUẨN ANIME SLIME DATTA KEN - LAPLACE)
    // =========================================================================
    private static void renderSpatialMagicCircle(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        Vec3 params = skill.direction();
        int mode = (skill.skillId() == SkillVisualConfig.SKILL_SPATIAL_MARK)
                ? 0
                : (params != null ? (int) Math.round(params.x) : 1);
        int countdownDigit = (params != null) ? (int) Math.round(params.y) : 0;
        boolean silentMarkSync = (skill.skillId() == SkillVisualConfig.SKILL_SPATIAL_MARK) && params != null && params.z >= 0.5;
        boolean alreadyDeployedFromMark = ((mode == 3) && params != null && params.z >= 0.5) || silentMarkSync;
        boolean skipGroundCircle = (mode == 3) && params != null && params.z >= 1.5;
        boolean isAnchorMark = (skill.skillId() == SkillVisualConfig.SKILL_SPATIAL_MARK) && params != null && params.y >= 0.5;

        float baseR = skill.powerMultiplier() > 0.2f ? skill.powerMultiplier() : 2.6f;

        // Hiệu ứng bung nở lúc khởi phát (0 -> 10 ticks); nếu đã có trận Đánh Dấu sẵn thì giữ nguyên kích thước 100%
        float deployScale;
        if (alreadyDeployedFromMark) {
            deployScale = 1.0f;
        } else {
            deployScale = Math.min(1.0f, age / 10.0f);
            deployScale = deployScale * (2.0f - deployScale); // Ease out
        }
        float r = baseR * (0.25f + 0.75f * deployScale);

        float fade = 1.0f;
        if (mode == 3) {
            // Mode 3 (Arrival): tan biến mượt về cuối tổng thời gian (mặc định 100 ticks -> fade từ 72; hoặc 50 ticks -> fade từ 24)
            float fadeStart = Math.max(16.0f, skill.totalTicks() - 26.0f);
            if (age > fadeStart) {
                fade = Math.max(0.0f, 1.0f - (age - fadeStart) / 26.0f);
            }
        } else if (skill.totalTicks() < 1000 && age > skill.totalTicks() - 10.0f) {
            fade = Math.max(0.0f, (skill.totalTicks() - age) / 10.0f);
        }
        if (fade <= 0.005f) return;

        // Hệ màu Ma Pháp Trận Không Gian Tensura chuẩn ảnh mẫu (Ấn Ký Vĩnh Viễn có viền Vàng-Cyan nổi bật)
        int deepBlue = isAnchorMark ? 0xD97706 : 0x0066FF;
        int neonCyan = isAnchorMark ? 0x38BDF8 : 0x00E5FF;
        int brightCyan = isAnchorMark ? 0xFDE047 : 0x00FFFF;
        int coreWhiteCyan = 0xE0FFFF;

        float yBase = 0.06f;
        float slowRot = (skill.startTick() + age) * 0.015f;

        if (!skipGroundCircle) {
        // 1. VÀNH ĐAI NGOẠI VI KÉP & 36 TIA MẠCH BÁNH RĂNG MA ĐẠO (OUTER CIRCUIT RIM & SPOKE NODES)
        ring(v, m, yBase, r * 1.02f, 0.08f, deepBlue, fade * 0.75f);
        ring(v, m, yBase + 0.005f, r * 0.98f, 0.045f, neonCyan, fade * 0.92f);
        ring(v, m, yBase + 0.008f, r * 0.98f, 0.018f, coreWhiteCyan, fade * 0.98f);

        int spokes = 36;
        for (int i = 0; i < spokes; i++) {
            double a = (i * Math.PI * 2.0 / spokes) + slowRot * 0.35;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            float innerSpoke = r * 1.00f;
            float outerSpoke = r * ((i % 2 == 0) ? 1.15f : 1.10f);

            Vec3 pIn = new Vec3(cos * innerSpoke, yBase, sin * innerSpoke);
            Vec3 pOut = new Vec3(cos * outerSpoke, yBase, sin * outerSpoke);
            stroke(v, m, pIn, pOut, 0.032f, fade * 0.85f, neonCyan);
            stroke(v, m, pIn, pOut, 0.014f, fade * 0.95f, coreWhiteCyan);

            // Chấm tròn nút mạch ma thuật ở đầu mỗi tia ngoại vi (y hệt ảnh Laplace)
            float ns = 0.045f;
            float ox = (float) pOut.x;
            float oz = (float) pOut.z;
            float oy = yBase + 0.006f;
            int nodeOp = Math.clamp(Math.round(fade * 240.0f), 0, 255);
            quad(v, m, ox - ns, oy, oz - ns, ox + ns, oy, oz - ns, ox + ns, oy, oz + ns, ox - ns, oy, oz + ns, brightCyan, nodeOp);
            billboardDisc(v, m, pOut.add(0, 0.02, 0), 0.065f, deepBlue, fade * 0.80f);
            billboardDisc(v, m, pOut.add(0, 0.02, 0), 0.035f, coreWhiteCyan, fade * 0.98f);
        }

        // 2. KHUNG ĐA GIÁC BÁT GIÁC & HÌNH VUÔNG LỒNG NHAU (INSCRIBED OCTAGRAM & HEXAGONAL FRAME)
        for (int sq = 0; sq < 2; sq++) {
            double sqOffset = sq * (Math.PI * 0.25) + slowRot * 0.5;
            // Viền ngoài của khung hình vuông
            drawPolygonOnGround(v, m, yBase + 0.01f, r * 0.95f, 4, sqOffset, 0.075f, deepBlue, fade * 0.70f);
            drawPolygonOnGround(v, m, yBase + 0.014f, r * 0.95f, 4, sqOffset, 0.038f, brightCyan, fade * 0.95f);
            drawPolygonOnGround(v, m, yBase + 0.018f, r * 0.95f, 4, sqOffset, 0.016f, coreWhiteCyan, fade * 1.0f);

            // Viền trong song song tạo rãnh khắc cổ ngữ
            drawPolygonOnGround(v, m, yBase + 0.012f, r * 0.78f, 4, sqOffset, 0.045f, neonCyan, fade * 0.88f);
            drawPolygonOnGround(v, m, yBase + 0.016f, r * 0.78f, 4, sqOffset, 0.018f, coreWhiteCyan, fade * 0.96f);
        }

        // 3. DẢI CỔ NGỮ TENSURA CHẠY DỌC TRONG VIỀN KHUNG ĐA GIÁC (RUNIC INSCRIPTION BAND)
        for (int sq = 0; sq < 2; sq++) {
            double sqOffset = sq * (Math.PI * 0.25) + slowRot * 0.5;
            for (int side = 0; side < 4; side++) {
                double a1 = side * (Math.PI * 0.5) + sqOffset;
                double a2 = (side + 1) * (Math.PI * 0.5) + sqOffset;
                Vec3 v1 = new Vec3(Math.cos(a1) * (r * 0.865f), yBase + 0.015f, Math.sin(a1) * (r * 0.865f));
                Vec3 v2 = new Vec3(Math.cos(a2) * (r * 0.865f), yBase + 0.015f, Math.sin(a2) * (r * 0.865f));
                Vec3 edgeDir = v2.subtract(v1);
                Vec3 perp = new Vec3(-edgeDir.z, 0, edgeDir.x).normalize();

                int glyphs = 7;
                for (int g = 1; g < glyphs; g++) {
                    double t = (double) g / glyphs;
                    Vec3 gCenter = v1.add(edgeDir.scale(t));
                    float gSize = r * 0.042f;
                    // Nét ngang & dọc tạo ký tự cổ ngữ Tensura
                    stroke(v, m, gCenter.subtract(perp.scale(gSize)), gCenter.add(perp.scale(gSize)), 0.018f, fade * 0.90f, brightCyan);
                    if (g % 2 == 0) {
                        Vec3 along = edgeDir.normalize().scale(gSize * 0.75);
                        stroke(v, m, gCenter.subtract(along).add(perp.scale(gSize * 0.6)), gCenter.add(along).add(perp.scale(gSize * 0.6)), 0.015f, fade * 0.85f, coreWhiteCyan);
                    } else {
                        Vec3 along = edgeDir.normalize().scale(gSize * 0.65);
                        stroke(v, m, gCenter.subtract(along), gCenter.add(perp.scale(gSize * 0.8)), 0.015f, fade * 0.85f, coreWhiteCyan);
                    }
                }
            }
        }

        // 4. MẠCH VUÔNG LỒNG NHAU Ở TÂM TRẬN (INNER INTERLOCKING SQUARE CIRCUITS - CHUẨN ẢNH MẪU)
        double innerRot = slowRot * 0.5;
        drawPolygonOnGround(v, m, yBase + 0.016f, r * 0.56f, 4, innerRot, 0.036f, neonCyan, fade * 0.90f);
        drawPolygonOnGround(v, m, yBase + 0.020f, r * 0.56f, 4, innerRot, 0.015f, coreWhiteCyan, fade * 0.98f);

        drawPolygonOnGround(v, m, yBase + 0.018f, r * 0.38f, 4, innerRot + Math.PI * 0.25, 0.032f, brightCyan, fade * 0.92f);
        drawPolygonOnGround(v, m, yBase + 0.020f, r * 0.22f, 4, innerRot, 0.028f, coreWhiteCyan, fade * 0.98f);

        // Các đường mạch vuông góc nối từ tâm ra khung đa giác
        for (int k = 0; k < 8; k++) {
            double a = k * (Math.PI * 0.25) + innerRot;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            Vec3 cIn = new Vec3(cos * (r * 0.22f), yBase + 0.018f, sin * (r * 0.22f));
            Vec3 cOut = new Vec3(cos * (r * 0.78f), yBase + 0.018f, sin * (r * 0.78f));
            stroke(v, m, cIn, cOut, 0.022f, fade * 0.85f, neonCyan);
        }
        } // end if (!skipGroundCircle)

        // 5. HIỆU ỨNG CÁC TIA SÁNG XANH BAY LÊN NHƯ ẢNH MẪU (RISING VERTICAL CYAN LIGHT RAYS)
        // Khi đang thi triển Đánh Dấu (age < 50), hoặc Dịch Chuyển (mode 1, 2, 3), mật độ và chiều cao tia sáng tăng mạnh!
        boolean highIntensityBeams = (mode == 1)
                || (mode == 2 && countdownDigit > 0)
                || (mode == 3 && age >= 12.0f && age <= 75.0f)
                || (mode == 0 && age < 50.0f);

        int numRays = (mode == 2) ? 28 : 20;
        float maxRayHeight = highIntensityBeams ? (mode == 2 ? 6.5f : 4.8f) : 2.8f;
        float raySpeed = highIntensityBeams ? 0.22f : 0.09f;

        for (int i = 0; i < numRays; i++) {
            // Phân bố các tia sáng tại các đỉnh đa giác và mạch vuông bên trong
            double seedAngle = (i * 2.399963229728653) + slowRot * 0.3; // Golden angle + slow drift
            float distFactor = (i % 3 == 0) ? 0.92f : ((i % 3 == 1) ? 0.64f : 0.35f);
            double rx = Math.cos(seedAngle) * (r * distFactor);
            double rz = Math.sin(seedAngle) * (r * distFactor);

            float cycle = (age * raySpeed + i * 0.65f) % maxRayHeight;
            float rayBaseY = yBase + cycle * 0.35f;
            float rayLen = (0.9f + (i % 4) * 0.45f) * (highIntensityBeams ? 1.45f : 1.0f);
            float rayTopY = Math.min(maxRayHeight * 1.25f, rayBaseY + rayLen);

            float lifeAlpha = (float) Math.sin((cycle / maxRayHeight) * Math.PI);
            float alpha = fade * lifeAlpha * (highIntensityBeams ? 0.95f : 0.70f);
            if (alpha > 0.02f) {
                Vec3 bot = new Vec3(rx, yBase, rz);
                Vec3 top = new Vec3(rx, rayTopY, rz);
                stroke(v, m, bot, top, 0.045f, alpha * 0.65f, deepBlue);
                stroke(v, m, bot, top, 0.022f, alpha * 0.92f, brightCyan);
                stroke(v, m, bot, top, 0.009f, alpha, coreWhiteCyan);
            }
        }

        // Màn sương quang trụ mỏng bay lên từ viền đa giác khi kích hoạt dịch chuyển
        if (highIntensityBeams) {
            float veilH = (mode == 3 && age >= 28.0f && age <= 56.0f) ? 5.2f : 2.6f;
            cylinder(v, m, r * 0.92f, veilH, fade * 0.16f, deepBlue, age, 8);
            cylinder(v, m, r * 0.56f, veilH * 0.85f, fade * 0.12f, neonCyan, -age, 8);
        }

        // Chớp sáng cột quang trụ hội tụ tại Góc 3 (tick 28 -> 48) khi người chơi hiện hình dịch chuyển tới!
        if (mode == 3 && age >= 26.0f && age <= 52.0f) {
            float flashP = 1.0f - Math.abs(age - 35.0f) / 17.0f;
            flashP = Math.clamp(flashP, 0.0f, 1.0f);
            cylinder(v, m, r * 0.65f, 8.0f, fade * flashP * 0.45f, brightCyan, age, 24);
            cylinder(v, m, r * 0.28f, 9.0f, fade * flashP * 0.85f, coreWhiteCyan, age, 24);
        }

        // 6. RIÊNG CHẾ ĐỘ B (MA PHÁP TRẬN CỐ ĐỊNH CẤP CAO & ĐẾM NGƯỢC 4 - 3 - 2 - 1):
        // Tạo ra Ma Pháp Trận cao hơn (đa tầng lơ lửng ở Y+0.48m và Y+0.95m) + Hiển thị số đếm ngược 3D
        if (mode == 2) {
            float yTier2 = 0.48f + (float) Math.sin(age * 0.08f) * 0.05f;
            float yTier3 = 0.95f + (float) Math.cos(age * 0.08f) * 0.05f;

            renderHexagonRing(v, m, yTier2, r * 0.82f, 0.055f, neonCyan, fade * 0.80f, -slowRot * 1.4f);
            drawPolygonOnGround(v, m, yTier2, r * 0.82f, 4, -slowRot * 1.2f, 0.030f, coreWhiteCyan, fade * 0.90f);

            renderHexagonRing(v, m, yTier3, r * 0.62f, 0.045f, brightCyan, fade * 0.75f, slowRot * 1.8f);
            ring(v, m, yTier3, r * 0.62f, 0.025f, coreWhiteCyan, fade * 0.88f);

            // Nếu người chơi đang đứng trong vòng trận đếm ngược (4 - 3 - 2 - 1), vẽ chữ số 3D lơ lửng giữa trận
            if (countdownDigit >= 1 && countdownDigit <= 4) {
                Minecraft mc = Minecraft.getInstance();
                Vec3 look = (mc.player != null) ? mc.player.getLookAngle() : new Vec3(0, 0, 1);
                Vec3 normal = new Vec3(-look.x, 0, -look.z);
                if (normal.lengthSqr() < 1e-4) normal = new Vec3(0, 0, 1);
                normal = normal.normalize();
                Vec3 dRight = new Vec3(-normal.z, 0, normal.x).normalize();
                Vec3 dUp = new Vec3(0, 1, 0);

                int digitCol = (countdownDigit == 1) ? 0xFFEA00 : brightCyan;
                renderPortalDigit3D(v, m, new Vec3(0, 1.65, 0), dRight, dUp, normal, countdownDigit, 0.48f, 0.72f, fade, digitCol);
            }
        }
    }

    private static void drawPolygonOnGround(VertexConsumer v, Matrix4f m, float y, float radius, int sides, double rotRad, float width, int color, float alpha) {
        for (int i = 0; i < sides; i++) {
            double a1 = (i * Math.PI * 2.0 / sides) + rotRad;
            double a2 = ((i + 1) * Math.PI * 2.0 / sides) + rotRad;
            Vec3 p1 = new Vec3(Math.cos(a1) * radius, y, Math.sin(a1) * radius);
            Vec3 p2 = new Vec3(Math.cos(a2) * radius, y, Math.sin(a2) * radius);
            stroke(v, m, p1, p2, width, alpha, color);
        }
    }

    // =========================================================================
    // 10. CÚ BẮN GRANIT (GRANITE BLAST - JUJUTSU KAISEN RYU ISHIGORI CONCUSSIVE CANNON)
    // =========================================================================
    private static void renderGraniteBlast(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float len = 100.0f * skill.powerMultiplier();
        float fade = (age < 25.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 25.0f) / 15.0f);
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();
        Vec3 origin = new Vec3(0, 1.5, 0);

        // Chuẩn nguyên tác Jujutsu Kaisen (Ryu Ishigori - Cú Bắn Granit):
        // 1. Quả cầu chú lực đậm đặc nén cao độ tại họng pháo
        if (age < 15.0f) {
            float chargeProg = age / 15.0f;
            billboardDisc(v, m, origin.add(d.scale(1.2)), 3.5f * chargeProg, 0xFF6D00, 0.95f);
            billboardDisc(v, m, origin.add(d.scale(1.2)), 2.0f * chargeProg, 0xFFFF00, 1.0f);
        }

        // 2. Chùm pháo đại bác xung lực 32-sided Smooth Cylinder 100m
        beamCylinder(v, m, origin, d, len, 3.8f, 0xFF6D00, fade * 0.55f, age);
        beamCylinder(v, m, origin, d, len, 2.2f, 0xFFD600, fade * 0.80f, age + 2);
        beamCylinder(v, m, origin, d, len, 1.0f, 0xFFFFFF, fade * 0.98f, age + 4);

        // 3. 6 Vòng sóng nổ Mach Rings hình xuyến (Toroidal Mach Shockwaves) phóng dọc đường bắn
        for (int k = 1; k <= 6; k++) {
            double ringDist = ((age * 4.5 + k * 16.0) % len);
            Vec3 ringCenter = origin.add(d.scale(ringDist));
            billboardDisc(v, m, ringCenter, 5.5f + k * 0.6f, 0xFF6D00, fade * 0.65f);
            billboardDisc(v, m, ringCenter, 3.2f, 0xFFFFFF, fade * 0.85f);
        }

        // 4. Tia sét chú lực dữ dội nhảy múa quanh thân pháo
        Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = d.cross(up).normalize();
        for (int arc = 0; arc < 8; arc++) {
            double aDist1 = arc * (len / 8.0);
            double aDist2 = (arc + 1) * (len / 8.0);
            double arcRot = arc * 1.5 + age * 0.4;
            Vec3 ap1 = origin.add(d.scale(aDist1)).add(right.scale(Math.cos(arcRot) * 3.2));
            Vec3 ap2 = origin.add(d.scale(aDist2)).add(right.scale(Math.cos(arcRot + 1.2) * 3.2));
            stroke(v, m, ap1, ap2, 0.22f, fade * 0.90f, 0xFFAB00);
        }
    }

    // =========================================================================
    // 11. NGHỊCH THỜI NHẤT TRẢM (REVERSE-TIME SLASH - MONOCHROME TIME RIFT)
    // =========================================================================
    private static void renderReverseTimeSlash(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < 25.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 25.0f) / 10.0f);

        // Vết nứt không gian thời gian tím bạc
        Vec3 p1 = new Vec3(-8.0, 3.5, 0);
        Vec3 p2 = new Vec3(8.0, 0.5, 0);
        stroke(v, m, p1, p2, 0.45f, 0.95f * fade, 0xEDE7F6);
        stroke(v, m, p1, p2, 0.15f, 1.0f * fade, 0x7C4DFF);

        // Vành trăng lưỡi liềm chém xé không gian
        ring(v, m, 2.0f, 6.5f, 0.35f, 0xD1C4E9, fade * 0.85f);
    }

    // =========================================================================
    // 12. BẠT ĐAO THUẬT VẬN TỐC NGƯỢC (REVERSE-VELOCITY IAI - 3 AFTERIMAGES)
    // =========================================================================
    private static void renderReverseVelocityIai(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < 22.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 22.0f) / 10.0f);

        // 3 Vệt chém tam giác kiếm trận đan chéo tốc độ ánh sáng
        Vec3 a = new Vec3(-5.0, 1.2, -5.0);
        Vec3 b = new Vec3(5.0, 1.2, -5.0);
        Vec3 c = new Vec3(0, 1.2, 5.0);

        stroke(v, m, a, b, 0.25f, fade * 0.9f, 0xFF5252);
        stroke(v, m, b, c, 0.25f, fade * 0.9f, 0xFF5252);
        stroke(v, m, c, a, 0.25f, fade * 0.9f, 0xFF5252);
    }

    // =========================================================================
    // 13. ĐA TRÙNG KẾT GIỚI (MULTILAYER BARRIER - 3D GEODESIC RUNIC AEGIS FORCEFIELD)
    // =========================================================================
    private static void renderMultilayerBarrier(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < skill.totalTicks() - 8) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 8.0f);

        if (skill.powerMultiplier() < 0) {
            // TRẠNG THÁI TƯỜNG KHIÊN: 3D Runic Wall Aegis phẳng 3.6m x 4.2m
            renderRunicWallAegis(v, m, skill.direction(), age, fade);
            return;
        }

        // TRẠNG THÁI CẦU HỘ THÂN: 3D Geodesic Runic Aegis Dome (Bán kính 6m)
        float r = skill.powerMultiplier() > 0 ? skill.powerMultiplier() : 6.0f;

        // HIỆU ỨNG BUNG KẾT GIỚI 1 LẦN DUY NHẤT TRONG 15 TICKS ĐẦU (One-shot Deploy)
        float deployProg = Math.min(1.0f, age / 15.0f);
        float currentR = r * (0.4f + 0.6f * deployProg);

        if (age < 15.0f) {
            float burstAlpha = (1.0f - deployProg) * fade * 0.9f;
            ring(v, m, 1.0f, currentR, 0.35f, 0xFFFFFF, burstAlpha);
            renderHexagonRing(v, m, 1.0f, currentR, 0.28f, 0x00E5FF, burstAlpha * 0.8f, age * 0.04f);
        }

        // KẾT GIỚI 3D TĨNH LẶNG & TRONG SUỐT (Static 3D Forcefield - Không chớp nháy, không xoay rối mắt)
        renderGeodesicDome(v, m, new Vec3(0, 0.1, 0), currentR, 0x00E5FF, fade * 0.50f, 0.0f);
        renderGeodesicDome(v, m, new Vec3(0, 0.1, 0), currentR * 0.75f, 0x40C4FF, fade * 0.30f, 0.0f);
        renderHexagonRing(v, m, 1.0f, currentR * 0.98f, 0.18f, 0x00E5FF, fade * 0.60f, 0.0f);
    }

    private static void renderRunicWallAegis(VertexConsumer v, Matrix4f m, Vec3 normal, float age, float fade) {
        Vec3 norm = normal != null && normal.lengthSqr() > 0.01 ? normal.normalize() : new Vec3(0, 0, 1);
        Vec3 right = new Vec3(-norm.z, 0, norm.x).normalize();
        Vec3 up = new Vec3(0, 1, 0);

        int opacity = Math.clamp(Math.round(fade * 135.0f), 0, 255);

        // HIỆU ỨNG BUNG TƯỜNG 1 LẦN DUY NHẤT TRONG 15 TICKS ĐẦU (One-shot Deploy)
        if (age < 15.0f) {
            float deployProg = age / 15.0f;
            float ripAlpha = (1.0f - deployProg) * fade * 0.9f;
            float ripW = deployProg * 2.5f;
            float ripH = deployProg * 2.8f;

            Vec3 c = up.scale(1.8);
            Vec3 p1 = c.add(right.scale(-ripW)).add(up.scale(-ripH));
            Vec3 p2 = c.add(right.scale(ripW)).add(up.scale(-ripH));
            Vec3 p3 = c.add(right.scale(ripW)).add(up.scale(ripH));
            Vec3 p4 = c.add(right.scale(-ripW)).add(up.scale(ripH));

            stroke(v, m, p1, p2, 0.14f, ripAlpha, 0xFFFFFF);
            stroke(v, m, p2, p3, 0.14f, ripAlpha, 0xFFFFFF);
            stroke(v, m, p3, p4, 0.14f, ripAlpha, 0xFFFFFF);
            stroke(v, m, p4, p1, 0.14f, ripAlpha, 0xFFFFFF);
        }

        // 3 Tấm khiên lục lăng phát quang 3D tĩnh lặng (Không chớp giật liên tục)
        float[] xOffsets = {-1.2f, 0.0f, 1.2f};
        for (int i = 0; i < xOffsets.length; i++) {
            float xOff = xOffsets[i];
            Vec3 center = right.scale(xOff).add(up.scale(1.8));

            float hexR = 1.35f;
            Vec3[] pts = new Vec3[6];
            for (int k = 0; k < 6; k++) {
                double ang = k * Math.PI / 3.0 + Math.PI / 6.0;
                pts[k] = center.add(right.scale(Math.cos(ang) * hexR)).add(up.scale(Math.sin(ang) * hexR));
            }

            // Mặt phẳng khiên
            quad(v, m, pts[0], pts[1], pts[2], pts[3], 0x00E5FF, opacity);
            quad(v, m, pts[3], pts[4], pts[5], pts[0], 0x00E5FF, opacity);

            // Viền sáng cổ ngữ
            for (int k = 0; k < 6; k++) {
                stroke(v, m, pts[k], pts[(k + 1) % 6], 0.14f, fade * 0.90f, 0x64FFDA);
            }

            // Gân năng lượng hướng tâm
            for (int k = 0; k < 6; k++) {
                stroke(v, m, center, pts[k], 0.08f, fade * 0.55f, 0x80D8FF);
            }
        }
    }



    // =========================================================================
    // 14. LỒNG GIAM VÔ HẠN (INFINITE DRAGON PRISON - GEODESIC HEMISPHERE CAGE DOME)
    // =========================================================================
    private static final int[] PRISMATIC_7_COLORS = {
            0xFF1744, // Đỏ Hồng Ngọc
            0xFF9100, // Cam Hổ Phách
            0xFFEA00, // Vàng Hoàng Kim
            0x00E676, // Lục Bảo Ngọc
            0x00E5FF, // Lam Thiên Thanh
            0x2979FF, // Chàm Tinh Tú
            0xD500F9  // Tím Thạch Anh
    };

    private static void renderDragonPrison(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float r = skill.powerMultiplier();
        if (r <= 0.1f) r = 12.0f;
        float fade = (age < skill.totalTicks() - 10) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 10.0f);

        // Đọc chiều cao vòm bán cầu (domeHeight) & độ sâu chân váy âm đất (skirtDepth) từ vector direction
        Vec3 params = skill.direction();
        float domeHeight = (params != null && params.x >= r) ? (float) params.x : r;
        float skirtDepth = (params != null && params.y >= 1.0) ? (float) params.y : 4.0f;

        // Hiệu ứng bung lồng bán cầu mượt mà trong 15 ticks đầu (giống Cầu Hộ Thân Đa Trùng Kết Giới)
        float deployProg = Math.min(1.0f, age / 15.0f);
        float currentR = r * (0.4f + 0.6f * deployProg);
        float currentH = domeHeight * (0.4f + 0.6f * deployProg);

        if (age < 15.0f) {
            float burstAlpha = (1.0f - deployProg) * fade * 0.9f;
            ring(v, m, 0.15f, currentR, 0.35f, 0xFFD700, burstAlpha);
            renderHexagonRing(v, m, 0.15f, currentR, 0.28f, 0xFFEA00, burstAlpha * 0.85f, age * 0.04f);
        }

        // 1. LỚP LỒNG BÁN CẦU ĐA DIỆN HOÀNG KIM CHỦ ĐẠO (Geodesic Hemisphere Cage - Trong suốt nhìn xuyên rõ ràng)
        renderGeodesicPrisonHemisphere(v, m, currentR, currentH, skirtDepth, fade * 0.46f, false);

        // 2. LỚP LỒNG ĐA DIỆN THẤT SẮC LẤP LÁNH BÊN TRONG (7-Color Prismatic Iridescent Inner Geodesic Lattice)
        renderGeodesicPrisonHemisphere(v, m, currentR * 0.96f, currentH * 0.96f, skirtDepth, fade * 0.32f, true);

        // 3. VÀNH ĐAI PHONG ẤN CHẠM KHÍT MẶT ĐẤT (Ground-Sealing Base Rings)
        ring(v, m, 0.05f, currentR, 0.22f, 0xFFD700, fade * 0.75f);
        renderHexagonRing(v, m, 0.08f, currentR * 0.99f, 0.18f, 0xFFEA00, fade * 0.60f, 0.0f);
    }

    private static void renderGeodesicPrisonHemisphere(VertexConsumer v, Matrix4f m, float radius, float domeHeight,
                                                       float skirtDepth, float alpha, boolean prismaticMode) {
        int rings = 7;
        int sectors = 14;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        // Độ đục mặt kính cực kỳ trong suốt (22% của alpha) để người chơi nhìn xuyên qua dễ dàng
        int quadOpacity = Math.clamp((int) (opacity * 0.22f), 0, 255);

        // A. Chân váy lồng giam âm xuống mặt đất (-skirtDepth -> 0) đảm bảo địa hình dốc hay dưới tán cây đều KHÔNG CÓ KHE HỞ
        float skirtTopY = 0.0f;
        float skirtBotY = -skirtDepth;
        for (int s = 0; s < sectors; s++) {
            double theta1 = s * Math.PI * 2.0 / sectors;
            double theta2 = (s + 1) * Math.PI * 2.0 / sectors;

            float x1 = (float) (Math.cos(theta1) * radius);
            float z1 = (float) (Math.sin(theta1) * radius);
            float x2 = (float) (Math.cos(theta2) * radius);
            float z2 = (float) (Math.sin(theta2) * radius);

            int color = prismaticMode ? PRISMATIC_7_COLORS[s % PRISMATIC_7_COLORS.length] : 0xFFD700;
            quad(v, m, x1, skirtBotY, z1, x2, skirtBotY, z2, x2, skirtTopY, z2, x1, skirtTopY, z1, color, quadOpacity);
            stroke(v, m, x1, skirtBotY, z1, x1, skirtTopY, z1, 0.11f, alpha * 0.85f, color);
        }

        // B. Vòm Bán Cầu Đa Diện (0 -> domeHeight) giống hệt cấu trúc lồng của Đa Trùng Kết Giới
        for (int r = 0; r < rings; r++) {
            double phi1 = (r * Math.PI * 0.5) / rings;
            double phi2 = ((r + 1) * Math.PI * 0.5) / rings;

            float y1 = (float) (Math.sin(phi1) * domeHeight);
            float y2 = (float) (Math.sin(phi2) * domeHeight);
            float rad1 = (float) (Math.cos(phi1) * radius);
            float rad2 = (float) (Math.cos(phi2) * radius);

            for (int s = 0; s < sectors; s++) {
                double theta1 = s * Math.PI * 2.0 / sectors;
                double theta2 = (s + 1) * Math.PI * 2.0 / sectors;

                float x1 = (float) (Math.cos(theta1) * rad1);
                float z1 = (float) (Math.sin(theta1) * rad1);

                float x2 = (float) (Math.cos(theta2) * rad1);
                float z2 = (float) (Math.sin(theta2) * rad1);

                float x3 = (float) (Math.cos(theta2) * rad2);
                float z3 = (float) (Math.sin(theta2) * rad2);

                float x4 = (float) (Math.cos(theta1) * rad2);
                float z4 = (float) (Math.sin(theta1) * rad2);

                int cellColor = prismaticMode
                        ? PRISMATIC_7_COLORS[(r + s) % PRISMATIC_7_COLORS.length]
                        : ((r + s) % 3 == 0 ? 0xFFEA00 : 0xFFD700);
                int wireColor = prismaticMode
                        ? PRISMATIC_7_COLORS[(r + s) % PRISMATIC_7_COLORS.length]
                        : 0xFFD700;

                quad(v, m, x1, y1, z1, x2, y1, z2, x3, y2, z3, x4, y2, z4, cellColor, quadOpacity);
                stroke(v, m, x1, y1, z1, x2, y1, z2, 0.12f, alpha * 0.90f, wireColor);
                stroke(v, m, x2, y1, z2, x3, y2, z3, 0.12f, alpha * 0.90f, wireColor);
                stroke(v, m, x3, y2, z3, x4, y2, z4, 0.12f, alpha * 0.90f, wireColor);
                stroke(v, m, x4, y2, z4, x1, y1, z1, 0.12f, alpha * 0.90f, wireColor);
            }
        }
    }

    // =========================================================================
    // 15. CẢM NHẬN VẠN NĂNG (UNIVERSAL SENSE - SONAR TOPOLOGY PULSE)
    // =========================================================================
    private static void renderUniversalSense(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxR = 48.0f * skill.powerMultiplier();
        float progress = Math.min(1.0f, age / 25.0f);
        float curR = maxR * progress;
        float fade = 1.0f - progress;

        ring(v, m, 1.2f, curR, 0.35f, 0x69F0AE, fade * 0.95f);
        ring(v, m, 1.2f, curR * 0.75f, 0.20f, 0x00E676, fade * 0.75f);
    }

    // =========================================================================
    // 16. PHÒNG NGỰ TUYỆT ĐỐI URIEL (SOLAR CORONA TRIPLE RINGS)
    // =========================================================================
    private static void renderUrielDefense(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < skill.totalTicks() - 5) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 5.0f);

        // 3 Vành đai hỏa ngục thái dương xoay nghiêng quanh người
        ring(v, m, 1.2f, 2.8f, 0.25f, 0xFFAB00, fade * 0.9f);
        ring(v, m, 1.6f, 3.2f, 0.20f, 0xFF6D00, fade * 0.8f);
    }

    // =========================================================================
    // 17. TIÊN TRI: RYKUZIN SINKA (PRE-COGNITION GOLDEN TRAIL)
    // =========================================================================
    private static void renderRykuzinSinka(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < skill.totalTicks() - 5) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 5.0f);
        ring(v, m, 0.1f, 3.5f, 0.25f, 0xFFFF00, fade * 0.85f);
    }

    // =========================================================================
    // 18. ZONE TRACK (SOUSOU NO FRIEREN - ZOLTRAAK QUANTUM SNIPER BEAM - 150M)
    // =========================================================================
    private static void renderZoneTrack(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float len = 150.0f * skill.powerMultiplier();
        float fade = (age < 20.0f) ? 1.0f : (float) Math.max(0.0, 1.0 - (age - 20.0f) / 10.0f);
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();
        Vec3 origin = new Vec3(0, 1.5, 0);

        // Chuẩn nguyên tác Sousou no Frieren (Ma Tộc Băng Diệt Ma Pháp - Zoltraak):
        // 1. Ma trận ma thuật phức hợp Qual / Frieren (Dual Concentric Geometric Magic Circles)
        billboardDisc(v, m, origin.add(d.scale(0.8)), 3.8f, 0x80D8FF, fade * 0.90f);
        billboardDisc(v, m, origin.add(d.scale(0.8)), 2.2f, 0xFFFFFF, fade * 0.98f);
        // Vành cổ ngữ xoay tít trước tay
        renderHexagonRing(v, m, 1.5f, 3.2f, 0.25f, 0x80D8FF, fade * 0.85f, age * 0.12f);
        renderHexagonRing(v, m, 1.5f, 4.5f, 0.20f, 0xFFFFFF, fade * 0.75f, -age * 0.08f);

        // 2. Chùm tia lượng tử trắng tinh khiết xuyên thủng không gian 150m (32-Sided Smooth Cylinder)
        beamCylinder(v, m, origin, d, len, 2.5f, 0x80D8FF, fade * 0.45f, age);
        beamCylinder(v, m, origin, d, len, 1.4f, 0x00E5FF, fade * 0.75f, age + 2);
        beamCylinder(v, m, origin, d, len, 0.7f, 0xFFFFFF, fade * 0.98f, age + 4);

        // 3. Các vòng sóng ma pháp hình trụ mở rộng (Cylindrical Shockwave Rings) trượt dọc thân tia
        for (int k = 1; k <= 7; k++) {
            double ringDist = ((age * 6.5 + k * 20.0) % len);
            Vec3 ringCenter = origin.add(d.scale(ringDist));
            billboardDisc(v, m, ringCenter, 4.2f, 0x80D8FF, fade * 0.65f);
            billboardDisc(v, m, ringCenter, 2.2f, 0xFFFFFF, fade * 0.85f);
        }
    }

    // =========================================================================
    // 19. PHONG SÁT KĨ NĂNG (VACUUM NULL EXPANDING SHOCKWAVE - 64M)
    // =========================================================================
    private static void renderNullification(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxR = 64.0f * skill.powerMultiplier();
        float progress = Math.min(1.0f, age / 20.0f);
        float curR = maxR * progress;
        float fade = 1.0f - progress;

        ring(v, m, 0.5f, curR, 0.45f, 0xE0E0E0, fade * 0.95f);
        ring(v, m, 0.5f, curR * 0.85f, 0.30f, 0xFFFFFF, fade * 0.80f);
    }

    // =========================================================================
    // 20. HẮC VIÊM NGỤC (HELLFLARE - 3D CONTAINMENT PRISON & OPAQUE BLACK FIRE)
    // =========================================================================
    private static void renderHellflare(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < skill.totalTicks() - 10) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 10.0f);
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);

        // Giai đoạn 0: Đạn lửa đen bay tới mục tiêu (age < 10)
        if (age < 10.0f) {
            float fProg = age / 10.0f;
            Vec3 projPos = new Vec3(0, 1.5, 0).lerp(dir.scale(16.0), fProg);
            billboardDisc(v, m, projPos, 2.2f, 0x11001C, 0.95f);
            billboardDisc(v, m, projPos, 1.4f, 0x7B1FA2, 0.98f);
            billboardDisc(v, m, projPos, 0.7f, 0x00E5FF, 1.0f);
            return;
        }

        // Giai đoạn 1 & 2: Lồng cầu Hắc Viêm Ngục phóng to gấp đôi (Bán kính 7.0m), bỏ khối hộp tím nhạt
        float boxAge = age - 10.0f;
        float expandProg = Math.min(1.0f, boxAge / 15.0f);
        float radius = 2.0f + expandProg * 5.0f; // Nở to lên 7.0m (đường kính 14m)

        Vec3 boxCenter = new Vec3(0, 3.5, 0);

        // 1. Lồng cầu kết giới hắc viêm thuần túy (đen & tím đậm, không dùng khối hộp tím nhạt)
        renderGeodesicDome(v, m, boxCenter, radius, 0x1A0026, fade * 0.75f, age * 0.03f);
        renderGeodesicDome(v, m, boxCenter, radius * 0.78f, 0x4A0072, fade * 0.45f, -age * 0.05f);

        // 2. Các dải lửa đen-đỏ xoáy quanh tâm ngục hắc viêm
        for (int k = 0; k < 3; k++) {
            float ry = 1.2f + k * 2.2f;
            ring(v, m, ry, radius * (0.95f - k * 0.12f), 0.35f, k == 1 ? 0xFF1744 : 0x7B1FA2, fade * 0.88f);
        }
        ring(v, m, 0.15f, radius * 1.15f, 0.42f, 0x4A148C, fade * 0.85f);
    }

    // =========================================================================
    // 21. KỸ NĂNG ÁC MA (PRIMORDIAL DEMON SKILLS 3D CINEMATIC EFFECT)
    // =========================================================================
    private static void renderPrimordialDemon(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float demonCode = skill.powerMultiplier();
        int demonType = ((int) demonCode) / 10;
        int skillIdx = ((int) demonCode) % 10;
        float fade = (age < skill.totalTicks() - 8) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 8.0f);
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();

        Vec3 muzzle = new Vec3(0, 1.4, 0).add(d.scale(3.2));

        // 0: Rouge, 1: Noir, 2: Blanc, 3: Jaune, 4: Violet, 5: Bleu, 6: Vert
        // Đẩy toàn bộ tia sáng ra muzzle (+3.2m trước mắt) & giữ vòng tròn dưới chân để không bao giờ che trắng màn hình
        switch (demonType) {
            case 0 -> { // ROUGE: Hỏa Ngục Xích Sắc
                beamCylinder(v, m, muzzle, d, 50.0f, 1.5f, 0xFF1744, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 50.0f, 0.65f, 0xFFCCBC, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 6.5f, 0.35f, 0xFF6D00, fade * 0.85f);
            }
            case 1 -> { // NOIR: Vực Thẳm Ý Thức
                beamCylinder(v, m, muzzle, d, 48.0f, 1.4f, 0x7B1FA2, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 48.0f, 0.6f, 0xCE93D8, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 6.5f, 0.35f, 0x7B1FA2, fade * 0.85f);
            }
            case 2 -> { // BLANC: Bạch Viêm & Băng Hồ Điệp
                beamCylinder(v, m, muzzle, d, 50.0f, 1.35f, 0x80DEEA, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 50.0f, 0.55f, 0xE0F7FA, fade * 0.90f, age + 2);
                ring(v, m, 0.12f, 6.0f, 0.30f, 0x80DEEA, fade * 0.85f);
            }
            case 3 -> { // JAUNE: Cự Pháo Hạt Nhân Abaddon
                beamCylinder(v, m, muzzle, d, 54.0f, 1.8f, 0xFFD600, fade * 0.82f, age);
                beamCylinder(v, m, muzzle, d, 54.0f, 0.7f, 0xFFF9C4, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 6.5f, 0.35f, 0xFFAB00, fade * 0.85f);
            }
            case 4 -> { // VIOLET: Tử Độc Nở Rộ
                beamCylinder(v, m, muzzle, d, 48.0f, 1.4f, 0xAA00FF, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 48.0f, 0.6f, 0xE1BEE7, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 6.5f, 0.32f, 0xAA00FF, fade * 0.80f);
            }
            case 5 -> { // BLEU: Băng Tuyệt Đối 0 Độ K
                beamCylinder(v, m, muzzle, d, 48.0f, 1.4f, 0x00E5FF, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 48.0f, 0.6f, 0xB2EBF2, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 6.5f, 0.32f, 0x00E5FF, fade * 0.80f);
            }
            case 6 -> { // VERT: Cuồng Phong Lục Sắc
                beamCylinder(v, m, muzzle, d, 48.0f, 1.4f, 0x00E676, fade * 0.85f, age);
                beamCylinder(v, m, muzzle, d, 48.0f, 0.6f, 0xC8E6C9, fade * 0.92f, age + 2);
                ring(v, m, 0.12f, 7.0f, 0.35f, 0x00E676, fade * 0.85f);
            }
        }
    }

    // =========================================================================
    // 22. DỊ GIỚI THẦN MÔN 2.0 (CHROMATIC NUMBERED STAR-GATE & HOWL'S COMPASS DIAL)
    // =========================================================================
    private static void renderDimensionalGate(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float fade = (age < skill.totalTicks() - 10) ? 1.0f : (float) Math.max(0.0, (skill.totalTicks() - age) / 10.0f);
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 forward = dir.normalize();
        Vec3 right = new Vec3(-forward.z, 0, forward.x).normalize();
        Vec3 up = new Vec3(0, 1, 0);

        // Giải mã Kênh La Bàn (0 -> 9) và trạng thái Xoay Kênh (isSwitchOnly = power >= 99.5)
        int encoded = Math.round(skill.powerMultiplier());
        boolean isSwitchOnly = skill.powerMultiplier() >= 99.5f;
        int channel = Math.clamp(encoded % 100, 0, 9);

        int primaryColor = DimensionalSanctuaryAbility.getChannelPrimaryColor(channel);
        int secondaryColor = DimensionalSanctuaryAbility.getChannelSecondaryColor(channel);
        int nebulaColor = DimensionalSanctuaryAbility.getChannelNebulaColor(channel);

        // Hiệu ứng mở cổng 1 lần trong 15 ticks đầu (khi xoay kênh giữ nguyên kích thước 100%)
        float openProgress = isSwitchOnly ? 1.0f : Math.min(1.0f, age / 15.0f);
        float gateW = 1.7f * openProgress; // Rộng 3.4m
        float gateH = 4.6f * openProgress; // Cao 4.6m

        Vec3 botCenter = new Vec3(0, 0.05, 0);
        Vec3 topCenter = botCenter.add(up.scale(gateH));

        Vec3 botLeft = botCenter.add(right.scale(-gateW));
        Vec3 botRight = botCenter.add(right.scale(gateW));
        Vec3 topLeft = topCenter.add(right.scale(-gateW));
        Vec3 topRight = topCenter.add(right.scale(gateW));

        // 1. Khung cổng ma thuật đổi màu theo Kênh La Bàn (0 -> 9)
        portalStroke(v, m, botLeft, topLeft, forward, 0.16f, fade * 0.95f, secondaryColor);
        portalStroke(v, m, botRight, topRight, forward, 0.16f, fade * 0.95f, secondaryColor);
        portalStroke(v, m, botLeft, topLeft, forward, 0.07f, fade * 0.98f, 0xFFFFFF);
        portalStroke(v, m, botRight, topRight, forward, 0.07f, fade * 0.98f, 0xFFFFFF);

        portalStroke(v, m, topLeft, topRight, forward, 0.18f, fade * 0.95f, secondaryColor);
        portalStroke(v, m, botLeft, botRight, forward, 0.14f, fade * 0.85f, primaryColor);

        // Vòm nhọn Gothic / Torii hội tụ lên La Bàn Đỉnh Cổng
        Vec3 apex = topCenter.add(up.scale(0.85 * openProgress));
        portalStroke(v, m, topLeft, apex, forward, 0.14f, fade * 0.92f, primaryColor);
        portalStroke(v, m, topRight, apex, forward, 0.14f, fade * 0.92f, primaryColor);

        // 2. Màng tinh vân không gian đa sắc bên trong lòng cổng (êm dịu, không nhấp nháy rối mắt)
        int portalOpacity = Math.clamp(Math.round(fade * 175.0f * openProgress), 0, 255);
        quad(v, m, botLeft, botRight, topRight, topLeft, nebulaColor, portalOpacity);
        quad(v, m, topLeft, topRight, botRight, botLeft, primaryColor, (int) (portalOpacity * 0.42f));

        // Viền nội khung mảnh tinh tế
        float inW = gateW * 0.86f;
        float inH = gateH * 0.92f;
        Vec3 iBL = botCenter.add(up.scale(0.18 * openProgress)).add(right.scale(-inW));
        Vec3 iBR = botCenter.add(up.scale(0.18 * openProgress)).add(right.scale(inW));
        Vec3 iTL = botCenter.add(up.scale(inH)).add(right.scale(-inW));
        Vec3 iTR = botCenter.add(up.scale(inH)).add(right.scale(inW));
        portalStroke(v, m, iBL, iTL, forward, 0.045f, fade * 0.65f, primaryColor);
        portalStroke(v, m, iBR, iTR, forward, 0.045f, fade * 0.65f, primaryColor);
        portalStroke(v, m, iTL, iTR, forward, 0.045f, fade * 0.65f, primaryColor);

        // 3. Tinh tú lơ lửng nhẹ nhàng trong lòng cổng
        for (int star = 0; star < 6; star++) {
            float sx = (float) Math.sin(star * 1.7 + age * 0.025f) * (gateW * 0.72f);
            float sy = 0.7f + (float) ((star * 0.72 + age * 0.03f) % Math.max(0.2f, gateH * 0.82f));
            Vec3 starPos = botCenter.add(right.scale(sx)).add(up.scale(sy));
            billboardDisc(v, m, starPos, 0.24f, 0xFFFFFF, fade * 0.85f);
            billboardDisc(v, m, starPos, 0.46f, primaryColor, fade * 0.48f);
        }

        // 4. HUY HIỆU LA BÀN XOAY & CHỮ SỐ 3D PHÁT SÁNG (0 -> 9) TRÊN ĐỈNH VÒM CỔNG
        if (openProgress > 0.35f) {
            Vec3 medallionCenter = topCenter.add(up.scale(0.95 * openProgress));
            float dialScale = openProgress;

            // Vòng bát giác La Bàn xoay chậm quanh số hiệu cổng
            float dialSpeed = (age < 15.0f) ? age * 0.28f : age * 0.025f;
            renderPortalPolygonRing(v, m, medallionCenter, right, up, forward, 0.78f * dialScale, 8, dialSpeed, 0.065f, fade * 0.90f, secondaryColor);
            renderPortalPolygonRing(v, m, medallionCenter, right, up, forward, 0.60f * dialScale, 4, -dialSpeed * 1.4f, 0.045f, fade * 0.75f, primaryColor);

            // Tự động căn chiều trái-phải theo góc nhìn camera để chữ số 0..9 không bao giờ bị ngược dù đứng trước hay sau cổng!
            Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 camToGate = skill.center().subtract(camPos);
            Vec3 screenRight = camToGate.cross(up);
            Vec3 digitRight = (right.dot(screenRight) >= 0) ? right : right.scale(-1.0);

            renderPortalDigit3D(v, m, medallionCenter, digitRight, up, forward,
                    channel, 0.28f * dialScale, 0.42f * dialScale, fade, primaryColor);
        }

        // 5. Hiệu ứng Kim La Bàn xoay bung sóng 1 lần duy nhất (15 ticks) khi vừa mở cổng hoặc vừa đổi số!
        if (age < 15.0f) {
            float p = age / 15.0f;
            float burstAlpha = (1.0f - p) * fade * 0.92f;
            Vec3 portalMid = botCenter.add(up.scale(gateH * 0.5f));
            renderPortalPolygonRing(v, m, portalMid, right, up, forward, 0.5f + p * 2.2f, 12, p * 1.8f, 0.11f, burstAlpha, primaryColor);
            portalStroke(v, m, botLeft.add(forward.scale(0.08)), botRight.add(forward.scale(0.08)), forward, 0.25f, burstAlpha, 0xFFFFFF);
        }
    }

    private static void portalStroke(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, Vec3 faceNormal, float halfWidth, float alpha, int color) {
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1e-6) return;
        Vec3 perp = dir.cross(faceNormal);
        if (perp.lengthSqr() < 1e-6) {
            perp = new Vec3(1, 0, 0);
        } else {
            perp = perp.normalize();
        }
        Vec3 offset = perp.scale(halfWidth);

        energyVertex(v, m, a.subtract(offset), color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, a.add(offset), color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, b.add(offset), color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, b.subtract(offset), color, opacity, 0.875f, 0.5f);
    }

    private static void renderPortalPolygonRing(VertexConsumer v, Matrix4f m, Vec3 center, Vec3 right, Vec3 up, Vec3 normal,
                                                float radius, int sides, float rot, float thickness, float alpha, int color) {
        for (int i = 0; i < sides; i++) {
            double a1 = i * Math.PI * 2.0 / sides + rot;
            double a2 = (i + 1) * Math.PI * 2.0 / sides + rot;
            Vec3 p1 = center.add(right.scale(Math.cos(a1) * radius)).add(up.scale(Math.sin(a1) * radius));
            Vec3 p2 = center.add(right.scale(Math.cos(a2) * radius)).add(up.scale(Math.sin(a2) * radius));
            portalStroke(v, m, p1, p2, normal, thickness, alpha, color);
        }
    }

    private static void renderPortalDigit3D(VertexConsumer v, Matrix4f m, Vec3 center, Vec3 dRight, Vec3 dUp, Vec3 normal,
                                            int digit, float halfW, float halfH, float fade, int glowColor) {
        Vec3 tl = center.add(dRight.scale(-halfW)).add(dUp.scale(halfH));
        Vec3 tr = center.add(dRight.scale(halfW)).add(dUp.scale(halfH));
        Vec3 ml = center.add(dRight.scale(-halfW));
        Vec3 mr = center.add(dRight.scale(halfW));
        Vec3 bl = center.add(dRight.scale(-halfW)).add(dUp.scale(-halfH));
        Vec3 br = center.add(dRight.scale(halfW)).add(dUp.scale(-halfH));

        switch (Math.clamp(digit, 0, 9)) {
            case 0 -> {
                digitSeg(v, m, tl, tr, normal, fade, glowColor);
                digitSeg(v, m, tr, br, normal, fade, glowColor);
                digitSeg(v, m, br, bl, normal, fade, glowColor);
                digitSeg(v, m, bl, tl, normal, fade, glowColor);
            }
            case 1 -> {
                Vec3 tc = center.add(dUp.scale(halfH));
                Vec3 bc = center.add(dUp.scale(-halfH));
                Vec3 flag = center.add(dRight.scale(-halfW * 0.55)).add(dUp.scale(halfH * 0.55));
                Vec3 baseL = center.add(dRight.scale(-halfW * 0.65)).add(dUp.scale(-halfH));
                Vec3 baseR = center.add(dRight.scale(halfW * 0.65)).add(dUp.scale(-halfH));
                digitSeg(v, m, flag, tc, normal, fade, glowColor);
                digitSeg(v, m, tc, bc, normal, fade, glowColor);
                digitSeg(v, m, baseL, baseR, normal, fade, glowColor);
            }
            case 2 -> {
                digitSeg(v, m, tl, tr, normal, fade, glowColor);
                digitSeg(v, m, tr, mr, normal, fade, glowColor);
                digitSeg(v, m, mr, ml, normal, fade, glowColor);
                digitSeg(v, m, ml, bl, normal, fade, glowColor);
                digitSeg(v, m, bl, br, normal, fade, glowColor);
            }
            case 3 -> {
                digitSeg(v, m, tl, tr, normal, fade, glowColor);
                digitSeg(v, m, tr, mr, normal, fade, glowColor);
                digitSeg(v, m, ml, mr, normal, fade, glowColor);
                digitSeg(v, m, mr, br, normal, fade, glowColor);
                digitSeg(v, m, bl, br, normal, fade, glowColor);
            }
            case 4 -> {
                digitSeg(v, m, tl, ml, normal, fade, glowColor);
                digitSeg(v, m, ml, mr, normal, fade, glowColor);
                digitSeg(v, m, tr, br, normal, fade, glowColor);
            }
            case 5 -> {
                digitSeg(v, m, tr, tl, normal, fade, glowColor);
                digitSeg(v, m, tl, ml, normal, fade, glowColor);
                digitSeg(v, m, ml, mr, normal, fade, glowColor);
                digitSeg(v, m, mr, br, normal, fade, glowColor);
                digitSeg(v, m, br, bl, normal, fade, glowColor);
            }
            case 6 -> {
                digitSeg(v, m, tr, tl, normal, fade, glowColor);
                digitSeg(v, m, tl, bl, normal, fade, glowColor);
                digitSeg(v, m, bl, br, normal, fade, glowColor);
                digitSeg(v, m, br, mr, normal, fade, glowColor);
                digitSeg(v, m, mr, ml, normal, fade, glowColor);
            }
            case 7 -> {
                Vec3 foot = center.add(dRight.scale(-halfW * 0.25)).add(dUp.scale(-halfH));
                digitSeg(v, m, tl, tr, normal, fade, glowColor);
                digitSeg(v, m, tr, foot, normal, fade, glowColor);
            }
            case 8 -> {
                digitSeg(v, m, tl, tr, normal, fade, glowColor);
                digitSeg(v, m, bl, br, normal, fade, glowColor);
                digitSeg(v, m, ml, mr, normal, fade, glowColor);
                digitSeg(v, m, tl, bl, normal, fade, glowColor);
                digitSeg(v, m, tr, br, normal, fade, glowColor);
            }
            case 9 -> {
                digitSeg(v, m, bl, br, normal, fade, glowColor);
                digitSeg(v, m, br, tr, normal, fade, glowColor);
                digitSeg(v, m, tr, tl, normal, fade, glowColor);
                digitSeg(v, m, tl, ml, normal, fade, glowColor);
                digitSeg(v, m, ml, mr, normal, fade, glowColor);
            }
        }
    }

    private static void digitSeg(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, Vec3 normal, float fade, int glowColor) {
        portalStroke(v, m, a, b, normal, 0.095f, fade * 0.85f, glowColor);
        portalStroke(v, m, a, b, normal, 0.042f, fade * 0.98f, 0xFFFFFF);
    }

    // =========================================================================
    // 23. LINH TỬ BỘC PHÁT (SPIRITRON OUTBURST - 3D 32-SIDED GPU DEMON BEAM)
    // =========================================================================
    private static void renderSpiritronOutburst(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float maxRange = 64.0f;
        Vec3 dir = skill.direction();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();
        Vec3 origin = new Vec3(0, 1.2, 0);

        float totalT = skill.totalTicks();
        float fade = (age < totalT - 10.0f) ? 1.0f : (float) Math.max(0.0, (totalT - age) / 10.0f);

        // Xác định hệ màu của 7 Thủy Tổ Ác Ma (DemonType ordinal: 0: ROUGE, 1: NOIR, 2: BLANC, 3: JAUNE, 4: VIOLET, 5: BLEU, 6: VERT)
        int demonOrdinal = Math.round(skill.powerMultiplier());
        int outerColor;
        int coreColor;
        int laserColor = 0xFFFFFF;
        int helixColor;

        if (demonOrdinal == 0) { // ROUGE - Guy Crimson (Đỏ rực & Huyết diễm)
            outerColor = 0xAA0000;
            coreColor = 0xFF1744;
            helixColor = 0xFF9100;
        } else if (demonOrdinal == 1) { // NOIR - Diablo (Đen tuyền & Hư vô tím)
            outerColor = 0x311B92;
            coreColor = 0x7B1FA2;
            laserColor = 0xEDE7F6;
            helixColor = 0x00E5FF;
        } else if (demonOrdinal == 2) { // BLANC - Testarossa (Bạch quang & Băng lam)
            outerColor = 0x80DEEA;
            coreColor = 0xE0F7FA;
            helixColor = 0xCFE2FE;
        } else if (demonOrdinal == 3) { // JAUNE - Carrera (Hoàng kim rực rỡ & Cam nhiệt hạch)
            outerColor = 0xFF6D00;
            coreColor = 0xFFFF00;
            helixColor = 0xFFD700;
        } else if (demonOrdinal == 4) { // VIOLET - Ultima (Tử quang kịch độc & Tím u tối)
            outerColor = 0x4A148C;
            coreColor = 0xAA00FF;
            helixColor = 0xEA80FC;
        } else if (demonOrdinal == 5) { // BLEU - Rein (Băng lam cực hạn 0 độ K)
            outerColor = 0x01579B;
            coreColor = 0x00E5FF;
            helixColor = 0x80D8FF;
        } else if (demonOrdinal == 6) { // VERT - Misery (Lục bảo bão táp)
            outerColor = 0x1B5E20;
            coreColor = 0x00E676;
            helixColor = 0x76FF03;
        } else { // Generic / Holy
            outerColor = 0xFF6D00;
            coreColor = 0xFFD600;
            helixColor = 0xFFEA00;
        }

        // 1. CỘT SÁNG 32-SIDED SMOOTH GPU CYLINDER ĐA TẦNG 64M (CHUẨN MILIM & GRANITE BLAST)
        // Lớp ngoài: Hào quang năng lượng Thủy Tổ (Aura)
        beamCylinder(v, m, origin, d, maxRange, 4.8f, outerColor, fade * 0.45f, age);
        // Lớp giữa: Thân pháo năng lượng đậm đặc
        beamCylinder(v, m, origin, d, maxRange, 2.8f, coreColor, fade * 0.75f, age + 2);
        // Lớp lõi: Lõi plasma trắng tinh khiết xóa sổ vật chất
        beamCylinder(v, m, origin, d, maxRange, 1.2f, laserColor, fade * 0.98f, age + 4);

        // 2. XOẮN KÉP LINH TỬ DNA (TWIN SPIRITRON DNA HELIX) CHẠY DỌC THÂN PHÁO
        Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = d.cross(up).normalize();
        Vec3 upVec = d.cross(right).normalize();

        int helixNodes = 32;
        float helixR = 3.6f;
        for (int h = 0; h < helixNodes - 1; h++) {
            double dist1 = h * (maxRange / helixNodes);
            double dist2 = (h + 1) * (maxRange / helixNodes);
            double rot1 = dist1 * 0.35 + age * 0.25;
            double rot2 = dist2 * 0.35 + age * 0.25;

            // Dây xoắn 1 (Hào quang đặc trưng)
            Vec3 p1A = origin.add(d.scale(dist1)).add(right.scale(Math.cos(rot1) * helixR)).add(upVec.scale(Math.sin(rot1) * helixR));
            Vec3 p2A = origin.add(d.scale(dist2)).add(right.scale(Math.cos(rot2) * helixR)).add(upVec.scale(Math.sin(rot2) * helixR));
            stroke(v, m, p1A, p2A, 0.25f, fade * 0.90f, helixColor);

            // Dây xoắn 2 (Màu lõi)
            Vec3 p1B = origin.add(d.scale(dist1)).add(right.scale(-Math.cos(rot1) * helixR)).add(upVec.scale(-Math.sin(rot1) * helixR));
            Vec3 p2B = origin.add(d.scale(dist2)).add(right.scale(-Math.cos(rot2) * helixR)).add(upVec.scale(-Math.sin(rot2) * helixR));
            stroke(v, m, p1B, p2B, 0.25f, fade * 0.90f, coreColor);
        }

        // 3. CÁC VÒNG SÓNG NỔ MACH RINGS PHÓNG DỌC ĐƯỜNG BẮN
        for (int k = 1; k <= 5; k++) {
            double machDist = ((age * 4.2 + k * 13.0) % maxRange);
            Vec3 ringCenter = origin.add(d.scale(machDist));
            billboardDisc(v, m, ringCenter, 5.8f, outerColor, fade * 0.60f);
            billboardDisc(v, m, ringCenter, 3.2f, laserColor, fade * 0.85f);
        }

        // 4. MA PHÁP TRẬN XOAY Ở ĐẦU NÒNG (MUZZLE CIRCLE)
        Vec3 muzzle = origin.add(d.scale(1.2));
        billboardDisc(v, m, muzzle, 4.2f, coreColor, fade * 0.85f);
        billboardDisc(v, m, muzzle, 2.2f, laserColor, fade * 0.98f);
    }

    // =========================================================================
    // 24. THẤT SẮC THẦN TRỤ (CHROMATIC LIGHT PILLAR - 3D 32-SIDED GPU VERTICAL CYLINDER)
    // =========================================================================
    private static void renderChromaticPillar(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float h = 65.0f;
        float totalT = skill.totalTicks();
        float fade = (age < totalT - 15.0f) ? 1.0f : (float) Math.max(0.0, (totalT - age) / 15.0f);

        int demonOrdinal = Math.round(skill.powerMultiplier());
        int outerColor;
        int coreColor;

        if (demonOrdinal == 0) { // ROUGE
            outerColor = 0xD50000;
            coreColor = 0xFF1744;
        } else if (demonOrdinal == 1) { // NOIR
            outerColor = 0x311B92;
            coreColor = 0x7B1FA2;
        } else if (demonOrdinal == 2) { // BLANC
            outerColor = 0x80DEEA;
            coreColor = 0xE0F7FA;
        } else if (demonOrdinal == 3) { // JAUNE
            outerColor = 0xFF6D00;
            coreColor = 0xFFD600;
        } else if (demonOrdinal == 4) { // VIOLET
            outerColor = 0x4A148C;
            coreColor = 0xAA00FF;
        } else if (demonOrdinal == 5) { // BLEU
            outerColor = 0x01579B;
            coreColor = 0x00E5FF;
        } else if (demonOrdinal == 6) { // VERT
            outerColor = 0x1B5E20;
            coreColor = 0x00E676;
        } else {
            outerColor = 0xFF6D00;
            coreColor = 0xFFD600;
        }

        // 1. CỘT SÁNG THẦN KHÍ 32-SIDED SMOOTH GPU CYLINDER CAO 65M CHỌC TRỜI
        cylinder(v, m, 6.8f, h, fade * 0.40f, outerColor, age);
        cylinder(v, m, 4.2f, h, fade * 0.70f, coreColor, age + 3);
        cylinder(v, m, 1.8f, h, fade * 0.98f, 0xFFFFFF, age + 6);

        // 2. PHÁP TRẬN LỤC LĂNG ĐỒNG TÂM XOAY DƯỚI ĐẤT
        renderHexagonRing(v, m, 0.08f, 8.5f, 0.45f, coreColor, fade * 0.85f, age * 0.04f);
        renderHexagonRing(v, m, 0.12f, 5.5f, 0.35f, outerColor, fade * 0.90f, -age * 0.06f);
        renderHexagonRing(v, m, 0.16f, 3.0f, 0.25f, 0xFFFFFF, fade * 0.95f, age * 0.08f);

        // 3. 7 DẢI LỤA SÁNG CẦU VỒNG THẤT SẮC XOẮN QUANH THÂN TRỤ (CHROMATIC ASCENDING HELIX)
        int[] rainbowColors = {0xFF1744, 0x7B1FA2, 0xFFFFFF, 0xFFD600, 0xAA00FF, 0x00E5FF, 0x00E676};
        for (int c = 0; c < 7; c++) {
            double baseAngle = c * (2.0 * Math.PI / 7.0) + age * 0.04;
            int col = rainbowColors[c];
            for (int k = 0; k < 14; k++) {
                double y1 = k * (h / 14.0);
                double y2 = (k + 1) * (h / 14.0);
                double a1 = baseAngle + k * 0.45;
                double a2 = baseAngle + (k + 1) * 0.45;
                Vec3 p1 = new Vec3(Math.cos(a1) * 5.2, y1, Math.sin(a1) * 5.2);
                Vec3 p2 = new Vec3(Math.cos(a2) * 5.2, y2, Math.sin(a2) * 5.2);
                stroke(v, m, p1, p2, 0.28f, fade * 0.85f, col);
            }
        }

        // 4. VÒNG SÓNG XUNG KÍCH GIÁNG LÂM TỪ ĐỈNH TRỜI CUỘN XUỐNG MẶT ĐẤT
        for (int k = 0; k < 4; k++) {
            float ringY = ((h - (age * 3.5f + k * 16.0f) % h) + h) % h;
            float ringR = 5.2f + (1.0f - ringY / h) * 2.8f;
            ring(v, m, ringY, ringR, 0.35f, coreColor, fade * 0.80f);
        }

        // 5. GỢN SÓNG THÁNH THỦY LAN TOẢ TRÊN MẶT ĐẤT
        for (int i = 0; i < 3; i++) {
            float poolR = ((age * 1.8f + i * 7.0f) % 16.0f);
            float poolAlpha = (1.0f - poolR / 16.0f) * fade * 0.65f;
            ring(v, m, 0.05f, poolR, 0.30f, outerColor, poolAlpha);
        }
    }

    // =========================================================================
    // TIỆN ÍCH HÌNH HỌC GPU (GPU GEOMETRY PRIMITIVES)
    // =========================================================================

    private static void renderDirectionalRing(VertexConsumer v, Matrix4f m, Vec3 center, Vec3 u, Vec3 w, float radius, float width, int color, float alpha) {
        if (radius <= 0 || alpha <= 0.001f) return;
        int segs = 32;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);

        double cx = center.x, cy = center.y, cz = center.z;
        double ux = u.x, uy = u.y, uz = u.z;
        double wx = w.x, wy = w.y, wz = w.z;

        float rInner = radius - width;
        float rOuter = radius + width;

        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;

            double cos1 = Math.cos(a1), sin1 = Math.sin(a1);
            double cos2 = Math.cos(a2), sin2 = Math.sin(a2);

            float x1 = (float) (cx + ux * (cos1 * rInner) + wx * (sin1 * rInner));
            float y1 = (float) (cy + uy * (cos1 * rInner) + wy * (sin1 * rInner));
            float z1 = (float) (cz + uz * (cos1 * rInner) + wz * (sin1 * rInner));

            float x2 = (float) (cx + ux * (cos1 * rOuter) + wx * (sin1 * rOuter));
            float y2 = (float) (cy + uy * (cos1 * rOuter) + wy * (sin1 * rOuter));
            float z2 = (float) (cz + uz * (cos1 * rOuter) + wz * (sin1 * rOuter));

            float x3 = (float) (cx + ux * (cos2 * rOuter) + wx * (sin2 * rOuter));
            float y3 = (float) (cy + uy * (cos2 * rOuter) + wy * (sin2 * rOuter));
            float z3 = (float) (cz + uz * (cos2 * rOuter) + wz * (sin2 * rOuter));

            float x4 = (float) (cx + ux * (cos2 * rInner) + wx * (sin2 * rInner));
            float y4 = (float) (cy + uy * (cos2 * rInner) + wy * (sin2 * rInner));
            float z4 = (float) (cz + uz * (cos2 * rInner) + wz * (sin2 * rInner));

            quad(v, m, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color, opacity);
        }
    }

    private static void renderDirectionalPlasmaCylinder(VertexConsumer v, Matrix4f m, Vec3 start, Vec3 dir,
                                                        float length, float radius, int color, float alpha,
                                                        float age, float seed) {
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();
        Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = d.cross(up).normalize();
        Vec3 w = d.cross(u).normalize();

        int slices = 32;
        int segments = 8;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);

        double sx = start.x, sy = start.y, sz = start.z;
        double dx = d.x, dy = d.y, dz = d.z;
        double ux = u.x, uy = u.y, uz = u.z;
        double wx = w.x, wy = w.y, wz = w.z;

        for (int j = 0; j < segments; j++) {
            double dist1 = j * (length / (double) segments);
            double dist2 = (j + 1) * (length / (double) segments);
            double c1x = sx + dx * dist1, c1y = sy + dy * dist1, c1z = sz + dz * dist1;
            double c2x = sx + dx * dist2, c2y = sy + dy * dist2, c2z = sz + dz * dist2;

            for (int i = 0; i < slices; i++) {
                double a1 = i * Math.PI * 2.0 / slices;
                double a2 = (i + 1) * Math.PI * 2.0 / slices;

                double pulse1 = radius * (0.94 + 0.06 * Math.sin(i * 2.7 + j * 1.8 + age * 0.25 + seed));
                double pulse2 = radius * (0.94 + 0.06 * Math.sin((i + 1) * 2.7 + j * 1.8 + age * 0.25 + seed));
                double pulse3 = radius * (0.94 + 0.06 * Math.sin((i + 1) * 2.7 + (j + 1) * 1.8 + age * 0.25 + seed));
                double pulse4 = radius * (0.94 + 0.06 * Math.sin(i * 2.7 + (j + 1) * 1.8 + age * 0.25 + seed));

                double cos1 = Math.cos(a1), sin1 = Math.sin(a1);
                double cos2 = Math.cos(a2), sin2 = Math.sin(a2);

                float x1 = (float) (c1x + ux * (cos1 * pulse1) + wx * (sin1 * pulse1));
                float y1 = (float) (c1y + uy * (cos1 * pulse1) + wy * (sin1 * pulse1));
                float z1 = (float) (c1z + uz * (cos1 * pulse1) + wz * (sin1 * pulse1));

                float x2 = (float) (c1x + ux * (cos2 * pulse2) + wx * (sin2 * pulse2));
                float y2 = (float) (c1y + uy * (cos2 * pulse2) + wy * (sin2 * pulse2));
                float z2 = (float) (c1z + uz * (cos2 * pulse2) + wz * (sin2 * pulse2));

                float x3 = (float) (c2x + ux * (cos2 * pulse3) + wx * (sin2 * pulse3));
                float y3 = (float) (c2y + uy * (cos2 * pulse3) + wy * (sin2 * pulse3));
                float z3 = (float) (c2z + uz * (cos2 * pulse3) + wz * (sin2 * pulse3));

                float x4 = (float) (c2x + ux * (cos1 * pulse4) + wx * (sin1 * pulse4));
                float y4 = (float) (c2y + uy * (cos1 * pulse4) + wy * (sin1 * pulse4));
                float z4 = (float) (c2z + uz * (cos1 * pulse4) + wz * (sin1 * pulse4));

                quad(v, m, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, color, opacity);
            }
        }
    }

    private static void beamCylinder(VertexConsumer v, Matrix4f m, Vec3 start, Vec3 dir, float length, float radius, int color, float alpha, float uvOffset) {
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        Vec3 d = dir.normalize();
        Vec3 up = Math.abs(d.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = d.cross(up).normalize();
        Vec3 w = d.cross(u).normalize();

        int segs = 32;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);

        double sx = start.x, sy = start.y, sz = start.z;
        double ex = sx + d.x * length, ey = sy + d.y * length, ez = sz + d.z * length;
        double ux = u.x, uy = u.y, uz = u.z;
        double wx = w.x, wy = w.y, wz = w.z;

        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;

            double cos1 = Math.cos(a1) * radius, sin1 = Math.sin(a1) * radius;
            double cos2 = Math.cos(a2) * radius, sin2 = Math.sin(a2) * radius;

            float r1x = (float) (ux * cos1 + wx * sin1);
            float r1y = (float) (uy * cos1 + wy * sin1);
            float r1z = (float) (uz * cos1 + wz * sin1);

            float r2x = (float) (ux * cos2 + wx * sin2);
            float r2y = (float) (uy * cos2 + wy * sin2);
            float r2z = (float) (uz * cos2 + wz * sin2);

            energyVertex(v, m, (float) sx + r1x, (float) sy + r1y, (float) sz + r1z, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, (float) sx + r2x, (float) sy + r2y, (float) sz + r2z, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, (float) ex + r2x, (float) ey + r2y, (float) ez + r2z, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, (float) ex + r1x, (float) ey + r1y, (float) ez + r1z, color, opacity, 0.875f, 0.5f);
        }
    }

    private static void renderCubeMesh(VertexConsumer v, Matrix4f m, Vec3 center, float halfSize, int color, float alpha) {
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float s = halfSize;
        float cx = (float) center.x, cy = (float) center.y, cz = (float) center.z;

        float x0 = cx - s, x1 = cx + s;
        float y0 = cy - s, y1 = cy + s;
        float z0 = cz - s, z1 = cz + s;

        quad(v, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, color, opacity);
        quad(v, m, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, color, opacity);
        quad(v, m, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, color, opacity);
        quad(v, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, color, opacity);
        quad(v, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, color, opacity);
        quad(v, m, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0, color, opacity);
    }

    private static void renderGeodesicDome(VertexConsumer v, Matrix4f m, Vec3 center, float radius, int color, float alpha, float rot) {
        int rings = 8;
        int sectors = 12;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        int quadOpacity = (int) (opacity * 0.45f);
        float cx = (float) center.x, cy = (float) center.y, cz = (float) center.z;

        // Vẽ quả cầu kín 360 độ (-PI/2 đến +PI/2) để chắn cả trên lẫn dưới khi ở trên không
        for (int r = 0; r < rings; r++) {
            double phi1 = -Math.PI * 0.5 + (r * Math.PI) / rings;
            double phi2 = -Math.PI * 0.5 + ((r + 1) * Math.PI) / rings;

            float y1 = cy + (float) (Math.sin(phi1) * radius);
            float y2 = cy + (float) (Math.sin(phi2) * radius);
            float rad1 = (float) (Math.cos(phi1) * radius);
            float rad2 = (float) (Math.cos(phi2) * radius);

            for (int s = 0; s < sectors; s++) {
                double theta1 = s * Math.PI * 2.0 / sectors + rot;
                double theta2 = (s + 1) * Math.PI * 2.0 / sectors + rot;

                float x1 = cx + (float) (Math.cos(theta1) * rad1);
                float z1 = cz + (float) (Math.sin(theta1) * rad1);

                float x2 = cx + (float) (Math.cos(theta2) * rad1);
                float z2 = cz + (float) (Math.sin(theta2) * rad1);

                float x3 = cx + (float) (Math.cos(theta2) * rad2);
                float z3 = cz + (float) (Math.sin(theta2) * rad2);

                float x4 = cx + (float) (Math.cos(theta1) * rad2);
                float z4 = cz + (float) (Math.sin(theta1) * rad2);

                quad(v, m, x1, y1, z1, x2, y1, z2, x3, y2, z3, x4, y2, z4, color, quadOpacity);
                stroke(v, m, x1, y1, z1, x2, y1, z2, 0.12f, alpha * 0.95f, color);
                stroke(v, m, x2, y1, z2, x3, y2, z3, 0.12f, alpha * 0.95f, color);
                stroke(v, m, x3, y2, z3, x4, y2, z4, 0.12f, alpha * 0.95f, color);
                stroke(v, m, x4, y2, z4, x1, y1, z1, 0.12f, alpha * 0.95f, color);
            }
        }
    }

    private static void quad(VertexConsumer v, Matrix4f m, float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             int color, int opacity) {
        energyVertex(v, m, x1, y1, z1, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, x2, y2, z2, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, x3, y3, z3, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, x4, y4, z4, color, opacity, 0.875f, 0.5f);
    }

    private static void quad(VertexConsumer v, Matrix4f m, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int color, int opacity) {
        energyVertex(v, m, (float) p1.x, (float) p1.y, (float) p1.z, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, (float) p2.x, (float) p2.y, (float) p2.z, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, (float) p3.x, (float) p3.y, (float) p3.z, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, (float) p4.x, (float) p4.y, (float) p4.z, color, opacity, 0.875f, 0.5f);
    }

    private static void cylinder(VertexConsumer v, Matrix4f m, float r, float h, float alpha, int color, float age) {
        cylinder(v, m, r, h, alpha, color, age, 32);
    }

    private static void cylinder(VertexConsumer v, Matrix4f m, float r, float h, float alpha, int color, float age, int segs) {
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;

            float x1 = (float) (Math.cos(a1) * r);
            float z1 = (float) (Math.sin(a1) * r);
            float x2 = (float) (Math.cos(a2) * r);
            float z2 = (float) (Math.sin(a2) * r);

            energyVertex(v, m, x1, 0, z1, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x2, 0, z2, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x2, h, z2, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x1, h, z1, color, opacity, 0.875f, 0.5f);
        }
    }

    private static void cylinderOffset(VertexConsumer v, Matrix4f m, float ox, float oz, float r, float h, float alpha, int color) {
        int segs = 12;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;

            float x1 = (float) (ox + Math.cos(a1) * r);
            float z1 = (float) (oz + Math.sin(a1) * r);
            float x2 = (float) (ox + Math.cos(a2) * r);
            float z2 = (float) (oz + Math.sin(a2) * r);

            energyVertex(v, m, x1, 0, z1, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x2, 0, z2, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x2, h, z2, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, x1, h, z1, color, opacity, 0.875f, 0.5f);
        }
    }

    private static void renderHexagonRing(VertexConsumer v, Matrix4f m, float y, float radius, float width, int color, float alpha, float rot) {
        int sides = 6;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float rInner = radius - width;
        float rOuter = radius + width;
        for (int i = 0; i < sides; i++) {
            double a1 = i * Math.PI * 2.0 / sides + rot;
            double a2 = (i + 1) * Math.PI * 2.0 / sides + rot;

            float cos1 = (float) Math.cos(a1);
            float sin1 = (float) Math.sin(a1);
            float cos2 = (float) Math.cos(a2);
            float sin2 = (float) Math.sin(a2);

            energyVertex(v, m, cos1 * rInner, y, sin1 * rInner, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos1 * rOuter, y, sin1 * rOuter, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos2 * rOuter, y, sin2 * rOuter, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos2 * rInner, y, sin2 * rInner, color, opacity, 0.875f, 0.5f);
        }
    }

    private static void ring(VertexConsumer v, Matrix4f m, float y, float radius, float width, int color, float alpha) {
        int segs = 36;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float rInner = radius - width;
        float rOuter = radius + width;
        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;

            float cos1 = (float) Math.cos(a1);
            float sin1 = (float) Math.sin(a1);
            float cos2 = (float) Math.cos(a2);
            float sin2 = (float) Math.sin(a2);

            energyVertex(v, m, cos1 * rInner, y, sin1 * rInner, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos1 * rOuter, y, sin1 * rOuter, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos2 * rOuter, y, sin2 * rOuter, color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, cos2 * rInner, y, sin2 * rInner, color, opacity, 0.875f, 0.5f);
        }
    }

    private static void stroke(VertexConsumer v, Matrix4f m, Vec3 a, Vec3 b, float width, float alpha, int color) {
        stroke(v, m, (float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, width, alpha, color);
    }

    private static void stroke(VertexConsumer v, Matrix4f m, float ax, float ay, float az,
                               float bx, float by, float bz, float width, float alpha, int color) {
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 1e-6f) return;
        float invLen = (float) (1.0 / Math.sqrt(lenSq));
        float ndx = dx * invLen, ndy = dy * invLen, ndz = dz * invLen;

        float rx = -ndz, ry = 0, rz = ndx;
        float rLenSq = rx * rx + rz * rz;
        if (rLenSq < 1e-6f) {
            rx = width; ry = 0; rz = 0;
        } else {
            float invRLen = (float) (width / Math.sqrt(rLenSq));
            rx *= invRLen;
            rz *= invRLen;
        }

        energyVertex(v, m, ax - rx, ay, az - rz, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, ax + rx, ay, az + rz, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, bx + rx, by, bz + rz, color, opacity, 0.875f, 0.5f);
        energyVertex(v, m, bx - rx, by, bz - rz, color, opacity, 0.875f, 0.5f);
    }

    private static void billboardDisc(VertexConsumer v, Matrix4f m, Vec3 center, float size, int color, float alpha) {
        billboardDisc(v, m, (float) center.x, (float) center.y, (float) center.z, size, color, alpha);
    }

    private static void billboardDisc(VertexConsumer v, Matrix4f m, float cx, float cy, float cz, float size, int color, float alpha) {
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        energyVertex(v, m, cx - size, cy - size, cz, color, opacity, 0.0078125f, 0.984375f);
        energyVertex(v, m, cx + size, cy - size, cz, color, opacity, 0.4921875f, 0.984375f);
        energyVertex(v, m, cx + size, cy + size, cz, color, opacity, 0.4921875f, 0.015625f);
        energyVertex(v, m, cx - size, cy + size, cz, color, opacity, 0.0078125f, 0.015625f);
    }

    private static void energyVertex(VertexConsumer v, Matrix4f m, float x, float y, float z, int color, int opacity, float u, float texV) {
        v.addVertex(m, x, y, z)
                .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, opacity)
                .setUv(u, texV);
    }

    private static void energyVertex(VertexConsumer v, Matrix4f m, Vec3 p, int color, int opacity, float u, float texV) {
        energyVertex(v, m, (float) p.x, (float) p.y, (float) p.z, color, opacity, u, texV);
    }

    // =========================================================================
    // HỆ THỐNG RENDER 3D CHO TẤT CẢ KỸ NĂNG ĐÁNH TAY (CQC) & HINATA & BÁ KHÍ
    // Packing powerMultiplier = styleId * 100.0f + colorIndex * 10.0f + scale(1..9.5f)
    // =========================================================================
    private static final int[] CQC_PALETTE = {
            0xFFE0F7FA, // 0: White-Cyan (Hinata / Rapier)
            0xFFFFD54F, // 1: Gold (Veldora / Holy Guard / Milim)
            0xFF38BDF8, // 2: Storm/Charybdis Cyan-Blue
            0xFFA5F3FC, // 3: Velzard Ice Diamond
            0xFFFF5722, // 4: Velgrynd Crimson Acceleration
            0xFFE879F9, // 5: Chronoa Violet-Time
            0xFFDC2626, // 6: Primordial/Kubo Blood Crimson
            0xFF22C55E, // 7: Marbas/Spirit Emerald
            0xFFF97316, // 8: Geld Heavy Earth Amber
            0xFFC084FC  // 9: Void / Azathoth Purple
    };

    private static void renderCqcTechnique(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float packed = skill.powerMultiplier();
        int styleId = Math.clamp((int) (packed / 100.0f), 0, 11);
        int colorIdx = Math.clamp(((int) (packed / 10.0f)) % 10, 0, CQC_PALETTE.length - 1);
        float scale = Math.max(0.9f, packed % 10.0f);
        int mainColor = CQC_PALETTE[colorIdx];
        int subColor = 0xFFFFFFFF;

        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        Vec3 dir = skill.direction();
        if (dir == null || dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        switch (styleId) {
            case 0 -> { // 3D Sword Crescent Arc + Slash Ribbon
                float r = (1.6f + 1.1f * t) * scale;
                drawOrientedArc(v, m, new Vec3(0, 1.1, 0), dir, right, up, r, 0.35f * scale, -1.25f, 1.25f, 0.25f, mainColor, alpha);
                drawOrientedArc(v, m, new Vec3(0, 1.1, 0), dir, right, up, r * 0.85f, 0.14f * scale, -1.0f, 1.0f, -0.15f, subColor, alpha * 0.9f);
            }
            case 1 -> { // 3D Multi-Thrust Pierce Cones (3-6 Razor Spear Beams)
                int count = 3 + (colorIdx % 3);
                for (int i = 0; i < count; i++) {
                    float spread = (i - (count - 1) * 0.5f) * 0.38f * scale;
                    float yOff = 1.0f + ((i % 2 == 0) ? 0.22f : -0.18f) * scale;
                    Vec3 start = right.scale(spread).add(0, yOff, 0);
                    float reach = (2.8f + t * 2.8f) * scale;
                    Vec3 end = start.add(dir.scale(reach));
                    stroke(v, m, start, end, 0.11f * scale, alpha * 0.85f, mainColor);
                    stroke(v, m, start.add(0, 0.05, 0), end, 0.05f * scale, alpha, subColor);
                    ringAt(v, m, start.add(dir.scale(reach * 0.45f)), dir, right, up, 0.38f * (1.1f - t * 0.5f) * scale, 0.06f, mainColor, alpha * 0.7f);
                }
            }
            case 2 -> { // 3D Expanding Shockwave Rings + 12 Ground Cracks
                float r1 = (1.2f + t * 4.2f) * scale;
                float r2 = (0.6f + t * 2.9f) * scale;
                ring(v, m, 0.12f, r1, 0.28f * (1.0f - t * 0.5f) * scale, mainColor, alpha);
                ring(v, m, 0.35f + t * 0.6f, r2, 0.18f * scale, subColor, alpha * 0.85f);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI * 2.0 / 12.0;
                    Vec3 p0 = new Vec3(Math.cos(a) * 0.5, 0.12, Math.sin(a) * 0.5);
                    Vec3 p1 = new Vec3(Math.cos(a) * r1 * 1.1, 0.25 + t * 0.4, Math.sin(a) * r1 * 1.1);
                    stroke(v, m, p0, p1, 0.09f * scale, alpha * 0.75f, mainColor);
                }
            }
            case 3 -> { // 3D Crossed Claw / X-Rend
                Vec3 center = dir.scale(1.2 * scale).add(0, 1.15, 0);
                float r = (1.4f + 0.9f * t) * scale;
                drawOrientedArc(v, m, center, dir, right, up, r, 0.24f * scale, -1.1f, 1.1f, 0.72f, mainColor, alpha);
                drawOrientedArc(v, m, center, dir, right, up, r, 0.24f * scale, -1.1f, 1.1f, -0.72f, mainColor, alpha);
                drawOrientedArc(v, m, center, dir, right, up, r * 0.82f, 0.10f * scale, -0.9f, 0.9f, 0.0f, subColor, alpha * 0.85f);
            }
            case 4 -> { // 3D Spiral Sonic Dash / Tackle Tunnel
                float len = 4.5f * scale;
                for (int rIdx = 0; rIdx < 5; rIdx++) {
                    float along = ((rIdx / 5.0f) + t * 0.6f) % 1.0f * len;
                    Vec3 c = dir.scale(along).add(0, 1.0, 0);
                    float rad = (0.55f + rIdx * 0.22f) * scale;
                    ringAt(v, m, c, dir, right, up, rad, 0.10f * scale, (rIdx % 2 == 0) ? mainColor : subColor, alpha * 0.85f);
                }
                stroke(v, m, new Vec3(0, 1.0, 0), dir.scale(len).add(0, 1.0, 0), 0.22f * scale, alpha * 0.75f, mainColor);
            }
            case 5 -> { // 3D 360 Spinning Sweep / Tail Whip Halo
                float r = (2.2f + 1.4f * t) * scale;
                float spin = age * 0.35f;
                ring(v, m, 0.95f, r, 0.32f * scale, mainColor, alpha * 0.9f);
                ring(v, m, 1.15f, r * 0.78f, 0.16f * scale, subColor, alpha * 0.8f);
                for (int i = 0; i < 4; i++) {
                    double a = spin + i * Math.PI * 0.5;
                    Vec3 p = new Vec3(Math.cos(a) * r, 1.05, Math.sin(a) * r);
                    stroke(v, m, new Vec3(0, 1.05, 0), p, 0.14f * scale, alpha * 0.65f, mainColor);
                }
            }
            case 6 -> { // 3D Golden Guard Dome & Counter Burst
                float domeR = (1.6f + t * 1.4f) * scale;
                for (int yIdx = 0; yIdx < 4; yIdx++) {
                    float y = 0.25f + yIdx * 0.55f * scale;
                    float sliceR = domeR * (float) Math.sqrt(Math.max(0.15f, 1.0f - (yIdx * 0.22f)));
                    ring(v, m, y, sliceR, 0.10f * scale, (yIdx % 2 == 0) ? mainColor : subColor, alpha * 0.85f);
                }
                for (int s = 0; s < 8; s++) {
                    double a = s * Math.PI * 0.25 + age * 0.15;
                    Vec3 tip = new Vec3(Math.cos(a) * domeR * 1.5, 1.1 + Math.sin(a * 2.0) * 0.4, Math.sin(a) * domeR * 1.5);
                    stroke(v, m, new Vec3(0, 1.0, 0), tip, 0.09f * scale, alpha * 0.75f, subColor);
                }
            }
            case 7 -> { // 3D Uppercut / Rising Sky Vortex
                float h = (3.0f + t * 3.5f) * scale;
                for (int i = 0; i < 16; i++) {
                    float p0 = i / 16.0f;
                    float p1 = (i + 1) / 16.0f;
                    double a0 = p0 * Math.PI * 4.0 + age * 0.45;
                    double a1 = p1 * Math.PI * 4.0 + age * 0.45;
                    float rad0 = (0.4f + p0 * 1.1f) * scale;
                    float rad1 = (0.4f + p1 * 1.1f) * scale;
                    stroke(v, m, new Vec3(Math.cos(a0) * rad0, p0 * h, Math.sin(a0) * rad0),
                            new Vec3(Math.cos(a1) * rad1, p1 * h, Math.sin(a1) * rad1), 0.15f * scale, alpha, mainColor);
                }
                stroke(v, m, Vec3.ZERO, new Vec3(0, h, 0), 0.24f * scale, alpha * 0.8f, subColor);
            }
            case 8 -> { // 3D Aerial Dive / Meteor Crash Funnel
                float topY = (4.0f - t * 2.2f) * scale;
                ring(v, m, 0.15f, (1.0f + t * 3.2f) * scale, 0.28f * scale, mainColor, alpha);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI * 0.25 + age * 0.2;
                    Vec3 topPt = new Vec3(Math.cos(a) * 0.4f * scale, topY, Math.sin(a) * 0.4f * scale);
                    Vec3 botPt = new Vec3(Math.cos(a) * (1.8f + t * 1.6f) * scale, 0.15, Math.sin(a) * (1.8f + t * 1.6f) * scale);
                    stroke(v, m, topPt, botPt, 0.12f * scale, alpha * 0.8f, (i % 2 == 0) ? mainColor : subColor);
                }
            }
            case 9 -> { // 3D Afterimage Silhouette Streak
                for (int step = 0; step < 4; step++) {
                    Vec3 c = dir.scale(-step * 0.9 * scale).add(0, 1.0, 0);
                    float stepAlpha = alpha * (1.0f - step * 0.22f);
                    billboardDisc(v, m, c, 0.65f * scale, mainColor, stepAlpha * 0.5f);
                    ringAt(v, m, c, dir, right, up, 0.75f * scale, 0.08f, subColor, stepAlpha * 0.75f);
                }
            }
            default -> { // 3D Colossal Cyclone / Charybdis Vortex (style 10-11)
                float funnelH = 4.5f * scale;
                for (int l = 0; l < 6; l++) {
                    float y = 0.2f + (l / 6.0f) * funnelH;
                    float rad = (1.2f + l * 0.55f + t * 1.1f) * scale;
                    ring(v, m, y, rad, 0.22f * scale, (l % 2 == 0) ? mainColor : subColor, alpha * 0.85f);
                }
            }
        }
    }

    private static void renderDeadEndRainbow(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float scale = Math.max(1.0f, skill.powerMultiplier());
        Vec3 dir = skill.direction();
        if (dir == null || dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        int[] rainbow = {0xFFFF1744, 0xFFFF9100, 0xFFFFEA00, 0xFF00E676, 0xFF00E5FF, 0xFF2979FF, 0xFFD500F9};
        Vec3 impactCenter = dir.scale(1.6 * scale).add(0, 1.15, 0);

        // 7 Rotating Rainbow Spiritron Orbs + Starburst Rays
        float orbitR = (1.1f + t * 2.6f) * scale;
        for (int i = 0; i < 7; i++) {
            double ang = (Math.PI * 2.0 * i / 7.0) + age * 0.28;
            Vec3 orb = impactCenter.add(right.scale(Math.cos(ang) * orbitR)).add(up.scale(Math.sin(ang) * orbitR));
            billboardDisc(v, m, orb, 0.42f * scale, rainbow[i], alpha);
            stroke(v, m, new Vec3(0, 1.1, 0), orb, 0.11f * scale, alpha * 0.9f, rainbow[i]);
            Vec3 rayOut = impactCenter.add(right.scale(Math.cos(ang) * orbitR * 2.2)).add(up.scale(Math.sin(ang) * orbitR * 2.2)).add(dir.scale(1.8 * scale));
            stroke(v, m, orb, rayOut, 0.09f * scale, alpha * 0.85f, rainbow[i]);
        }

        // Central White-Gold Lance Beam + Expanding Horizon Rings
        stroke(v, m, new Vec3(0, 1.1, 0), impactCenter.add(dir.scale(4.5 * scale)), 0.24f * scale, alpha, 0xFFFFFFFF);
        ring(v, m, 0.15f, (1.4f + t * 4.5f) * scale, 0.26f * scale, 0xFFFFEA00, alpha * 0.85f);
        ringAt(v, m, impactCenter, dir, right, up, (0.9f + t * 2.1f) * scale, 0.16f * scale, 0xFF00E5FF, alpha * 0.9f);
    }

    private static void renderHinataThoughtAccel(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float scale = Math.max(1.0f, skill.powerMultiplier());
        ring(v, m, 0.2f + t * 1.4f, (1.2f + t * 1.6f) * scale, 0.14f, 0xFFFFE082, alpha);
        ring(v, m, 1.1f, 0.95f * scale, 0.10f, 0xFFE0F7FA, alpha * 0.9f);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0 + age * 0.35;
            Vec3 p0 = new Vec3(Math.cos(a) * 0.8 * scale, 0.3, Math.sin(a) * 0.8 * scale);
            Vec3 p1 = new Vec3(Math.cos(a) * 1.4 * scale, 2.2, Math.sin(a) * 1.4 * scale);
            stroke(v, m, p0, p1, 0.07f, alpha * 0.8f, 0xFFFFFFFF);
        }
    }

    private static void renderDemonLordHaki(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float maxR = 26.0f * Math.max(0.5f, skill.powerMultiplier());
        for (int w = 0; w < 3; w++) {
            float waveT = Math.max(0.0f, t - w * 0.14f);
            if (waveT <= 0.0f) continue;
            float r = 1.5f + waveT * maxR;
            int col = (w % 2 == 0) ? 0xFFFACC15 : 0xFFDC2626;
            ring(v, m, 0.25f + w * 0.45f, r, 0.48f * (1.0f - waveT * 0.5f), col, alpha * (1.0f - waveT * 0.4f));
        }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0 + age * 0.12;
            float r = 2.0f + t * maxR * 0.85f;
            stroke(v, m, new Vec3(0, 0.9, 0), new Vec3(Math.cos(a) * r, 0.4 + Math.sin(a * 3.0) * 0.6, Math.sin(a) * r),
                    0.16f, alpha * 0.7f, (i % 2 == 0) ? 0xFFFDE047 : 0xFFA855F7);
        }
    }

    private static void drawOrientedArc(VertexConsumer v, Matrix4f m, Vec3 origin, Vec3 dir, Vec3 right, Vec3 up,
                                        float radius, float halfWidth, float startAng, float endAng, float rollRad, int color, float alpha) {
        int segs = 14;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float cosRoll = (float) Math.cos(rollRad);
        float sinRoll = (float) Math.sin(rollRad);
        Vec3 axisX = right.scale(cosRoll).add(up.scale(sinRoll)).normalize();
        float rIn = Math.max(0.1f, radius - halfWidth);
        float rOut = radius + halfWidth;

        for (int i = 0; i < segs; i++) {
            float a1 = Mth.lerp(i / (float) segs, startAng, endAng);
            float a2 = Mth.lerp((i + 1) / (float) segs, startAng, endAng);
            Vec3 d1 = dir.scale(Math.cos(a1)).add(axisX.scale(Math.sin(a1)));
            Vec3 d2 = dir.scale(Math.cos(a2)).add(axisX.scale(Math.sin(a2)));
            energyVertex(v, m, origin.add(d1.scale(rIn)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, origin.add(d1.scale(rOut)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, origin.add(d2.scale(rOut)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, origin.add(d2.scale(rIn)), color, opacity, 0.875f, 0.5f);
        }
    }

    private static void ringAt(VertexConsumer v, Matrix4f m, Vec3 center, Vec3 normal, Vec3 right, Vec3 up,
                               float radius, float halfWidth, int color, float alpha) {
        int segs = 18;
        int opacity = Math.clamp(Math.round(alpha * 255.0f), 0, 255);
        float rIn = Math.max(0.05f, radius - halfWidth);
        float rOut = radius + halfWidth;
        for (int i = 0; i < segs; i++) {
            double a1 = i * Math.PI * 2.0 / segs;
            double a2 = (i + 1) * Math.PI * 2.0 / segs;
            Vec3 dir1 = right.scale(Math.cos(a1)).add(up.scale(Math.sin(a1)));
            Vec3 dir2 = right.scale(Math.cos(a2)).add(up.scale(Math.sin(a2)));
            energyVertex(v, m, center.add(dir1.scale(rIn)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, center.add(dir1.scale(rOut)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, center.add(dir2.scale(rOut)), color, opacity, 0.875f, 0.5f);
            energyVertex(v, m, center.add(dir2.scale(rIn)), color, opacity, 0.875f, 0.5f);
        }
    }

    /**
     * LỬA TRẮNG (WHITE FLAME): Cầu/Tia sáng trắng-xanh nhạt + vòng ma trận xoay + xoáy lửa trắng 3D
     */
    private static void renderWhiteFlame(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float scale = Math.max(1.0f, skill.powerMultiplier());
        float maxRadius = 6.2f * scale;
        Vec3 dir = skill.direction();
        if (dir == null || dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        // 1) Tia dẫn hỏa trắng-xanh nhạt bắn vào tâm nổ (0..0.28)
        if (t < 0.28f) {
            float beamAlpha = alpha * (1.0f - t / 0.28f);
            Vec3 origin = dir.scale(-12.0 * scale);
            stroke(v, m, origin, Vec3.ZERO, 0.34f * scale, beamAlpha, 0xFFFFFFFF);
            stroke(v, m, origin, Vec3.ZERO, 0.58f * scale, beamAlpha * 0.55f, 0xFFCFFAFE);
            billboardDisc(v, m, Vec3.ZERO, (1.1f + t * 2.0f) * scale, 0xFFFFFFFF, beamAlpha);
        }

        // 2) Sóng xung kích Lửa Trắng mượt trên mặt đất (không vẽ vòng gai rối mắt)
        float circleR = 1.6f + (float) Math.sqrt(t) * (maxRadius - 1.6f);
        ring(v, m, 0.12f, circleR, 0.28f * scale, 0xFFFFFFFF, alpha * 0.72f);
        ring(v, m, 0.18f, circleR * 0.68f, 0.18f * scale, 0xFFCFFAFE, alpha * 0.55f);

        // 3) Chớp sáng lõi mềm lúc mới kích hoạt
        if (t < 0.45f) {
            float flashA = alpha * (1.0f - t / 0.45f);
            billboardDisc(v, m, new Vec3(0, 0.85f * scale, 0), (1.4f + t * 1.8f) * scale, 0xFFFFFFFF, flashA * 0.75f);
        }
    }

    /**
     * CỰC PHIÊN: UZUMAKI (3D CHUẨN NGUYÊN TÁC JJK)
     * - powerMultiplier > 0: Giai đoạn tụ lực 2.0s (xoắn ốc khổng lồ phía sau/trên đầu + cánh tay/xúc tu 3D vặn xoắn ở viền ngoài)
     * - powerMultiplier < 0: Giai đoạn khai hỏa (chùm tia xoắn kép 70m + vòng sóng xung kích + nổ xoáy)
     */
    private static void renderUzumaki(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        Vec3 dir = skill.direction();
        if (dir == null || dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        if (skill.powerMultiplier() >= 0.0f) {
            // GIAI ĐOẠN 1: TỤ XOẮN ỐC KHỔNG LỒ PHÍA SAU LƯNG / TRÊN ĐẦU
            float scale = Math.max(1.0f, skill.powerMultiplier());
            float alpha = Math.min(1.0f, t * 4.0f) * (1.0f - Math.max(0.0f, (t - 0.90f) * 10.0f));
            if (alpha <= 0.02f) return;

            // Tâm khối xoắn ốc nằm phía sau & cao hơn đầu người chơi
            Vec3 vortexCenter = dir.scale(-1.55 * scale).add(0.0, 0.85 * scale, 0.0);
            float compress = 1.0f - Math.max(0.0f, (t - 0.78f) * 3.2f);
            float maxR = (2.6f + 0.6f * (float) Math.sin(t * Math.PI)) * scale * compress;

            // 1) Các vòng xoắn ốc đồng tâm màu Đen-Tím & Trắng Xám (Spiral Bands)
            int spiralArms = 5;
            int segs = 28;
            for (int arm = 0; arm < spiralArms; arm++) {
                double baseAngle = arm * (Math.PI * 2.0 / spiralArms) - age * 0.32;
                int col = (arm % 2 == 0) ? 0xFF7E22CE : 0xFFE2E8F0;
                for (int s = 0; s < segs; s++) {
                    float p0 = s / (float) segs;
                    float p1 = (s + 1) / (float) segs;
                    double a0 = baseAngle + p0 * Math.PI * 4.2;
                    double a1 = baseAngle + p1 * Math.PI * 4.2;
                    float r0 = (0.18f + p0 * maxR);
                    float r1 = (0.18f + p1 * maxR);
                    // Độ sâu 3D hình nón xoáy nhẹ về phía trước
                    Vec3 pt0 = vortexCenter.add(right.scale(Math.cos(a0) * r0)).add(up.scale(Math.sin(a0) * r0)).add(dir.scale((1.0f - p0) * 0.6f * scale));
                    Vec3 pt1 = vortexCenter.add(right.scale(Math.cos(a1) * r1)).add(up.scale(Math.sin(a1) * r1)).add(dir.scale((1.0f - p1) * 0.6f * scale));
                    float thickness = (0.12f + p0 * 0.22f) * scale;
                    stroke(v, m, pt0, pt1, thickness, alpha * 0.9f, col);
                }
            }

            // 2) Vòng xoáy ngoài & Lõi ngưng tụ
            ringAt(v, m, vortexCenter, dir, right, up, maxR * 0.92f, 0.26f * scale, 0xFF4C1D95, alpha * 0.85f);
            ringAt(v, m, vortexCenter, dir, right, up, maxR * 0.55f, 0.18f * scale, 0xFFD8B4FE, alpha * 0.9f);
            billboardDisc(v, m, vortexCenter.add(dir.scale(0.55 * scale)), (0.55f + t * 0.65f) * scale, 0xFFFFFFFF, alpha * 0.95f);

            // 3) Cánh tay / Xúc tu chú linh 3D vặn xoắn nhô ra ở viền ngoài (giống nguyên tác)
            int tendrils = 8;
            for (int k = 0; k < tendrils; k++) {
                double ang = k * (Math.PI * 2.0 / tendrils) + age * 0.12;
                Vec3 root = vortexCenter.add(right.scale(Math.cos(ang) * maxR * 0.85)).add(up.scale(Math.sin(ang) * maxR * 0.85));
                Vec3 elbow = root.add(right.scale(Math.cos(ang + 0.35) * 1.15 * scale))
                        .add(up.scale(Math.sin(ang + 0.35) * 1.15 * scale))
                        .add(dir.scale(0.45 * scale));
                Vec3 hand = elbow.add(right.scale(Math.cos(ang - 0.2) * 0.95 * scale))
                        .add(up.scale(Math.sin(ang - 0.2) * 0.95 * scale))
                        .add(dir.scale(0.65 * scale));
                int tendrilCol = (k % 2 == 0) ? 0xFF94A3B8 : 0xFF6B21A8;
                stroke(v, m, root, elbow, 0.24f * scale, alpha * 0.85f, tendrilCol);
                stroke(v, m, elbow, hand, 0.18f * scale, alpha * 0.9f, 0xFFE2E8F0);
                // 3 ngón tay vuốt nhô ra từ đầu bàn tay
                for (int f = -1; f <= 1; f++) {
                    double fang = ang + f * 0.28;
                    Vec3 fingerTip = hand.add(right.scale(Math.cos(fang) * 0.55 * scale)).add(up.scale(Math.sin(fang) * 0.55 * scale)).add(dir.scale(0.35 * scale));
                    stroke(v, m, hand, fingerTip, 0.07f * scale, alpha * 0.8f, 0xFFFFFFFF);
                }
            }
        } else {
            // GIAI ĐOẠN 2: KHAI HỎA CHÙM TIA XOẮN KÉP CỰC ĐẠI
            float scale = Math.max(1.0f, -skill.powerMultiplier());
            float alpha = (float) Math.sin(t * Math.PI);
            if (alpha <= 0.02f) return;

            float beamLen = Math.min(72.0f, 48.0f + scale * 7.0f) * Math.min(1.0f, t * 4.5f);
            Vec3 muzzle = Vec3.ZERO;
            Vec3 tip = dir.scale(beamLen);

            // 1) Lõi tia trắng-tím cực sáng
            stroke(v, m, muzzle, tip, 0.65f * scale, alpha, 0xFFFFFFFF);
            stroke(v, m, muzzle, tip, 1.15f * scale, alpha * 0.72f, 0xFFA855F7);
            billboardDisc(v, m, muzzle, 1.8f * scale, 0xFFFFFFFF, alpha);

            // 2) Chùm tia xoắn kép (Double Helix) quấn quanh lõi
            int helixSteps = 32;
            for (int h = 0; h < 2; h++) {
                double phase = h * Math.PI - age * 0.55;
                int hCol = (h == 0) ? 0xFF7E22CE : 0xFFE2E8F0;
                for (int s = 0; s < helixSteps; s++) {
                    float p0 = s / (float) helixSteps;
                    float p1 = (s + 1) / (float) helixSteps;
                    double a0 = phase + p0 * Math.PI * 8.0;
                    double a1 = phase + p1 * Math.PI * 8.0;
                    float rad = (0.75f + 0.55f * (float) Math.sin(p0 * Math.PI)) * scale;
                    Vec3 pt0 = dir.scale(p0 * beamLen).add(right.scale(Math.cos(a0) * rad)).add(up.scale(Math.sin(a0) * rad));
                    Vec3 pt1 = dir.scale(p1 * beamLen).add(right.scale(Math.cos(a1) * rad)).add(up.scale(Math.sin(a1) * rad));
                    stroke(v, m, pt0, pt1, 0.34f * scale, alpha * 0.9f, hCol);
                }
            }

            // 3) 5 vòng sóng xung kích Mach Rings dọc theo tia bắn
            for (int r = 0; r < 5; r++) {
                float distAlong = ((r + 0.4f) / 5.0f) * beamLen * 0.85f;
                float ringR = (1.4f + r * 0.55f + t * 1.8f) * scale;
                ringAt(v, m, dir.scale(distAlong), dir, right, up, ringR, 0.24f * scale,
                        (r % 2 == 0) ? 0xFFE2E8F0 : 0xFFA855F7, alpha * 0.85f);
            }

            // 4) Vụ nổ xoáy ở đầu tia
            billboardDisc(v, m, tip, (2.4f + t * 3.2f) * scale, 0xFFD8B4FE, alpha * 0.85f);
            ringAt(v, m, tip, dir, right, up, (3.0f + t * 5.5f) * scale, 0.45f * scale, 0xFFFFFFFF, alpha * 0.85f);
        }
    }

    /**
     * TAKAMURA SLASH 3D:
     * - powerMultiplier > 0: Trảm Không Xuyên Tòa Nhà (Sóng kiếm khí bán nguyệt 35m + vệt chém trắng-đỏ)
     * - powerMultiplier < 0: Loạn Trảm Không Gian (Lồng lưới 14 nhát chém 3D bao vây)
     */
    private static void renderTakamuraSlash(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        Vec3 dir = skill.direction();
        if (dir == null || dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        dir = dir.normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(dir).normalize();

        if (skill.powerMultiplier() >= 0.0f) {
            float scale = Math.max(1.0f, skill.powerMultiplier());
            float dist = t * 28.0f * scale;
            Vec3 wavePos = dir.scale(dist);
            drawOrientedArc(v, m, wavePos, dir, right, up, 3.8f * scale, 0.55f * scale, -1.25f, 1.25f, 0.25f, 0xFFFFFFFF, alpha);
            drawOrientedArc(v, m, wavePos, dir, right, up, 3.4f * scale, 0.35f * scale, -1.15f, 1.15f, 0.25f, 0xFFDC2626, alpha * 0.85f);
            stroke(v, m, Vec3.ZERO, wavePos.add(dir.scale(4.0)), 0.14f * scale, alpha * 0.7f, 0xFFE2E8F0);
        } else {
            float radius = Math.max(4.0f, -skill.powerMultiplier() * 4.5f);
            for (int i = 0; i < 14; i++) {
                double a1 = i * 1.73 + 0.4;
                double a2 = a1 + Math.PI * 0.85;
                float y1 = (float) Math.sin(i * 2.1) * radius * 0.45f;
                float y2 = (float) Math.cos(i * 1.9) * radius * 0.45f;
                Vec3 p1 = new Vec3(Math.cos(a1) * radius, y1, Math.sin(a1) * radius);
                Vec3 p2 = new Vec3(Math.cos(a2) * radius, y2, Math.sin(a2) * radius);
                int col = (i % 3 == 0) ? 0xFFDC2626 : 0xFFFFFFFF;
                stroke(v, m, p1, p2, (0.16f + (1.0f - t) * 0.12f), alpha * 0.92f, col);
            }
            ring(v, m, 0.15f, radius * (0.7f + t * 0.3f), 0.25f, 0xFFE2E8F0, alpha * 0.75f);
        }
    }

    /**
     * LÃNH ĐỊA MAHITO: TỰ BẾ VIÊN ĐỐN KHỎA (3D Vòm tối + Hàng chục bàn tay đan xen)
     */
    private static void renderMahitoDomain(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = Math.min(1.0f, t * 5.0f) * Math.min(1.0f, (1.0f - t) * 5.0f);
        if (alpha <= 0.02f) return;

        float radius = 15.8f * Math.min(1.0f, t * 4.5f);
        // Đường viền kết giới linh hồn phát sáng tím-xanh nhẹ ở đáy & đỉnh vòm
        ring(v, m, 0.12f, radius, 0.35f, 0xFF9333EA, alpha * 0.75f);
        ring(v, m, 0.20f, radius * 0.65f, 0.18f, 0xFF22D3EE, alpha * 0.42f);
        ring(v, m, 11.5f, radius * 0.48f, 0.20f, 0xFF7E22CE, alpha * 0.45f);
    }

    /**
     * LÃNH ĐỊA MAHITO (PASS 2 - NON-ADDITIVE): Vòm kết giới đen-tím kín + Bàn tay 3D 5 ngón khớp gập chi tiết
     */
    private static void renderMahitoDomainSolid(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = Math.min(1.0f, t * 5.0f) * Math.min(1.0f, (1.0f - t) * 5.0f);
        if (alpha <= 0.02f) return;

        float radius = 15.8f * Math.min(1.0f, t * 4.5f);

        // 1) Vòm kết giới đen-tím kín (14 múi ngang x 5 tầng cao)
        int azSegs = 14;
        int elSegs = 5;
        int domeOp = Math.clamp(Math.round(alpha * 195.0f), 0, 255);
        for (int e = 0; e < elSegs; e++) {
            double phi0 = (e / (double) elSegs) * (Math.PI * 0.5);
            double phi1 = ((e + 1) / (double) elSegs) * (Math.PI * 0.5);
            float y0 = (float) (Math.sin(phi0) * radius * 0.85f);
            float y1 = (float) (Math.sin(phi1) * radius * 0.85f);
            float r0 = (float) (Math.cos(phi0) * radius);
            float r1 = (float) (Math.cos(phi1) * radius);
            int col = (e % 2 == 0) ? 0xFF0D0418 : 0xFF17082B;

            for (int a = 0; a < azSegs; a++) {
                double th0 = a * (Math.PI * 2.0 / azSegs);
                double th1 = (a + 1) * (Math.PI * 2.0 / azSegs);
                Vec3 p00 = new Vec3(Math.cos(th0) * r0, y0, Math.sin(th0) * r0);
                Vec3 p10 = new Vec3(Math.cos(th1) * r0, y0, Math.sin(th1) * r0);
                Vec3 p11 = new Vec3(Math.cos(th1) * r1, y1, Math.sin(th1) * r1);
                Vec3 p01 = new Vec3(Math.cos(th0) * r1, y1, Math.sin(th0) * r1);
                energyVertex(v, m, p00, col, domeOp, 0.875f, 0.5f);
                energyVertex(v, m, p10, col, domeOp, 0.875f, 0.5f);
                energyVertex(v, m, p11, 0xFF1E0B36, domeOp, 0.875f, 0.5f);
                energyVertex(v, m, p01, 0xFF1E0B36, domeOp, 0.875f, 0.5f);
            }
        }

        // 2) 12 Bàn tay 3D chi tiết mọc quanh chu vi vòm vươn vào tâm
        for (int h = 0; h < 12; h++) {
            double ang = h * (Math.PI * 2.0 / 12.0) + age * 0.012;
            float baseR = radius * 0.86f;
            float sway = (float) Math.sin(age * 0.07 + h * 1.1) * 0.45f;
            Vec3 wrist = new Vec3(Math.cos(ang) * baseR, 0.4 + (h % 3) * 1.2, Math.sin(ang) * baseR);
            Vec3 palm = new Vec3(Math.cos(ang) * (baseR * 0.66), 3.4 + sway, Math.sin(ang) * (baseR * 0.66));
            drawDetailedHand3D(v, m, wrist, palm, (float) ang, 1.0f, alpha * 0.94f);
        }

        // 3) 10 Bàn tay nhợt nhạt mọc từ mặt sàn bên trong vươn lên
        for (int ih = 0; ih < 10; ih++) {
            double ang = ih * (Math.PI * 2.0 / 10.0) + 0.4 - age * 0.015;
            double r = 3.2 + (ih % 3) * 2.4;
            Vec3 wrist = new Vec3(Math.cos(ang) * r, 0.0, Math.sin(ang) * r);
            Vec3 palm = wrist.add(-Math.cos(ang) * 0.6, 1.9 + Math.sin(age * 0.09 + ih) * 0.35, -Math.sin(ang) * 0.6);
            drawDetailedHand3D(v, m, wrist, palm, (float) ang, 0.55f, alpha * 0.90f);
        }
    }

    private static void drawDetailedHand3D(VertexConsumer v, Matrix4f m, Vec3 wrist, Vec3 palm, float ang, float scale, float alpha) {
        Vec3 tan = new Vec3(-Math.sin(ang), 0, Math.cos(ang));
        Vec3 inDir = new Vec3(-Math.cos(ang), 0.25, -Math.sin(ang)).normalize();
        // Cẳng tay & lòng bàn tay (tông da nhợt + viền khâu tím tối)
        stroke(v, m, wrist, palm, 0.30f * scale, alpha, 0xFF3B2440);
        stroke(v, m, wrist, palm, 0.23f * scale, alpha, 0xFFD6C7C7);
        Vec3 palmL = palm.subtract(tan.scale(0.38 * scale));
        Vec3 palmR = palm.add(tan.scale(0.38 * scale));
        stroke(v, m, palmL, palmR, 0.22f * scale, alpha, 0xFFE2D4D4);

        // 5 Ngón tay có khớp gập 2 đốt tự nhiên
        for (int f = -2; f <= 2; f++) {
            double spread = f * 0.24;
            Vec3 knuckle = palm.add(tan.scale(f * 0.17 * scale)).add(0, (f == -2 ? -0.18 : 0.12) * scale, 0);
            Vec3 fingerDir = inDir.add(tan.scale(spread)).add(0, 0.42, 0).normalize();
            float len1 = (f == -2 ? 0.65f : 0.95f) * scale;
            float len2 = (f == -2 ? 0.50f : 0.80f) * scale;
            Vec3 mid = knuckle.add(fingerDir.scale(len1));
            Vec3 curlDir = inDir.add(tan.scale(spread * 0.5)).add(0, -0.35, 0).normalize();
            Vec3 tip = mid.add(curlDir.scale(len2));

            stroke(v, m, knuckle, mid, 0.095f * scale, alpha, 0xFF4A344D);
            stroke(v, m, knuckle, mid, 0.072f * scale, alpha, 0xFFE8DADA);
            stroke(v, m, mid, tip, 0.075f * scale, alpha, 0xFF4A344D);
            stroke(v, m, mid, tip, 0.055f * scale, alpha, 0xFFF1E6E6);
        }
    }

    /**
     * ĐÀN BIWA NAKIME & VÔ HẠN THÀNH: Cửa trượt Shoji 3D xoay tròn / Ép Tường / Sụp Đổ Thành
     */
    private static void renderNakimeShoji(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float power = skill.powerMultiplier();
        if (power < 0.0f) {
            // Cửa Shoji bay lơ lửng xoay tròn trong Vô Hạn Thành
            int doors = 8;
            for (int i = 0; i < doors; i++) {
                double ang = i * (Math.PI * 2.0 / doors) + age * 0.02;
                double dist = 10.0 + (i % 3) * 5.0;
                double dy = Math.sin(age * 0.04 + i * 1.3) * 3.5;
                Vec3 c = new Vec3(Math.cos(ang) * dist, dy, Math.sin(ang) * dist);
                drawShojiDoor3D(v, m, c, (float) (ang + age * 0.03), 1.8f, 3.0f, alpha * 0.72f);
            }
            return;
        }

        // Vòng sóng âm Biwa dưới chân/tâm
        ring(v, m, 0.15f, (1.5f + t * 5.5f) * power, 0.25f, 0xFFF59E0B, alpha * 0.85f);
        ring(v, m, 0.22f, (1.0f + t * 3.8f) * power, 0.18f, 0xFFFEF3C7, alpha * 0.8f);

        if (power >= 2.0f) {
            // Tuyệt Kỹ Vô Hạn Sụp Đổ: Cột gỗ & Cửa Shoji khổng lồ giáng xuống
            float dropY = (1.0f - Math.min(1.0f, t * 2.2f)) * 18.0f;
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI / 3.0) + 0.3;
                Vec3 p = new Vec3(Math.cos(a) * 6.5, dropY, Math.sin(a) * 6.5);
                stroke(v, m, p, p.add(0, 10.0, 0), 0.75f, alpha * 0.9f, 0xFF78350F);
                drawShojiDoor3D(v, m, p.add(0, 4.0, 0), (float) a, 2.4f, 4.2f, alpha * 0.85f);
            }
        } else {
            // 2-4 Cửa Shoji 3D khép/xoay quanh mục tiêu
            int count = 4;
            float spread = Math.max(0.8f, (1.0f - t) * 4.5f) * power;
            for (int i = 0; i < count; i++) {
                double a = i * (Math.PI * 0.5) + age * 0.08;
                Vec3 dc = new Vec3(Math.cos(a) * spread, 1.5, Math.sin(a) * spread);
                drawShojiDoor3D(v, m, dc, (float) a, 1.5f, 2.8f, alpha * 0.88f);
            }
        }
    }

    private static void drawShojiDoor3D(VertexConsumer v, Matrix4f m, Vec3 center, float yaw, float halfW, float halfH, float alpha) {
        Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        Vec3 up = new Vec3(0, 1, 0);
        // Khung gỗ tối & giấy hổ phách ấm
        stroke(v, m, center.subtract(right.scale(halfW)).subtract(up.scale(halfH)),
                center.add(right.scale(halfW)).subtract(up.scale(halfH)), 0.14f, alpha, 0xFF451A03);
        stroke(v, m, center.subtract(right.scale(halfW)).add(up.scale(halfH)),
                center.add(right.scale(halfW)).add(up.scale(halfH)), 0.14f, alpha, 0xFF451A03);
        stroke(v, m, center.subtract(right.scale(halfW)).subtract(up.scale(halfH)),
                center.subtract(right.scale(halfW)).add(up.scale(halfH)), 0.14f, alpha, 0xFF451A03);
        stroke(v, m, center.add(right.scale(halfW)).subtract(up.scale(halfH)),
                center.add(right.scale(halfW)).add(up.scale(halfH)), 0.14f, alpha, 0xFF451A03);
        // Lõi giấy Shoji phát sáng hổ phách
        int op = Math.clamp(Math.round(alpha * 145.0f), 0, 255);
        Vec3 bl = center.subtract(right.scale(halfW)).subtract(up.scale(halfH));
        Vec3 br = center.add(right.scale(halfW)).subtract(up.scale(halfH));
        Vec3 tr = center.add(right.scale(halfW)).add(up.scale(halfH));
        Vec3 tl = center.subtract(right.scale(halfW)).add(up.scale(halfH));
        energyVertex(v, m, bl, 0xFFFDE68A, op, 0.0f, 0.0f);
        energyVertex(v, m, br, 0xFFFDE68A, op, 1.0f, 0.0f);
        energyVertex(v, m, tr, 0xFFF59E0B, op, 1.0f, 1.0f);
        energyVertex(v, m, tl, 0xFFF59E0B, op, 0.0f, 1.0f);
    }

    /**
     * HẮC LÔI GIÔNG (PASS 1 - ADDITIVE): Hào quang tím điện & sóng xung kích mặt đất
     */
    private static void renderBlackLightning(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float power = Math.max(0.6f, skill.powerMultiplier());
        int seed = Float.floatToRawIntBits((float) skill.center().x) * 31 + Float.floatToRawIntBits((float) skill.center().z);

        // Sóng xung kích mặt đất (tím điện mảnh)
        ring(v, m, 0.15f, (0.6f + t * 3.4f) * power, 0.18f, 0xFF9333EA, alpha * 0.82f);
        ring(v, m, 0.22f, (0.3f + t * 2.0f) * power, 0.10f, 0xFFC084FC, alpha * 0.55f);

        // Viền điện tím mảnh quanh tia sét chính
        int segs = 22;
        Vec3 prev = new Vec3(0, 24.0, 0);
        for (int i = 1; i <= segs; i++) {
            float fy = 24.0f * (1.0f - i / (float) segs);
            double jx = (i == segs) ? 0.0 : Math.sin(seed * 0.19 + i * 3.7 + age * 0.65) * 0.85 + Math.cos(i * 7.3 + seed) * 0.35;
            double jz = (i == segs) ? 0.0 : Math.cos(seed * 0.23 + i * 4.1 - age * 0.55) * 0.85 + Math.sin(i * 6.9 - seed) * 0.35;
            Vec3 next = new Vec3(jx, fy, jz);
            stroke(v, m, prev, next, 0.30f * power, alpha * 0.48f, 0xFF7E22CE);
            prev = next;
        }
    }

    /**
     * HẮC LÔI GIÔNG (PASS 2 - NON-ADDITIVE): Lõi sét đen tuyền thật sự (#05020A) + 22 khúc gãy + tia nhánh & mây giông
     */
    private static void renderBlackLightningSolid(VertexConsumer v, Matrix4f m, ActiveSkillInstance skill, float age) {
        float t = Math.clamp(age / Math.max(1.0f, skill.totalTicks()), 0.0f, 1.0f);
        float alpha = (float) Math.sin(t * Math.PI);
        if (alpha <= 0.02f) return;

        float power = Math.max(0.6f, skill.powerMultiplier());
        int seed = Float.floatToRawIntBits((float) skill.center().x) * 31 + Float.floatToRawIntBits((float) skill.center().z);

        // Vòng mây giông đen tím trên cao
        ring(v, m, 23.5f, 3.2f * power, 1.4f, 0xFF120820, alpha * 0.78f);

        int segs = 22;
        Vec3 prev = new Vec3(0, 24.0, 0);
        for (int i = 1; i <= segs; i++) {
            float fy = 24.0f * (1.0f - i / (float) segs);
            double jx = (i == segs) ? 0.0 : Math.sin(seed * 0.19 + i * 3.7 + age * 0.65) * 0.85 + Math.cos(i * 7.3 + seed) * 0.35;
            double jz = (i == segs) ? 0.0 : Math.cos(seed * 0.23 + i * 4.1 - age * 0.55) * 0.85 + Math.sin(i * 6.9 - seed) * 0.35;
            Vec3 next = new Vec3(jx, fy, jz);

            // Lõi đen tuyền thật sự & viền tím đậm
            stroke(v, m, prev, next, 0.19f * power, alpha * 0.90f, 0xFF3B0764);
            stroke(v, m, prev, next, 0.11f * power, alpha * 0.98f, 0xFF05020A);

            // Tia nhánh phụ ziczac 2 khúc
            if (i >= 3 && i <= segs - 3 && (i + Math.abs(seed)) % 3 == 0) {
                Vec3 mid = next.add(jx * 1.4, -1.6, jz * 1.4);
                Vec3 end = mid.add(jx * 1.2 + Math.cos(i * 2.1) * 0.7, -1.8, jz * 1.2 + Math.sin(i * 2.5) * 0.7);
                stroke(v, m, next, mid, 0.08f * power, alpha * 0.88f, 0xFF3B0764);
                stroke(v, m, next, mid, 0.05f * power, alpha * 0.96f, 0xFF05020A);
                stroke(v, m, mid, end, 0.04f * power, alpha * 0.85f, 0xFF05020A);
            }
            prev = next;
        }
    }
}
