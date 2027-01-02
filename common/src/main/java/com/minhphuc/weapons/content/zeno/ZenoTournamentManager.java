package com.minhphuc.weapons.content.zeno;

import com.minhphuc.weapons.entity.ModEntities;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import com.minhphuc.weapons.init.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý Đấu Trường Toàn Vương (Tournament of Power) — 3 đợt thử thách do Song Vương Zeno & Daishinkan chủ trì.
 */
public final class ZenoTournamentManager {

    private static final class ActiveTournament {
        final UUID playerUuid;
        final Vec3 center;
        int wave = 1;
        int timeoutTicks = 20 * 180; // 3 phút tối đa
        final List<UUID> waveMobs = new ArrayList<>();

        ActiveTournament(UUID playerUuid, Vec3 center) {
            this.playerUuid = playerUuid;
            this.center = center;
        }
    }

    private static final Map<UUID, ActiveTournament> ACTIVE = new ConcurrentHashMap<>();

    private ZenoTournamentManager() {
    }

    public static boolean isParticipating(UUID playerUuid) {
        return ACTIVE.containsKey(playerUuid);
    }

    public static boolean startTournament(ServerLevel sl, ServerPlayer player, @Nullable ZenoEntity zeno) {
        if (ACTIVE.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.literal("§e[Đấu Trường Toàn Vương] §fBạn đang trong giải đấu rồi!"), true);
            return false;
        }
        Vec3 center = player.position();
        ActiveTournament tour = new ActiveTournament(player.getUUID(), center);
        ACTIVE.put(player.getUUID(), tour);

