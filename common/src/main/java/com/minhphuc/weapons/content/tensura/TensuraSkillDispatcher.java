package com.minhphuc.weapons.content.tensura;

import com.minhphuc.weapons.content.darkgathering.ReverseVelocityIaijutsuAbility;
import com.minhphuc.weapons.content.darkgathering.RykuzinSinkaAbility;
import com.minhphuc.weapons.content.darkgathering.SeerFleshAbility;
import com.minhphuc.weapons.content.darkgathering.TaisuiExtinctionStarsAbility;
import com.minhphuc.weapons.content.darkgathering.TengaiKyuseiSwordAbility;
import com.minhphuc.weapons.content.divine.FaithAndGraceAbility;
import com.minhphuc.weapons.content.divine.JacobsLadderAbility;
import com.minhphuc.weapons.content.divine.PurificationPillarAbility;
import com.minhphuc.weapons.content.divine.SanctuaryDisintegrationAbility;
import com.minhphuc.weapons.content.evolution.EvolvedSkillHelper;
import com.minhphuc.weapons.content.evolution.InfiniteDragonPrisonAbility;
import com.minhphuc.weapons.content.evolution.UniversalSenseAbility;
import com.minhphuc.weapons.network.ClientboundOpenMaterialCreationPacket;
import com.minhphuc.weapons.network.ClientboundOpenRaphaelPacket;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundAzathothActionPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class TensuraSkillDispatcher {

    public static int getSkillCount(boolean hasCreation) {
        return hasCreation ? 41 : 40;
    }

    public static String getSkillName(ServerPlayer player, int index, boolean hasCreation) {
        if (index < 0 || index >= getSkillCount(hasCreation)) {
            return "§7Chưa chọn";
        }
        boolean urielActive = EvolvedSkillHelper.isUrielDefenseActive(player);
        boolean rykuzinActive = RykuzinSinkaAbility.isActive(player);
        boolean clairvoyanceActive = MagiculesManager.isMagiculeClairvoyanceActive(player);
        boolean aegisActive = MagiculesManager.isMagiculeAegisActive(player);
        int adj = (!hasCreation && index >= 14) ? index + 1 : index;
        int displayNum = index + 1;
        return switch (adj) {
            case 0 -> "§e§l" + displayNum + ". Linh Tử Băng Hoại (Disintegration)";
            case 1 -> "§b§l" + displayNum + ". Tà Khứ Vũ Thê Tử (Jacob's Ladder)";
            case 2 -> "§a§l" + displayNum + ". Phép Màu Của Thần Linh (Miracle of the Gods)";
            case 3 -> "§d§l" + displayNum + ". Bí Ẩn Của Đức Tin Và Ân Sủng (Faith and Grace)";
            case 4 -> "§4§l" + displayNum + ". Ngày Tận Thế (Apocalypse)";
            case 5 -> "§5§l" + displayNum + ". Bạo Thực Vương (Beelzebuth)";
            case 6 -> "§c§l" + displayNum + ". Phẫn Nộ Vương: Long Tinh Bộc Viêm Bá (Dragon Nova)";
            case 7 -> "§e§l" + displayNum + ". Thần Nộ: Tuyệt Diệt Tinh Tú (Extinction Stars)";
            case 8 -> "§2§l" + displayNum + ". Thị Thực (Seer Flesh)";
            case 9 -> "§3§l" + displayNum + ". Đánh Dấu (Spatial Mark)";
            case 10 -> "§b§l" + displayNum + ". Dịch Chuyển (Spatial Teleportation)";
            case 11 -> "§6§l" + displayNum + ". Cú Bắn Granit (Granite Blast)";
            case 12 -> "§f§l" + displayNum + ". Nghịch Thời Nhất Trảm (Reverse-Time Slash)";
            case 13 -> "§c§l" + displayNum + ". Bạt Đao Thuật Vận Tốc Ngược (Reverse-Velocity Iaijutsu)";
            case 14 -> "§6§l" + displayNum + ". Sáng Tạo Vật Chất: Ngưng Tụ Thần Khí (Material Creation)";
            case 15 -> "§a§l" + displayNum + ". Kháng Ma Kết Giới (Anti-Magic Barrier)";
            case 16 -> "§b§l" + displayNum + ". Đa Trùng Kết Giới (Multilayer Barrier)";
            case 17 -> "§f§l" + displayNum + ". Zone Track (Pure White Beam)";
            case 18 -> "§b§l" + displayNum + ". Cảm Nhận Vạn Năng (Universal Sense)";
            case 19 -> "§6§l" + displayNum + ". Lồng Giam Vô Hạn (Infinite Dragon Prison)";
            case 20 -> "§e§l" + displayNum + ". Phòng Ngự Tuyệt Đối Của Uriel (" + (urielActive ? "§a§lBẬT§e§l" : "§c§lTẮT§e§l") + ")";
            case 21 -> "§e§l" + displayNum + ". Tiên Tri: Rykuzin Sinka (" + (rykuzinActive ? "§a§lBẬT§e§l" : "§c§lTẮT§e§l") + ")";
            case 22 -> "§4§l" + displayNum + ". Hắc Viêm Ngục (Hellflare)";
            case 23 -> "§c§l" + displayNum + ". Hắc Viêm Hỏa Cầu (Dark Flame Shot)";
            case 24 -> "§4§l" + displayNum + ". Lời Chúc Tử Vong (Death Blessing)";
            case 25 -> "§6§l" + displayNum + ". Siêu Tân Tinh (Supernova)";
            case 26 -> "§c§l" + displayNum + ". Phong Sát Kĩ Năng (Skill Nullification)";
            case 27 -> "§5§l" + displayNum + ". Thần Hư Không Azathoth (Void God Azathoth)";
            case 28 -> "§6§l" + displayNum + ". Ban Danh Xưng (Naming Ability)";
            case 29 -> "§b§l" + displayNum + ". Dị Giới Thần Môn (Dimensional Sanctuary)";
            case 30 -> "§3§l" + displayNum + ". Triệu Hồi Bạo Phong Long Veldora (Summon Veldora)";
            case 31 -> "§b§l" + displayNum + ". Thông Tuệ Vương Raphael (Kỹ Năng)";
            case 32 -> "§5§l" + displayNum + ". Dạ Dày Vô Hạn Azathoth (Quản Lý Hấp Thụ)";
            case 33 -> "§b§l" + displayNum + ". Đại Chuyển Di Quân Đoàn (80m Army Teleport)";
            case 34 -> "§b§l" + displayNum + ". Thấu Thị Ma Tố (" + (clairvoyanceActive ? "§a§lBẬT§b§l" : "§c§lTẮT§b§l") + ")";
            case 35 -> "§b§l" + displayNum + ". Khiên Ma Tố Chuyển Hóa (" + (aegisActive ? "§a§lBẬT§b§l" : "§c§lTẮT§b§l") + ")";
            case 36 -> "§6§l" + displayNum + ". Ma Vương Bá Khí (Demon Lord's Haki)";
            case 37 -> "§d§l" + displayNum + ". Kẻ Tham Lam (Greedy One)";
            case 38 -> "§5§l" + displayNum + ". Hư Vô Phóng Thích: Chung Cực Hắc Quang (Void Discharge)";
            case 39 -> "§f§l" + displayNum + ". Lửa Trắng (White Flame)";
            case 40 -> "§5§l" + displayNum + ". Hắc Lôi Giông (Black Lightning Tempest)";
            default -> "§7Chưa chọn";
        };
    }

    /**
     * LỌC KỸ NĂNG CÓ THỂ HOẠT ĐỘNG TRONG KHÁNG MA KẾT GIỚI:
     * - Kháng Ma Kết Giới triệt tiêu nồng độ Ma Tố (Magicules) của ma vật và ác ma.
     * - Các kỹ năng được phép sử dụng:
     *   1. Phong Sát Kỹ Năng (Skill Nullification) - Phá vỡ và giải trừ kết giới từ bên trong!
     *   2. Thánh Pháp Thuật Linh Tử (Disintegration, Jacob's Ladder, Miracle of the Gods, Faith & Grace) - Hạt Linh Tử nhỏ hơn ma tố, xuyên thủng kết giới theo chuẩn nguyên tác Tensura!
     *   3. Kiếm Thuật Thuần Vật Lý (Nghịch Thời Nhất Trảm, Bạt Đao Thuật Vận Tốc Ngược) - Động năng và thể lực cơ bắp thuần túy.
     *   4. Giác Quan & Tâm Trí (Tiên Tri Rykuzin Sinka, Cảm Nhận Vạn Năng) - Sóng não và nhận thức sinh học.
     *   5. Dị Giới Thần Môn & Sáng Tạo Vật Chất - Cổng không gian thoát hiểm khẩn cấp và đúc vũ khí.
     */
    public static boolean isSkillAllowedInAntiMagicBarrier(int index, boolean hasCreation) {
        // Nhóm 1: Thánh Thuật Linh Tử (Spiritrons)
        if (index >= 0 && index <= 3) return true;

        // Nhóm 2: Kiếm Thuật Vật Lý & Đao Pháp
        if (index == 12 || index == 13) return true;

        if (hasCreation) {
            if (index == 14) return true; // Sáng Tạo Vật Chất
            if (index == 18) return true; // Cảm Nhận Vạn Năng
            if (index == 21) return true; // Tiên Tri: Rykuzin Sinka
            if (index == 26) return true; // Phong Sát Kỹ Năng
            if (index == 29) return true; // Dị Giới Thần Môn
            if (index == 31) return true; // Trí Tuệ Vương Raphael
            if (index == 38) return true; // Hư Vô Phóng Thích
        } else {
            if (index == 17) return true; // Cảm Nhận Vạn Năng
            if (index == 20) return true; // Tiên Tri: Rykuzin Sinka
            if (index == 25) return true; // Phong Sát Kỹ Năng
            if (index == 28) return true; // Dị Giới Thần Môn
            if (index == 30) return true; // Trí Tuệ Vương Raphael
            if (index == 37) return true; // Hư Vô Phóng Thích
        }
        return false;
    }

    public static int getCooldownTicksForSkill(int index, boolean hasCreation) {
        return 0;
    }

    public static void executeSkill(ServerLevel level, ServerPlayer player, int index, boolean hasCreation) {
        // Kháng Ma Kết Giới (Anti-Magic Barrier) triệt tiêu ma pháp & ma tố:
        // LỌC KỸ NĂNG: Chỉ cho phép các kỹ năng KHÔNG dùng ma tố hoạt động:
        if (AntiMagicBarrierManager.isInBarrier(level, player.position())) {
            if (!isSkillAllowedInAntiMagicBarrier(index, hasCreation)) {
                player.displayClientMessage(
                        Component.literal("§c⚠️ [KHÁNG MA KẾT GIỚI] Kỹ năng này sử dụng Ma Tố nên bị phong ấn! Bạn chỉ có thể dùng: §ePhong Sát Kỹ Năng (phá kết giới), Thánh Thuật Linh Tử (Disintegration, Jacob), Kiếm Thuật Vật Lý (Bạt Đao, Nghịch Thời), Tiên Tri, hoặc Dị Giới Thần Môn!"),
                        true
                );
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
                return;
            }
        }

        // Kiểm tra trạng thái bị Phong Sát Kỹ Năng (Vô hiệu TOÀN BỘ skill dù của ai)
        if (SkillNullificationAbility.isEntitySkillSealed(player)) {
            long secs = SkillNullificationAbility.getRemainingSealSeconds(player);
            player.displayClientMessage(
                    Component.literal("§c⚠️ Bạn đang bị [PHONG SÁT KỸ NĂNG]! Toàn bộ kỹ năng bị vô hiệu hóa hoàn toàn (còn " + secs + "s)!"),
                    true
            );
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F);
            return;
        }

        int rykuzinIndex = hasCreation ? 21 : 20;

        // Nếu đang bật Tiên Tri và dùng skill khác -> Tự động tắt Tiên Tri
        if (index != rykuzinIndex && RykuzinSinkaAbility.isActive(player)) {
            RykuzinSinkaAbility.deactivate(player);
            player.displayClientMessage(
                    Component.literal("§e[TIÊN TRI] §fKỹ năng Tiên Tri đã tự động tắt khi thi triển kỹ năng khác."),
                    true
            );
        }

        // Nếu đang kích hoạt Tuyệt Diệt Tinh Tú thì chỉ cho phép kết hợp kích hoạt Thị Thực (Chiêu 9 - index 8)
        if (index != 7 && index != 8 && TaisuiExtinctionStarsAbility.isTaisuiActive(player)) {
            player.displayClientMessage(
                    Component.literal("§c⚠️ Đang trong trạng thái Tuyệt Diệt Tinh Tú! Chỉ có thể kết hợp kích hoạt Thị Thực!"),
                    true
            );
            return;
        }

        // Kiểm tra & kích hoạt Cooldown theo từng kỹ năng (ở chế độ Sinh Tồn)
        int cdTicks = getCooldownTicksForSkill(index, hasCreation);
        if (cdTicks > 0 && !TensuraSkillHelper.checkAndStartCooldown(player, "lord_" + index, cdTicks, getSkillName(player, index, hasCreation))) {
            return;
        }

        try {
            if (hasCreation) {
                switch (index) {
                    case 0 -> SanctuaryDisintegrationAbility.cast(level, player, ItemStack.EMPTY);
                    case 1 -> JacobsLadderAbility.cast(level, player, ItemStack.EMPTY);
                    case 2 -> PurificationPillarAbility.cast(level, player, ItemStack.EMPTY);
                    case 3 -> FaithAndGraceAbility.cast(level, player);
                    case 4 -> ApocalypseAbility.cast(level, player);
                    case 5 -> {
                        if (player.isShiftKeyDown()) {
                            if (player.getXRot() > 35.0F) {
                                BeelzebuthAbility.castTidalRelease(level, player);
                            } else {
                                BeelzebuthAbility.castWaterBlade(level, player);
                            }
                        } else {
                            BeelzebuthAbility.executeBeelzebuth(level, player);
                        }
                    }
                    case 6 -> DragonNovaAbility.cast(level, player);
                    case 7 -> TaisuiExtinctionStarsAbility.cast(level, player);
                    case 8 -> SeerFleshAbility.cast(level, player);
                    case 9 -> SpatialTeleportAbility.castMark(level, player);
                    case 10 -> SpatialTeleportAbility.castTeleport(level, player);
                    case 11 -> HorizontalHolyBeamAbility.cast(level, player);
                    case 12 -> TengaiKyuseiSwordAbility.castReverseTimeSlash(level, player);
                    case 13 -> ReverseVelocityIaijutsuAbility.castReverseVelocityIai(level, player);
                    case 14 -> ModMessages.sendToPlayer(new ClientboundOpenMaterialCreationPacket(), player);
                    case 15 -> AntiMagicBarrierManager.castPlayerBarrier(level, player);
                    case 16 -> MultilayerBarrierAbility.cast(level, player);
                    case 17 -> ZoneTrackAbility.cast(level, player);
                    case 18 -> UniversalSenseAbility.cast(level, player, 3);
                    case 19 -> InfiniteDragonPrisonAbility.cast(level, player, 3);
                    case 20 -> EvolvedSkillHelper.toggleUrielDefense(player);
                    case 21 -> RykuzinSinkaAbility.toggle(level, player);
                    case 22 -> HellflareAbility.cast(level, player);
                    case 23 -> DarkFlameShotAbility.cast(level, player);
                    case 24 -> NihilityCollapseAbility.cast(level, player);
                    case 25 -> SupernovaAbility.cast(level, player);
                    case 26 -> SkillNullificationAbility.cast(level, player);
                    case 27 -> {
                        if (player.isShiftKeyDown()) {
                            com.minhphuc.weapons.network.ServerboundAzathothActionPacket.sendOpenGui(player);
                        } else {
                            AzathothAbility.cast(level, player);
                        }
                    }
                    case 28 -> TensuraNamingAbility.cast(level, player);
                    case 29 -> DimensionalSanctuaryAbility.cast(level, player);
                    case 30 -> SummonVeldoraAbility.summon(level, player, player.isShiftKeyDown());
                    case 31 -> {
                        boolean auto = com.minhphuc.weapons.data.EntityDataHelper.getCustomData(player).getBoolean("TensuraRaphaelAutoBattle");
                        ModMessages.sendToPlayer(new ClientboundOpenRaphaelPacket(auto), player);
                    }
                    case 32 -> ServerboundAzathothActionPacket.sendOpenGui(player);
                    case 33 -> SpatialTeleportAbility.castMassArmyTeleport(level, player, -1);
                    case 34 -> MagiculesManager.toggleMagiculeOverdrive(player);
                    case 35 -> MagiculesManager.toggleMagiculeAegis(player);
                    case 36 -> MagiculesManager.castDemonLordHaki(level, player);
                    case 37 -> {
                        if (player.isShiftKeyDown()) {
                            GreedAbility.castDesireOverload(level, player);
                        } else if (player.isCrouching()) {
                            GreedAbility.castDesireSubjugation(level, player);
                        } else {
                            GreedAbility.castChainsOfGreed(level, player);
                        }
                    }
                    case 38 -> AzathothVoidDischargeAbility.cast(level, player);
                    case 39 -> WhiteFlameAbility.cast(level, player);
                    case 40 -> BlackLightningTempestAbility.cast(level, player);
                }
            } else {
                switch (index) {
                    case 0 -> SanctuaryDisintegrationAbility.cast(level, player, ItemStack.EMPTY);
                    case 1 -> JacobsLadderAbility.cast(level, player, ItemStack.EMPTY);
                    case 2 -> PurificationPillarAbility.cast(level, player, ItemStack.EMPTY);
                    case 3 -> FaithAndGraceAbility.cast(level, player);
                    case 4 -> ApocalypseAbility.cast(level, player);
                    case 5 -> {
                        if (player.isShiftKeyDown()) {
                            if (player.getXRot() > 35.0F) {
                                BeelzebuthAbility.castTidalRelease(level, player);
                            } else {
                                BeelzebuthAbility.castWaterBlade(level, player);
                            }
                        } else {
                            BeelzebuthAbility.executeBeelzebuth(level, player);
                        }
                    }
                    case 6 -> DragonNovaAbility.cast(level, player);
                    case 7 -> TaisuiExtinctionStarsAbility.cast(level, player);
                    case 8 -> SeerFleshAbility.cast(level, player);
                    case 9 -> SpatialTeleportAbility.castMark(level, player);
                    case 10 -> SpatialTeleportAbility.castTeleport(level, player);
                    case 11 -> HorizontalHolyBeamAbility.cast(level, player);
                    case 12 -> TengaiKyuseiSwordAbility.castReverseTimeSlash(level, player);
                    case 13 -> ReverseVelocityIaijutsuAbility.castReverseVelocityIai(level, player);
                    case 14 -> AntiMagicBarrierManager.castPlayerBarrier(level, player);
                    case 15 -> MultilayerBarrierAbility.cast(level, player);
                    case 16 -> ZoneTrackAbility.cast(level, player);
                    case 17 -> UniversalSenseAbility.cast(level, player, 3);
                    case 18 -> InfiniteDragonPrisonAbility.cast(level, player, 3);
                    case 19 -> EvolvedSkillHelper.toggleUrielDefense(player);
                    case 20 -> RykuzinSinkaAbility.toggle(level, player);
                    case 21 -> HellflareAbility.cast(level, player);
                    case 22 -> DarkFlameShotAbility.cast(level, player);
                    case 23 -> NihilityCollapseAbility.cast(level, player);
                    case 24 -> SupernovaAbility.cast(level, player);
                    case 25 -> SkillNullificationAbility.cast(level, player);
                    case 26 -> {
                        if (player.isShiftKeyDown()) {
                            com.minhphuc.weapons.network.ServerboundAzathothActionPacket.sendOpenGui(player);
                        } else {
                            AzathothAbility.cast(level, player);
                        }
                    }
                    case 27 -> TensuraNamingAbility.cast(level, player);
                    case 28 -> DimensionalSanctuaryAbility.cast(level, player);
                    case 29 -> SummonVeldoraAbility.summon(level, player, player.isShiftKeyDown());
                    case 30 -> {
                        boolean auto = com.minhphuc.weapons.data.EntityDataHelper.getCustomData(player).getBoolean("TensuraRaphaelAutoBattle");
                        ModMessages.sendToPlayer(new ClientboundOpenRaphaelPacket(auto), player);
                    }
                    case 31 -> ServerboundAzathothActionPacket.sendOpenGui(player);
                    case 32 -> SpatialTeleportAbility.castMassArmyTeleport(level, player, -1);
                    case 33 -> MagiculesManager.toggleMagiculeOverdrive(player);
                    case 34 -> MagiculesManager.toggleMagiculeAegis(player);
                    case 35 -> MagiculesManager.castDemonLordHaki(level, player);
                    case 36 -> {
                        if (player.isShiftKeyDown()) {
                            GreedAbility.castDesireOverload(level, player);
                        } else if (player.isCrouching()) {
                            GreedAbility.castDesireSubjugation(level, player);
                        } else {
                            GreedAbility.castChainsOfGreed(level, player);
                        }
                    }
                    case 37 -> AzathothVoidDischargeAbility.cast(level, player);
                    case 38 -> WhiteFlameAbility.cast(level, player);
                    case 39 -> BlackLightningTempestAbility.cast(level, player);
                }
            }
        } catch (Throwable t) {
            SageManager.reportSystemAnomaly(player, "Kỹ năng Chân Ma Vương / Thần Linh #" + index, t);
        }
    }
}
