package com.minhphuc.weapons.content.kny;

import com.minhphuc.weapons.config.SkillVisualConfig;
import com.minhphuc.weapons.data.ItemStackDataHelper;
import com.minhphuc.weapons.network.ClientboundCinematicSkillPacket;
import com.minhphuc.weapons.network.ModMessages;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * CÂY ĐÀN BIWA CỦA NAKIME (KIMETSU NO YAIBA)
 * - Bộ 10 Skill chuyển đổi qua phím [Z], thi triển bằng [Chuột Phải].
 * - Sức mạnh tăng +50% cho các chiêu 1-9 khi đang ở bên trong Vô Hạn Thành.
 * - Chiêu 10: Dịch chuyển bản thân (hoặc Shift+Chuột Phải kéo cả kẻ địch 16m) vào/ra Vô Hạn Thành.
 */
public class NakimeBiwaItem extends Item {

    private static final String KEY_SKILL = "NakimeBiwaSkill";
    private static final DustParticleOptions AMBER_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.25F), 1.5F);

    public static final String[] SKILL_NAMES = {
            "1. Cửa Trượt Dịch Chuyển (Shoji Warp)",
            "2. Hai Tường Ép Nát (Room Crush)",
            "3. Đảo Lộn Trọng Lực (Gravity Flip)",
            "4. Loạt Cửa Trượt Xuyên Phá (Shoji Barrage)",
            "5. Cánh Cổng Đánh Cắp (Spatial Snatch)",
            "6. Nhãn Cầu Trinh Sát (Nakime's Eye)",
            "7. Lồng Phòng Ngự Shoji (Tatami Dome)",
            "8. Xoay Chuyển Hành Lang (Corridor Rotation)",
            "9. Tuyệt Kỹ: Vô Hạn Sụp Đổ (Castle Collapse)",
            "10. Mở Cửa Vô Hạn Thành (Infinity Castle)"
    };

    public NakimeBiwaItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    public static int getSelectedSkill(ItemStack stack) {
        int idx = ItemStackDataHelper.getInt(stack, KEY_SKILL);
        return Math.floorMod(idx, 10);
    }

    public static void cycleSkill(ServerPlayer player, ItemStack stack, boolean reverse) {
        int cur = getSelectedSkill(stack);
        int next = reverse ? Math.floorMod(cur - 1, 10) : (cur + 1) % 10;
        ItemStackDataHelper.putInt(stack, KEY_SKILL, next);
        InfinityCastleManager.playBiwaStrum(player.serverLevel(), player.position(), 1.15F + next * 0.03F);
        player.displayClientMessage(Component.literal("§6§l[ĐÀN BIWA NAKIME] §e" + SKILL_NAMES[next]), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ServerLevel sl = (ServerLevel) level;
            int skill = getSelectedSkill(stack);
            sp.swing(hand, true);
            executeSkill(sl, sp, skill);
            sp.getCooldowns().addCooldown(this, skill == 8 ? 40 : (skill == 9 ? 20 : 12));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void executeSkill(ServerLevel sl, ServerPlayer sp, int skill) {
        boolean inCastle = InfinityCastleManager.isInInfinityCastle(sl);
        float mult = inCastle ? 1.5F : 1.0F;
        double rangeMult = inCastle ? 1.35D : 1.0D;

        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle().normalize();

        switch (skill) {
            case 0 -> { // 1. Cửa Trượt Dịch Chuyển (Shoji Warp)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 1.05F);
                Vec3 end = eye.add(look.scale(28.0D * rangeMult));
                BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
                Vec3 dest = (hit.getType() != HitResult.Type.MISS) ? hit.getLocation().subtract(look.scale(1.2D)) : end;
                NakimeBlockDisplayManager.spawnDisplay(sl, sp.position().add(look.scale(1.2)),
                        com.minhphuc.weapons.init.ModBlocks.SHOJI_WALL.get().defaultBlockState(),
                        new org.joml.Vector3f(2.4f, 3.6f, 0.3f), (float) Math.atan2(-look.x, look.z), Vec3.ZERO, 24);
                sp.teleportTo(dest.x, dest.y + 0.2D, dest.z);
                sp.fallDistance = 0.0F;
                NakimeBlockDisplayManager.spawnDisplay(sl, dest.add(look.scale(1.2)),
                        com.minhphuc.weapons.init.ModBlocks.SHOJI_LANTERN_WALL.get().defaultBlockState(),
                        new org.joml.Vector3f(2.4f, 3.6f, 0.3f), (float) Math.atan2(-look.x, look.z), Vec3.ZERO, 24);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.5D), t -> isValidTarget(sp, t))) {
                    Vec3 push = e.position().subtract(sp.position());
                    if (push.lengthSqr() > 1e-4) {
                        push = push.normalize().scale(1.2D * mult);
                        e.push(push.x, 0.35D, push.z);
                    }
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 16.0F * mult);
                }
            }
            case 1 -> { // 2. Hai Tường Ép Nát (Room Crush)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 0.78F);
                Vec3 center = findAimPoint(sl, sp, 26.0D * rangeMult);
                NakimeBlockDisplayManager.spawnRoomCrush(sl, center, look);
                sl.sendParticles(AMBER_DUST, center.x, center.y + 1.0, center.z, 26, 2.5, 1.2, 2.5, 0.05);
                double rad = 5.5D * rangeMult;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(rad), t -> isValidTarget(sp, t))) {
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 42.0F * mult);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    Vec3 pull = center.subtract(e.position()).scale(0.65D);
                    e.push(pull.x, 0.1D, pull.z);
                }
            }
            case 2 -> { // 3. Đảo Lộn Trọng Lực (Gravity Flip)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 0.85F);
                double rad = 14.0D * rangeMult;
                NakimeBlockDisplayManager.spawnDisplay(sl, sp.position(),
                        com.minhphuc.weapons.init.ModBlocks.TATAMI_MAT.get().defaultBlockState(),
                        new org.joml.Vector3f(6.0f, 0.35f, 6.0f), 0.0F, new Vec3(0, 0.45D, 0), 22);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(rad), t -> isValidTarget(sp, t))) {
                    e.push(0.0D, 1.6D * mult, 0.0D);
                    e.hurtMarked = true;
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 28.0F * mult);
                }
            }
            case 3 -> { // 4. Loạt Cửa Trượt Xuyên Phá (Shoji Barrage)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 1.20F);
                double range = 30.0D * rangeMult;
                NakimeBlockDisplayManager.spawnShojiBarrage(sl, eye, look);
                AABB box = new AABB(eye, eye.add(look.scale(range))).inflate(2.8D);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, t -> isValidTarget(sp, t))) {
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 36.0F * mult);
                    sl.sendParticles(AMBER_DUST, e.getX(), e.getEyeY(), e.getZ(), 10, 0.4, 0.4, 0.4, 0.04);
                }
            }
            case 4 -> { // 5. Cánh Cổng Đánh Cắp (Spatial Snatch)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 1.10F);
                double range = 28.0D * rangeMult;
                Vec3 front = sp.position().add(look.x * 3.0D, 0.5D, look.z * 3.0D);
                for (Entity e : sl.getEntities((Entity) null, sp.getBoundingBox().inflate(range),
                        ent -> ent != sp && ent.isAlive() && (ent instanceof ItemEntity || (ent instanceof LivingEntity le && isValidTarget(sp, le))))) {
                    Vec3 rel = e.position().subtract(eye);
                    if (rel.lengthSqr() > 1e-4 && look.dot(rel.normalize()) > 0.80D) {
                        e.teleportTo(front.x, front.y, front.z);
                        if (e instanceof LivingEntity le) {
                            le.hurt(sl.damageSources().indirectMagic(sp, sp), 14.0F * mult);
                        }
                    }
                }
                sendShojiEffect(sl, sp, front.add(0, 1.0, 0), look, 18, 1.0F);
            }
            case 5 -> { // 6. Nhãn Cầu Trinh Sát (Nakime's Eye)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 1.35F);
                double rad = 48.0D * rangeMult;
                int count = 0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(rad), t -> t != sp && t.isAlive())) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
                    count++;
                }
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false));
                sp.displayClientMessage(Component.literal("§6[NHÃN CẦU NAKIME] §fĐã phát hiện §e" + count + " §fthực thể trong bán kính " + (int) rad + "m!"), true);
            }
            case 6 -> { // 7. Lồng Phòng Ngự Shoji (Tatami Dome)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 0.92F);
                NakimeBlockDisplayManager.spawnShojiDome(sl, sp.position());
                for (Projectile p : sl.getEntitiesOfClass(Projectile.class, sp.getBoundingBox().inflate(8.0D), pr -> pr.isAlive() && pr.getOwner() != sp)) {
                    p.discard();
                }
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(7.0D), t -> isValidTarget(sp, t))) {
                    Vec3 push = e.position().subtract(sp.position());
                    if (push.lengthSqr() > 1e-4) {
                        push = push.normalize().scale(1.6D);
                        e.push(push.x, 0.45D, push.z);
                    }
                }
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
            }
            case 7 -> { // 8. Xoay Chuyển Hành Lang (Corridor Rotation)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 0.70F);
                double rad = 12.0D * rangeMult;
                NakimeBlockDisplayManager.spawnShojiDome(sl, sp.position());
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(rad), t -> isValidTarget(sp, t))) {
                    e.setYRot(e.getYRot() + 180.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 26.0F * mult);
                }
            }
            case 8 -> { // 9. Tuyệt Kỹ: Vô Hạn Sụp Đổ (Castle Collapse)
                InfinityCastleManager.playBiwaStrum(sl, sp.position(), 0.58F);
                Vec3 center = findAimPoint(sl, sp, 32.0D * rangeMult);
                NakimeBlockDisplayManager.spawnCastleCollapse(sl, center);
                double rad = 16.0D * rangeMult;
                sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 2, 0.5, 0.5, 0.5, 0);
                sl.sendParticles(AMBER_DUST, center.x, center.y + 1.5, center.z, 45, 5.0, 3.0, 5.0, 0.08);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(rad), t -> isValidTarget(sp, t))) {
                    e.invulnerableTime = 0;
                    e.hurt(sl.damageSources().indirectMagic(sp, sp), 78.0F * mult);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
            }
            case 9 -> { // 10. Dịch Chuyển Vô Hạn Thành
                InfinityCastleManager.teleportPlayerToOrFrom(sp, sp.isShiftKeyDown());
            }
        }
    }

    private static Vec3 findAimPoint(ServerLevel sl, ServerPlayer sp, double range) {
        Vec3 eye = sp.getEyePosition();
        Vec3 end = eye.add(sp.getLookAngle().normalize().scale(range));
        BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
        return (hit.getType() != HitResult.Type.MISS) ? hit.getLocation() : end;
    }

    private static void sendShojiEffect(ServerLevel sl, ServerPlayer sp, Vec3 pos, Vec3 dir, int ticks, float power) {
        ModMessages.sendToPlayers(sl.players(), new ClientboundCinematicSkillPacket(
                SkillVisualConfig.SKILL_NAKIME_SHOJI,
                sp.getUUID(),
                pos,
                dir,
                ticks,
                ClientboundCinematicSkillPacket.ACTION_START,
                power
        ));
    }

    private static boolean isValidTarget(ServerPlayer sp, LivingEntity e) {
        if (e == null || e == sp || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof Villager) return false;
        return !(e instanceof TamableAnimal ta && ta.isTame() && sp.getUUID().equals(ta.getOwnerUUID()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int sel = getSelectedSkill(stack);
        tooltip.add(Component.literal("§6§l[KIMETSU NO YAIBA - THƯỢNG HUYỀN TỨ NAKIME]"));
        tooltip.add(Component.literal("§fChiêu đang chọn: §e" + SKILL_NAMES[sel]));
        tooltip.add(Component.literal("§7- §bPhím [Z]: §fChuyển đổi giữa 10 Huyết Quỷ Thuật"));
        tooltip.add(Component.literal("§7- §eChuột Phải: §fGảy đàn thi triển kỹ năng"));
        tooltip.add(Component.literal("§7- §dChiêu 10 (Shift+Chuột Phải): §fKéo kẻ địch 16m vào Vô Hạn Thành!"));
    }
}
