package com.minhphuc.weapons.network;

import com.minhphuc.weapons.entity.dbs.ShenronEntity;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.function.Supplier;

public class ServerboundDragonWishPacket {
    private final int dragonEntityId;
    private final String wishId;

    public ServerboundDragonWishPacket(int dragonEntityId, String wishId) {
        this.dragonEntityId = dragonEntityId;
        this.wishId = wishId;
    }

    public ServerboundDragonWishPacket(FriendlyByteBuf buf) {
        this.dragonEntityId = buf.readVarInt();
        this.wishId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.dragonEntityId);
        buf.writeUtf(this.wishId, 64);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer sp) {
                Entity e = sp.level().getEntity(this.dragonEntityId);
                if (e instanceof ShenronEntity dragon && dragon.isAlive()) {
                    dragon.handleWish(sp, this.wishId);
                }
            }
        });
    }
}
