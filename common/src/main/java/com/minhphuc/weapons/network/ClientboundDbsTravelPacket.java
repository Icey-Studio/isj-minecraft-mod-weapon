package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.ClientDbsTravelHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundDbsTravelPacket {
    private final boolean zenoStyle;

    public ClientboundDbsTravelPacket(boolean zenoStyle) {
        this.zenoStyle = zenoStyle;
    }

    public ClientboundDbsTravelPacket(FriendlyByteBuf buf) {
        this.zenoStyle = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.zenoStyle);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            var player = ctx.get().getPlayer();
            if (player != null) {
                ClientDbsTravelHandler.start(this.zenoStyle, player.position());
            }
        });
    }
}
