package com.minhphuc.weapons.content.dbs;

import com.minhphuc.weapons.entity.dbs.BeerusEntity;
import com.minhphuc.weapons.entity.dbs.DaishinkanEntity;
import com.minhphuc.weapons.entity.dbs.WhisEntity;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * Quyền Năng Hủy Diệt (Hakai) học từ Thần Hủy Diệt Beerus:
 * Bắn cầu năng lượng tím-đen hủy diệt mục tiêu thành hạt bụi tím tan biến.
 */
public class HakaiItem extends Item {

    private static final DustParticleOptions HAKAI_DUST = new DustParticleOptions(new Vector3f(0.65F, 0.1F, 0.95F), 1.8F);

    public HakaiItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        double range = 32.0D;
        Vec3 eye = sp.getEyePosition(1.0F);
        Vec3 look = sp.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB box = sp.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                sp, eye, end, box,
                e -> e instanceof LivingEntity && e != sp
                        && !(e instanceof ZenoEntity)
                        && !(e instanceof DaishinkanEntity)
                        && !(e instanceof WhisEntity)
                        && !(e instanceof BeerusEntity)
                        && e.isAlive(),
                range * range
        );

        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            if (DragonBallDimensionManager.isOuterSpace(sl)) {
                OuterSpacePlanetRegistry.onPlayerSkillCast(sp);
                sp.getCooldowns().addCooldown(this, 40);
                return InteractionResultHolder.consume(stack);
            }
            if (sl.dimension().equals(Level.OVERWORLD)) {
                var blockHit = level.clip(new net.minecraft.world.level.ClipContext(
                        eye, eye.add(look.scale(10.0D)),
                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, sp));
                if (blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                    var center = blockHit.getBlockPos();
                    if (sl.getBlockState(center).is(net.minecraft.world.level.block.Blocks.BEDROCK)) {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                for (int dz = -1; dz <= 1; dz++) {
                                    var bp = center.offset(dx, dy, dz);
                                    if (sl.getBlockState(bp).is(net.minecraft.world.level.block.Blocks.BEDROCK)) {
                                        sl.setBlock(bp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                                    }
                                }
                            }
                        }
                        sl.sendParticles(HAKAI_DUST, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 45, 0.8, 0.8, 0.8, 0.06);
                        sl.playSound(null, center.getX(), center.getY(), center.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.9F, 1.5F);
                        sp.displayClientMessage(Component.literal("§5§l[HAKAI] §fĐã phá hủy Đá Nền — Lối xuống Vũ Trụ Vô Tận đã mở!"), true);
                        sp.getCooldowns().addCooldown(this, 40);
                        return InteractionResultHolder.consume(stack);
                    }
                }
            }
            sp.displayClientMessage(Component.literal("§5[Hakai] §cHãy nhắm thẳng vào một sinh vật (hoặc Đá Nền) để Hủy Diệt!"), true);
            return InteractionResultHolder.fail(stack);
        }

        executeHakai(sl, target, sp);
        sp.getCooldowns().addCooldown(this, 60);
        return InteractionResultHolder.consume(stack);
    }

    public static void executeHakai(ServerLevel sl, LivingEntity target, LivingEntity caster) {
        if (target == null || !target.isAlive()) return;
        sl.sendParticles(HAKAI_DUST, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 45, 0.6, 0.8, 0.6, 0.05);
        sl.sendParticles(ParticleTypes.DRAGON_BREATH, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 25, 0.5, 0.6, 0.5, 0.04);
        sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.9F, 1.5F);
        if (caster instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal("§5§l[HAKAI — PHÁ HỦY] §f" + target.getDisplayName().getString() + " §5đã tan biến thành cát bụi!"), true);
        }
        if (target instanceof Player p) {
            p.hurt(sl.damageSources().magic(), 80.0F);
        } else {
            target.discard();
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§5✦ Quyền Năng Thần Hủy Diệt — Hakai").withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.literal("§e[Chuột Phải] §fHủy diệt mục tiêu thành hạt bụi (Cooldown 3s)"));
    }
}
