package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.tensura.SageManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

public class ServerboundSageActionPacket {

    public static final int ACTION_WARP_VELDORA = 1;
    public static final int ACTION_TOGGLE_AUTO_BATTLE = 2;
    public static final int ACTION_SCAN_AREA = 3;
    public static final int ACTION_DECODE_CURSE = 4;
    public static final int ACTION_REPAIR_GEAR = 5;
    public static final int ACTION_HOOVER_TRASH = 6;
    public static final int ACTION_EMERGENCY_HEAL = 7;
    public static final int ACTION_REVERSE_PROJECTILES = 8;
    public static final int ACTION_OVERDRIVE_SKILL = 9;
    public static final int ACTION_RESET_COOLDOWN = 10;
    public static final int ACTION_ESCAPE_VOID = 11;
    public static final int ACTION_SOLIDIFY_LAVA = 12;
    public static final int ACTION_SWARM_GRAVITY = 13;
    public static final int ACTION_PACIFY_VELDORA = 14;
    public static final int ACTION_EXTRACT_VEIN = 15;
    public static final int ACTION_WATER_BREATHING = 16;
    public static final int ACTION_DISARM_TARGET = 17;
    public static final int ACTION_SEER_FLESH_REGEN = 18;
    public static final int ACTION_PURIFY_RESTORE_WATER = 19;
    public static final int ACTION_RECONSTRUCT_ZOMBIES = 20;
    public static final int ACTION_PACIFY_BERSERK_DEMON = 21;
    public static final int ACTION_REPAIR_IRON_GOLEM = 22;
    public static final int ACTION_PACIFY_ANGRY_BEES = 23;
    public static final int ACTION_GRANT_DEMON_BODY_CONTRACT = 24;
    public static final int ACTION_RELOCATE_VILLAGERS = 25;
    public static final int ACTION_FERTILIZE_CROPS = 26;
    public static final int ACTION_EVOLVE_VILLAGER_GUARDS = 27;
    public static final int ACTION_OPEN_ZENO_WISH = 28;
    public static final int ACTION_DBS_GO_BEERUS = 29;
    public static final int ACTION_DBS_GO_ZENO_WHIS = 30;
    public static final int ACTION_DBS_GO_ZENO_BEERUS = 31;
    public static final int ACTION_DBS_RETURN_EARTH = 32;
    public static final int ACTION_DBS_ENTER_ZENO_THRONE = 33;
    public static final int ACTION_DBS_EXIT_ZENO_THRONE = 34;
    public static final int ACTION_DBS_OPEN_SHENRON_WISH = 35;
    public static final int ACTION_DBS_GO_OUTER_SPACE = 36;
    public static final int ACTION_DBS_REBUILD_ZENO_PALACE = 37;
    public static final int ACTION_DBS_ZENO_STAY = 38;
    public static final int ACTION_DBS_SUMMON_BEERUS_PLANET = 39;

    private final int action;

    public ServerboundSageActionPacket(int action) {
        this.action = action;
    }

    public ServerboundSageActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(action);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer sp) {
                SageManager.handleAction(sp, action);
            }
        });
    }
}
