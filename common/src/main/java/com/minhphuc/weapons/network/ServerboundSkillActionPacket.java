package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.divine.DivineArmorItem;
import com.minhphuc.weapons.content.tensura.*;
import com.minhphuc.weapons.data.EntityDataHelper;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Supplier;

public class ServerboundSkillActionPacket {

    public static final int ACTION_REQUEST_SYNC = 0;
    public static final int ACTION_SELECT_SKILL = 1;
    public static final int ACTION_CAST_SKILL = 2;
    public static final int ACTION_TOGGLE_SAFE_MODE = 3;
    public static final int ACTION_TOGGLE_FAVORITE = 4;
    public static final int ACTION_MARK_ANCHOR = 5;
    public static final int ACTION_TELEPORT_SLOT = 6;
    public static final int ACTION_CAST_FAVORITE_SLOT = 7;
    public static final int ACTION_SELECT_ANCHOR = 8;
    public static final int ACTION_REMOVE_ANCHOR = 9;
    public static final int ACTION_SEND_TO_ANCHOR = 10;

    private final int action;
    private final int param;

    public ServerboundSkillActionPacket(int action, int param) {
        this.action = action;
        this.param = param;
    }

    public ServerboundSkillActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readVarInt();
        this.param = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.action);
        buf.writeVarInt(this.param);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            ServerPlayer player = (ServerPlayer) context.getPlayer();
            if (player == null) return;
            ServerLevel level = player.serverLevel();
            boolean possessing = PrimordialPossessionManager.isPossessing(player);

            switch (this.action) {
                case ACTION_REQUEST_SYNC -> {
                    SpatialTeleportAbility.syncVisualMarksToPlayer(player);
                    PrimordialPossessionManager.syncToClient(player);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_TOGGLE_SAFE_MODE -> {
                    TensuraSkillHelper.toggleSafeMode(player);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_TOGGLE_FAVORITE -> {
                    TensuraSkillHelper.toggleFavoriteSkill(player, possessing, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_SELECT_SKILL -> {
                    selectSkillForMode(player, possessing, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_CAST_SKILL -> {
                    selectSkillForMode(player, possessing, this.param);
                    castCurrentSkillForMode(level, player, possessing);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_MARK_ANCHOR -> {
                    SpatialTeleportAbility.castMark(level, player, true);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_TELEPORT_SLOT -> {
                    SpatialTeleportAbility.castTeleportToSlot(level, player, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_SELECT_ANCHOR -> {
                    SpatialTeleportAbility.selectAnchorSlot(player, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_REMOVE_ANCHOR -> {
                    SpatialTeleportAbility.removeAnchorSlot(player, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_SEND_TO_ANCHOR -> {
                    SpatialTeleportAbility.castSendToAnchor(level, player, this.param);
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
                case ACTION_CAST_FAVORITE_SLOT -> {
                    List<Integer> favs = TensuraSkillHelper.getFavoriteSkills(player, possessing);
                    if (this.param >= 0 && this.param < favs.size()) {
                        int targetSkill = favs.get(this.param);
                        selectSkillForMode(player, possessing, targetSkill);
                        castCurrentSkillForMode(level, player, possessing);
                    } else {
                        player.displayClientMessage(Component.literal("§7Ô kỹ năng nhanh này chưa được gán! Bấm §e[G] §7để gán kỹ năng yêu thích."), true);
                    }
                    TensuraSkillHelper.syncSkillStateToClient(player);
                }
            }
        });
    }

    private static void selectSkillForMode(ServerPlayer player, boolean possessing, int skillId) {
        if (possessing) {
            PrimordialPossessionManager.selectSkillById(player, skillId);
            return;
        }
        boolean isTrueDemonLord = EntityDataHelper.getCustomData(player).getBoolean("TensuraTrueDemonLord");
        boolean hasSeed = EntityDataHelper.getCustomData(player).getBoolean("TensuraHasSeed");
        boolean hasCreation = EntityDataHelper.getCustomData(player).getBoolean("TensuraMaterialCreation");
        boolean isWearingDivine = DivineArmorItem.isWearingAnyPiece(player);
        boolean isInnatePrimordial = PrimordialPlayerDataHelper.isInnatePrimordial(player);
        boolean isPrimordial = PrimordialPlayerDataHelper.isPrimordial(player);
        boolean hasLordSkills = isTrueDemonLord || isWearingDivine || isInnatePrimordial || player.isCreative();
        if (com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.isPermanentSkillId(skillId)) {
            EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", skillId);
            player.displayClientMessage(Component.literal("§d§l[CHỌN NHANH] §f" + com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.getSkillName(skillId)), true);
            return;
        }
        if (!(hasLordSkills || isPrimordial)) {
            if (hasSeed && skillId >= -1 && skillId <= 3) {
                EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", skillId);
                String seedName = switch (skillId) {
                    case 0 -> "§f§l1. Lửa Trắng (White Flame)";
                    case 1 -> "§b§l2. Đa Trùng Kết Giới (Multilayer Barrier)";
                    case 2 -> "§a§l3. Siêu Hồi Phục Tế Bào (Cell Regeneration)";
                    case 3 -> "§5§l4. Hắc Lôi Giông (Black Lightning Tempest)";
                    default -> "0. Tay Không";
                };
                player.displayClientMessage(Component.literal("§3§l[HẠT GIỐNG MA VƯƠNG] §f" + seedName), true);
            }
            return;
        }

        int lordSkills = hasLordSkills ? TensuraSkillDispatcher.getSkillCount(hasCreation) : 0;
        int totalSkills = lordSkills + (isPrimordial ? PrimordialPlayerDataHelper.TOTAL_PRIMORDIAL_SKILLS : 0);
        if (skillId == -1) {
            EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", -1);
            player.displayClientMessage(Component.literal("§d§l[CHỌN NHANH] §f0. Tay Không (Tương Tác Thường)"), true);
            return;
        }
        if (skillId < 0 || skillId >= totalSkills) return;

        EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", skillId);
        String name = skillId < lordSkills
                ? TensuraSkillDispatcher.getSkillName(player, skillId, hasCreation)
                : "§6§l" + (skillId + 1) + ". " + PrimordialPlayerDataHelper.getSkillName(PrimordialPlayerDataHelper.getPrimordialType(player), skillId - lordSkills);
        player.displayClientMessage(Component.literal("§d§l[CHỌN NHANH] §f" + name), true);
    }

    private static void castCurrentSkillForMode(ServerLevel level, ServerPlayer player, boolean possessing) {
        if (possessing) {
            PrimordialPossessionManager.castSkill(player);
            return;
        }
        boolean isTrueDemonLord = EntityDataHelper.getCustomData(player).getBoolean("TensuraTrueDemonLord");
        boolean hasSeed = EntityDataHelper.getCustomData(player).getBoolean("TensuraHasSeed");
        boolean hasCreation = EntityDataHelper.getCustomData(player).getBoolean("TensuraMaterialCreation");
        boolean isWearingDivine = DivineArmorItem.isWearingAnyPiece(player);
        boolean isInnatePrimordial = PrimordialPlayerDataHelper.isInnatePrimordial(player);
        boolean isPrimordial = PrimordialPlayerDataHelper.isPrimordial(player);
        boolean hasLordSkills = isTrueDemonLord || isWearingDivine || isInnatePrimordial || player.isCreative();
        int selected = EntityDataHelper.getCustomData(player).getInt("TensuraDemonLordSkill");
        if (com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.executePermanentSkill(level, player, selected)) {
            return;
        }
        if (!(hasLordSkills || isPrimordial)) {
            if (hasSeed && selected != -1) {
                switch (Math.floorMod(selected, 4)) {
                    case 0 -> com.minhphuc.weapons.content.tensura.WhiteFlameAbility.cast(level, player);
                    case 1 -> com.minhphuc.weapons.content.tensura.MultilayerBarrierAbility.cast(level, player);
                    case 2 -> com.minhphuc.weapons.content.tensura.RaphaelSkillRegistry.execute(level, player, 10);
                    case 3 -> com.minhphuc.weapons.content.tensura.BlackLightningTempestAbility.cast(level, player);
                }
            }
            return;
        }

        if (selected == -1) {
            return;
        }
        com.minhphuc.weapons.content.dbs.OuterSpacePlanetRegistry.onPlayerSkillCast(player);
        int lordSkills = hasLordSkills ? TensuraSkillDispatcher.getSkillCount(hasCreation) : 0;
        int totalSkills = lordSkills + (isPrimordial ? PrimordialPlayerDataHelper.TOTAL_PRIMORDIAL_SKILLS : 0);
        if (selected < 0 || selected >= totalSkills) {
            selected = 0;
            EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", 0);
        }
        if (selected < lordSkills) {
            TensuraSkillDispatcher.executeSkill(level, player, selected, hasCreation);
        } else if (isPrimordial) {
            PrimordialSkillDispatcher.castSkill(level, player, selected - lordSkills);
        }
    }
}
