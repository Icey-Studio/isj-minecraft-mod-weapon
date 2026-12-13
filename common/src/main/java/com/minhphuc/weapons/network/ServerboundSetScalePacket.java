package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

public class ServerboundSetScalePacket {

    private final int targetEntityId;
    private final double scale;

    public ServerboundSetScalePacket(int targetEntityId, double scale) {
        this.targetEntityId = targetEntityId;
        this.scale = scale;
    }

    public ServerboundSetScalePacket(FriendlyByteBuf buf) {
        this.targetEntityId = buf.readVarInt();
        this.scale = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.targetEntityId);
        buf.writeDouble(this.scale);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer sp) {
                if (ZenoPermanentSkillManager.hasSizeSkill(sp) || sp.isCreative()) {
                    Entity target = sp.serverLevel().getEntity(this.targetEntityId);
                    if (target instanceof LivingEntity le && target != sp && le.isAlive()) {
                        ZenoPermanentSkillManager.applyScaleToTarget(sp.serverLevel(), sp, le, this.scale);
                    }
                }
            }
        });
    }
}
