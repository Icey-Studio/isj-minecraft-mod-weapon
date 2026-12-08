package com.minhphuc.weapons.entity.dbs;

import com.minhphuc.weapons.content.dbs.DragonBallDimensionManager;
import com.minhphuc.weapons.content.dbs.HakaiItem;
import com.minhphuc.weapons.content.tensura.SageManager;
import com.minhphuc.weapons.init.ModItems;
import com.minhphuc.weapons.network.ServerboundSageActionPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Thần Hủy Diệt Beerus (God of Destruction):
 * - Các đòn đánh của người chơi KHÔNG gây sát thương cho Beerus.
 * - Các mob đánh Beerus sẽ bị đánh vật lý cực mạnh hoặc bị Hakai tan thành bụi tím.
 * - Tặng đồ ăn ngon để kết bạn -> truyền dạy Quyền Năng Hakai; hỗ trợ đưa tới Cung Điện Zeno hoặc về Trái Đất.
 */
public class BeerusEntity extends PathfinderMob {

    private static final List<String> LINES = List.of(
            "Ngáp... Thế giới này có món gì ngon không? Không có là ta hủy diệt đấy!",
            "Whis, ta đói rồi! Mau đi kiếm cái gì ăn đi!",
            "Trước mặt Thần Hủy Diệt, mọi sức mạnh phàm trần đều vô nghĩa.",
            "Hmph... Đừng có làm phiền giấc ngủ của ta!"
    );

    private int chatCooldown = 240;
    private int friendship = 0;

    public BeerusEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 45.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel sl) {
            this.chatCooldown--;
            if (this.chatCooldown <= 0) {
                this.chatCooldown = 360 + this.random.nextInt(260);
                String line = LINES.get(this.random.nextInt(LINES.size()));
                for (ServerPlayer p : sl.players()) {
                    if (p.distanceToSqr(this) <= 18.0D * 18.0D) {
                        p.sendSystemMessage(Component.literal("§5§l[Thần Hủy Diệt Beerus] §f\"" + line + "\""));
                    }
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (this.level().isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;

        ItemStack held = sp.getMainHandItem();
        if (held.is(Items.COOKED_BEEF) || held.is(Items.CAKE) || held.is(Items.PUMPKIN_PIE)
                || held.is(Items.COOKIE) || held.is(Items.GOLDEN_APPLE) || held.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            if (!sp.isCreative()) held.shrink(1);
            this.friendship++;
            sp.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (this.friendship >= 2) {
                this.friendship = 0;
                ItemStack hakai = new ItemStack(ModItems.HAKAI_ORB.get());
                if (!sp.getInventory().add(hakai)) {
                    sp.level().addFreshEntity(new ItemEntity(sp.level(), sp.getX(), sp.getY() + 0.5, sp.getZ(), hakai));
                }
                sp.sendSystemMessage(Component.literal("§5§l[Thần Hủy Diệt Beerus] §f\"Ngon đấy! Được rồi, ta truyền cho ngươi §5Quyền Năng Hakai§f này!\""));
            } else {
                sp.sendSystemMessage(Component.literal("§5§l[Thần Hủy Diệt Beerus] §f\"Ừm, cũng tạm được! Cho thêm món nữa đi rồi ta dạy Hakai cho.\""));
            }
            return InteractionResult.CONSUME;
        }

        var dim = sp.level().dimension();
        if (dim.equals(DragonBallDimensionManager.ZENO_PALACE_KEY)) {
            SageManager.sendCornerAlert(sp, "Beerus: \"Mau về thôi, ở chỗ Ngài Zeno áp lực quá!\" (Nhấn Y về Trái Đất)", 0xFFA855F7, 7000, true, ServerboundSageActionPacket.ACTION_DBS_RETURN_EARTH);
        } else if (dim.equals(DragonBallDimensionManager.BEERUS_PLANET_KEY)) {
            SageManager.sendCornerAlert(sp, "Beerus: \"Ngươi muốn đi cùng ta tới Cung Điện Ngài Zeno không?\" (Y = Tới Zeno)", 0xFFD946EF, 7000, true, ServerboundSageActionPacket.ACTION_DBS_GO_ZENO_BEERUS);
        } else {
            sp.sendSystemMessage(Component.literal("§5§l[Thần Hủy Diệt Beerus] §f\"Hmph, có đồ ăn ngon thì đưa đây, ta đang đói!\""));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level() instanceof ServerLevel sl) {
            if (source.getEntity() instanceof ServerPlayer sp) {
                // Đòn đánh của người chơi KHÔNG gây sát thương cho Beerus
                sp.displayClientMessage(Component.literal("§5§l[Thần Hủy Diệt Beerus] §f\"Hmph! Đòn đánh của ngươi không thể làm trầy xước Thần Hủy Diệt đâu!\""), true);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.5F, 1.6F);
                return false;
            }
            if (source.getEntity() instanceof LivingEntity mob && !(mob instanceof WhisEntity) && !(mob instanceof DaishinkanEntity)) {
                if (this.random.nextFloat() < 0.45F) {
                    HakaiItem.executeHakai(sl, mob, this);
                } else {
                    Vec3 push = mob.position().subtract(this.position()).normalize().scale(2.5D);
                    mob.push(push.x, 0.8D, push.z);
                    mob.hurt(sl.damageSources().mobAttack(this), 60.0F);
                }
            }
        }
        return false;
    }

    @Override
    public void kill() {
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Friendship", this.friendship);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.friendship = tag.getInt("Friendship");
    }
}
