package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.dbs.ZenoPalaceWishCatalog;
import com.minhphuc.weapons.entity.zeno.ZenoEntity;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.function.Supplier;

public class ServerboundZenoPalaceWishPacket {
    private final int zenoEntityId;
    private final String wishId;

    public ServerboundZenoPalaceWishPacket(int zenoEntityId, String wishId) {
        this.zenoEntityId = zenoEntityId;
        this.wishId = wishId;
    }

    public ServerboundZenoPalaceWishPacket(FriendlyByteBuf buf) {
        this.zenoEntityId = buf.readVarInt();
        this.wishId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zenoEntityId);
        buf.writeUtf(this.wishId, 64);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer sp) {
                Entity e = sp.level().getEntity(this.zenoEntityId);
                if (e instanceof ZenoEntity zeno && zeno.isAlive()) {
                    ZenoPalaceWishCatalog.executeWish(sp, zeno, this.wishId);
                }
            }
        });
    }
}
