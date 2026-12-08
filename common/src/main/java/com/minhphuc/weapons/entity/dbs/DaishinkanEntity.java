package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.content.dbs.DragonBallDimensionManager;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Đại Thiên Sứ Daishinkan (Grand Priest):
 * - Cao ~1.6 block, bất tử tuyệt đối.
 * - Dẫn đường trong Hành Lang Vô Tận (quay lưng bước đi phía trước, không thể bay vượt qua) rồi hỏi Y/N vào gặp Zeno.
 * - Tại Phòng Ngai Vàng: hỗ trợ đưa người chơi quay lại trước cửa Cung Điện.
 */
public class DaishinkanEntity extends PathfinderMob {

    private int corridorWalkTicks = 0;
    private int promptCooldown = 0;

    public DaishinkanEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel sl)) return;
        if (!sl.dimension().equals(DragonBallDimensionManager.ZENO_PALACE_KEY)) return;

        // Khu vực Hành Lang Vô Tận (z từ 110..340)
        if (this.getZ() >= 110.0D && this.getZ() <= 340.0D) {
            this.setYRot(0.0F);
            this.yBodyRot = 0.0F;
            this.yHeadRot = 0.0F;

            var players = sl.getEntitiesOfClass(ServerPlayer.class, new AABB(this.position(), this.position()).inflate(28.0D));
            if (!players.isEmpty()) {
                // Luôn quay lưng đi chậm về phía trước (+Z), kéo dài hành lang vô tận
                if (this.getZ() > 260.0D) {
                    double shift = -100.0D;
                    this.teleportTo(this.getX(), this.getY(), this.getZ() + shift);
                    for (ServerPlayer sp : players) {
                        sp.teleportTo(sp.getX(), sp.getY(), sp.getZ() + shift);
                    }
                } else {
                    this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.085D);
                }

                // Không cho phép người chơi bay vượt qua mặt Đại Thiên Sứ
                for (ServerPlayer sp : players) {
                    if (sp.getZ() > this.getZ() - 2.0D) {
                        sp.teleportTo(sp.getX(), this.getY(), this.getZ() - 3.0D);
                        sp.displayClientMessage(Component.literal("§b[Đại Thiên Sứ] §f\"Xin hãy đi theo sau ta, hành lang này không thể vượt qua đâu.\""), true);
                    }
                }

                this.corridorWalkTicks++;
                if (this.promptCooldown > 0) this.promptCooldown--;
                if (this.corridorWalkTicks >= 70 && this.promptCooldown <= 0) {
                    this.promptCooldown = 160;
                    for (ServerPlayer sp : players) {
                        SageManager.sendCornerAlert(
                                sp,
                                "Đại Thiên Sứ: \"Ngài đã sẵn sàng vào diện kiến Toàn Vương Zeno chưa?\" (Nhấn Y để vào)",
                                0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_ENTER_ZENO_THRONE
                        );
                    }
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (this.level().isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

        if (sp.level().dimension().equals(DragonBallDimensionManager.ZENO_PALACE_KEY)) {
            if (this.getZ() >= 450.0D) {
                SageManager.sendCornerAlert(
                        sp,
                        "Đại Thiên Sứ: \"Ngài muốn quay lại trước cổng Cung Điện để về Trái Đất không?\" (Nhấn Y để ra cổng)",
                        0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_EXIT_ZENO_THRONE
                );
            } else if (this.getZ() >= 110.0D) {
                SageManager.sendCornerAlert(
                        sp,
                        "Đại Thiên Sứ: \"Ngài đã sẵn sàng gặp Toàn Vương Zeno chưa?\" (Nhấn Y để vào)",
                        0xFF38BDF8, 7000, true, ServerboundSageActionPacket.ACTION_DBS_ENTER_ZENO_THRONE
                );
            } else {
                sp.sendSystemMessage(Component.literal("§b§l[Đại Thiên Sứ Daishinkan] §f\"Chào mừng tới Cung Điện Toàn Vương. Xin mời bước qua cổng để vào Hành Lang.\""));
            }
        } else {
            sp.sendSystemMessage(Component.literal("§b§l[Đại Thiên Sứ Daishinkan] §f\"Toàn Vương Zeno đang chờ ở Cung Điện của Ngài.\""));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void kill() {
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }
}
