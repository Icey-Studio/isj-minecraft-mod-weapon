package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.divine.DivineArmorItem;
import com.minhphuc.weapons.content.divine.MoonlightSwordItem;
import com.minhphuc.weapons.content.tensura.PrimordialPlayerDataHelper;
import com.minhphuc.weapons.content.tensura.TensuraSkillDispatcher;
import com.minhphuc.weapons.data.EntityDataHelper;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class ServerboundCycleSkillPacket {

    private final boolean reverse;

    public ServerboundCycleSkillPacket() {
        this(false);
    }

    public ServerboundCycleSkillPacket(boolean reverse) {
        this.reverse = reverse;
    }

    public ServerboundCycleSkillPacket(FriendlyByteBuf buf) {
        this.reverse = buf.isReadable() && buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.reverse);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            ServerPlayer player = (ServerPlayer) context.getPlayer();
            if (player == null) return;

            if (com.minhphuc.weapons.content.tensura.PrimordialPossessionManager.isPossessing(player)) {
                com.minhphuc.weapons.content.tensura.PrimordialPossessionManager.cycleSkill(player, this.reverse);
                com.minhphuc.weapons.content.tensura.TensuraSkillHelper.syncSkillStateToClient(player);
                return;
            }

            ItemStack mainHand = player.getMainHandItem();
            ItemStack offHand = player.getOffhandItem();
            ItemStack clawStack = mainHand.getItem() instanceof com.minhphuc.weapons.content.tensura.PrimordialClawItem
                    ? mainHand
                    : (offHand.getItem() instanceof com.minhphuc.weapons.content.tensura.PrimordialClawItem ? offHand : ItemStack.EMPTY);
            ItemStack fanStack = mainHand.getItem() instanceof com.minhphuc.weapons.content.tensura.VelgryndFeatherFanItem
                    ? mainHand
                    : (offHand.getItem() instanceof com.minhphuc.weapons.content.tensura.VelgryndFeatherFanItem ? offHand : ItemStack.EMPTY);
            ItemStack swordStack = mainHand.getItem() instanceof MoonlightSwordItem
                    ? mainHand
                    : (offHand.getItem() instanceof MoonlightSwordItem ? offHand : ItemStack.EMPTY);
            ItemStack biwaStack = mainHand.getItem() instanceof com.minhphuc.weapons.content.kny.NakimeBiwaItem
                    ? mainHand
                    : (offHand.getItem() instanceof com.minhphuc.weapons.content.kny.NakimeBiwaItem ? offHand : ItemStack.EMPTY);

            if (!clawStack.isEmpty()) {
                // Chuyển đổi skill cho Móng Vuốt Vực Thẳm / Hư Không
                com.minhphuc.weapons.content.tensura.PrimordialClawItem.cycleSkill(player, clawStack);
            } else if (!fanStack.isEmpty()) {
                // Chuyển đổi skill cho Quạt Lông Vũ Velgrynd
                com.minhphuc.weapons.content.tensura.VelgryndFeatherFanItem.cycleSkill(player, fanStack);
            } else if (!swordStack.isEmpty()) {
                // 1. Chuyển đổi skill cho Nguyệt Quang Thần Tế Kiếm (Chỉ có 2 skill)
                MoonlightSwordItem.cycleSkill(player, swordStack);
            } else if (!biwaStack.isEmpty()) {
                com.minhphuc.weapons.content.kny.NakimeBiwaItem.cycleSkill(player, biwaStack, this.reverse);
            } else {
                // 2. Chuyển đổi skill cho Chân Ma Vương & Thần Linh Vũ Trang & Thủy Tổ Ác Ma / Bộ Giáp Thủy Tổ
                boolean isTrueDemonLord = EntityDataHelper.getCustomData(player).getBoolean("TensuraTrueDemonLord");
                boolean hasCreation = EntityDataHelper.getCustomData(player).getBoolean("TensuraMaterialCreation");
                boolean isWearingDivine = DivineArmorItem.isWearingAnyPiece(player);
                boolean isInnatePrimordial = PrimordialPlayerDataHelper.isInnatePrimordial(player);
                boolean isPrimordial = PrimordialPlayerDataHelper.isPrimordial(player);
                com.minhphuc.weapons.entity.tensura.DemonType demonType = PrimordialPlayerDataHelper.getPrimordialType(player);

                boolean isCreative = player.isCreative();
                boolean hasLordSkills = isTrueDemonLord || isWearingDivine || isInnatePrimordial || isCreative;
                boolean hasZenoErase = com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.hasZenoErase(player) || isCreative;
                boolean hasSizeSkill = com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.hasSizeSkill(player) || isCreative;
                boolean hasTakamura = com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.hasTakamuraSlash(player) || isCreative;
                boolean hasMahito = com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.hasIdleTransfiguration(player) || isCreative;

                if (hasLordSkills || isPrimordial || hasZenoErase || hasSizeSkill || hasTakamura || hasMahito) {
                    int lordSkills = hasLordSkills ? TensuraSkillDispatcher.getSkillCount(hasCreation) : 0;
                    int baseTotal = lordSkills + (isPrimordial ? PrimordialPlayerDataHelper.TOTAL_PRIMORDIAL_SKILLS : 0);

                    java.util.List<Integer> validIds = new java.util.ArrayList<>();
                    validIds.add(-1);
                    for (int i = 0; i < baseTotal; i++) validIds.add(i);
                    if (hasZenoErase) validIds.add(com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.SKILL_ID_ZENO_ERASE);
                    if (hasSizeSkill) {
                        validIds.add(com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.SKILL_ID_GROW_TARGET);
                        validIds.add(com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.SKILL_ID_SHRINK_TARGET);
                    }
                    if (hasTakamura) validIds.add(com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.SKILL_ID_TAKAMURA_SLASH);
                    if (hasMahito) validIds.add(com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.SKILL_ID_IDLE_TRANSFIGURATION);

                    int current = EntityDataHelper.getCustomData(player).getInt("TensuraDemonLordSkill");
                    int curIdx = validIds.indexOf(current);
                    if (curIdx < 0) curIdx = 0;
                    int nextIdx = this.reverse
                            ? (curIdx - 1 + validIds.size()) % validIds.size()
                            : (curIdx + 1) % validIds.size();
                    int next = validIds.get(nextIdx);
                    EntityDataHelper.getCustomData(player).putInt("TensuraDemonLordSkill", next);
                    com.minhphuc.weapons.content.tensura.TensuraSkillHelper.syncSkillStateToClient(player);

                    String skillName;
                    if (next == -1) {
                        skillName = "§f§l0. Tay Không §7(Tắt Kỹ Năng • Tự Do Tương Tác)";
                    } else if (com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.isPermanentSkillId(next)) {
                        skillName = com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager.getSkillName(next);
                    } else if (next < lordSkills) {
                        skillName = TensuraSkillDispatcher.getSkillName(player, next, hasCreation);
                    } else {
                        int primordialIdx = next - lordSkills;
                        skillName = "§6§l" + (next + 1) + ". " + PrimordialPlayerDataHelper.getSkillName(demonType, primordialIdx);
                    }

                    String roleTag;
                    if (isTrueDemonLord) {
                        roleTag = "§d§l[CHÂN MA VƯƠNG]";
                    } else if (isWearingDivine) {
                        roleTag = "§6§l[THẦN LINH VŨ TRANG]";
                    } else if (isInnatePrimordial) {
                        roleTag = "§5§l[THỦY TỔ ÁC MA]";
                    } else if (com.minhphuc.weapons.content.tensura.PrimordialArmorItem.isWearingFullSetOfAnyDemon(player)) {
                        String dName = demonType != null ? demonType.getColorName().toUpperCase() : "THỦY TỔ";
                        roleTag = "§6§l[GIÁP HUYỀN THOẠI • " + dName + "]";
                    } else {
                        roleTag = "§b§l[KỸ NĂNG NGƯỜI CHƠI]";
                    }

                    player.displayClientMessage(
                        Component.literal(roleTag + " §fKỹ năng: " + skillName + " §7(Chuột Phải để thi triển)"),
                        true
                    );

                    float pitch = 1.0F + ((next % 10) * 0.15F);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, pitch);
                } else {
                    player.displayClientMessage(
                        Component.literal("§c§l[THÔNG BÁO] §fBáo cáo: Bạn cần mặc đủ 4 món Giáp Thủy Tổ, Giáp Thần Linh hoặc thức tỉnh Chân Ma Vương để dùng kỹ năng!"),
                        true
                    );
                }
            }
        });
    }
}
