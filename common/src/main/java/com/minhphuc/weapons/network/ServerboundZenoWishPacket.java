package com.minhphuc.weapons.network;

import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.function.Supplier;

public class ServerboundZenoWishPacket {
    private final int zenoEntityId;
    private final String wishId;

    public ServerboundZenoWishPacket(int zenoEntityId, String wishId) {
        this.zenoEntityId = zenoEntityId;
        this.wishId = wishId;
    }

    public ServerboundZenoWishPacket(FriendlyByteBuf buf) {
        this.zenoEntityId = buf.readVarInt();
        this.wishId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zenoEntityId);
        buf.writeUtf(this.wishId, 64);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext ctx = contextSupplier.get();
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer sp) {
                Entity e = sp.level().getEntity(this.zenoEntityId);
                if (e instanceof ZenoEntity zeno && zeno.isAlive() && zeno.distanceToSqr(sp) <= 16.0D * 16.0D) {
                    zeno.handleWishRequest(sp, this.wishId);
                }
            }
        });
    }
}