        if (zeno != null) {
            zeno.adjustMood(20, player, "Giải Đấu Sức Mạnh bắt đầu rồi!!");
            zeno.sayTwinPair(sl, "Ồ~! Giải Đấu Sức Mạnh bắt đầu rồi kìa!", "Hào hứng quá đi mất! Cố lên nhé!");
        } else {
            player.sendSystemMessage(Component.literal("§d§l[Song Vương Zeno] §fGiải Đấu Sức Mạnh bắt đầu! Hãy đánh bại 3 đợt đối thủ!"));
        }
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.5F, 1.2F);
        spawnWave(sl, player, tour);
        return true;
    }

    private static void spawnWave(ServerLevel sl, ServerPlayer player, ActiveTournament tour) {
        tour.waveMobs.clear();
        int wave = tour.wave;
        player.sendSystemMessage(Component.literal("§b§l[Đại Thiên Sứ Daishinkan] §f\"Đợt §e" + wave + "/3 §fcủa Đấu Trường Toàn Vương — BẮT ĐẦU!\""));

        if (wave == 1) {
            for (int i = 0; i < 4; i++) {
                double angle = (Math.PI * 2.0D * i) / 4.0D;
                Mob m = (i % 2 == 0 ? EntityType.WITHER_SKELETON : EntityType.BLAZE).create(sl);
                if (m != null) {
                    setupChallenger(sl, m, tour.center.add(Math.cos(angle) * 7.0D, 0.5D, Math.sin(angle) * 7.0D),
                            "§e[Đấu Sĩ Vũ Trụ]", 60.0D, player, tour);
                }
            }
        } else if (wave == 2) {
            for (int i = 0; i < 3; i++) {
                double angle = (Math.PI * 2.0D * i) / 3.0D;
                Mob m = EntityType.RAVAGER.create(sl);
                if (m != null) {
                    setupChallenger(sl, m, tour.center.add(Math.cos(angle) * 8.0D, 0.5D, Math.sin(angle) * 8.0D),
                            "§5[Chiến Thần Cuồng Nộ]", 140.0D, player, tour);
                }
            }
        } else {
            Mob boss = ModEntities.UNDERWORLD_DEMON.get().create(sl);
            if (boss == null) boss = EntityType.WARDEN.create(sl);
            if (boss != null) {
                setupChallenger(sl, boss, tour.center.add(0.0D, 0.5D, 8.0D),
                        "§c§l[Tuyển Thủ Tối Thượng]", 260.0D, player, tour);
            }
        }
    }

    private static void setupChallenger(ServerLevel sl, Mob mob, Vec3 pos, String name, double hp,
                                        ServerPlayer player, ActiveTournament tour) {
        mob.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        mob.setCustomName(Component.literal(name));
        mob.setCustomNameVisible(true);
        var maxHp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(hp);
        mob.setHealth((float) hp);
        mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2400, 0));
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 2400, 0));
        mob.setTarget(player);
        sl.addFreshEntity(mob);
        sl.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.0D, pos.z, 18, 0.5, 0.8, 0.5, 0.05);
        tour.waveMobs.add(mob.getUUID());
    }

    public static void tick(ServerLevel sl) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<UUID, ActiveTournament>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            ActiveTournament tour = entry.getValue();
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(tour.playerUuid);
            if (player == null || player.level() != sl || !player.isAlive()) {
                cleanupMobs(sl, tour);
                it.remove();
                continue;
            }
            tour.timeoutTicks--;
            if (tour.timeoutTicks <= 0) {
                player.sendSystemMessage(Component.literal("§c[Đấu Trường Toàn Vương] §7Hết thời gian thi đấu!"));
                cleanupMobs(sl, tour);
                it.remove();
                continue;
            }

            // Vòng sáng đấu trường mỗi 10 ticks
            if (sl.getGameTime() % 10 == 0) {
                for (int i = 0; i < 16; i++) {
                    double a = (Math.PI * 2.0D * i) / 16.0D;
                    sl.sendParticles(ParticleTypes.END_ROD,
                            tour.center.x + Math.cos(a) * 14.0D, tour.center.y + 0.3D, tour.center.z + Math.sin(a) * 14.0D,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
            }

            boolean anyAlive = false;
            for (UUID id : tour.waveMobs) {
                Entity e = sl.getEntity(id);
                if (e != null && e.isAlive()) {
                    anyAlive = true;
                    break;
                }
            }

            if (!anyAlive) {
                if (tour.wave < 3) {
                    tour.wave++;
                    player.heal(10.0F);
                    for (ZenoEntity z : sl.getEntitiesOfClass(ZenoEntity.class, player.getBoundingBox().inflate(32.0D), z -> !z.isPartner())) {
                        z.adjustMood(15, player, "Trận đấu hay quá đi mất!");
                    }
                    spawnWave(sl, player, tour);
                } else {
                    grantVictoryRewards(sl, player, tour);
                    it.remove();
                }
            }
        }
    }

    private static void grantVictoryRewards(ServerLevel sl, ServerPlayer player, ActiveTournament tour) {
        sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.5F, 1.0F);
        sl.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1.5D, player.getZ(), 60, 2.0, 1.5, 2.0, 0.15);
        for (ZenoEntity z : sl.getEntitiesOfClass(ZenoEntity.class, player.getBoundingBox().inflate(32.0D), z -> !z.isPartner())) {
            z.adjustMood(35, player, "Vô địch Đấu Trường Toàn Vương!!");
            z.sayTwinPair(sl, "Hoan hô!! Bạn thắng Giải Đấu Sức Mạnh rồi!!", "Tuyệt vời quá đi mất~ Tặng bạn phần thưởng tối thượng nè!");
        }
        ZenoPermanentSkillManager.unlockBestFriendMark(player);
        ZenoPermanentSkillManager.unlockZenoLaw(player);
        ItemEntity btn = new ItemEntity(sl, player.getX(), player.getY() + 0.8D, player.getZ(),
                new ItemStack(ModItems.PERMANENT_ZENO_BUTTON.get()));
        btn.setPickUpDelay(0);
        sl.addFreshEntity(btn);
        player.sendSystemMessage(Component.literal("§d§l[VÔ ĐỊCH ĐẤU TRƯỜNG TOÀN VƯƠNG] §fNhận được §eNút Toàn Vương Vĩnh Viễn§f, §dẤn Ký Bạn Thân§f & §bLuật Lệ Toàn Vương§f!"));
    }

    private static void cleanupMobs(ServerLevel sl, ActiveTournament tour) {
        for (UUID id : tour.waveMobs) {
            Entity e = sl.getEntity(id);
            if (e != null && e.isAlive()) {
                e.discard();
            }
        }
    }
}
