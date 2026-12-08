package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientZenoPalaceGuiOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenZenoPalaceWishPacket {
    private final int zenoEntityId;

    public ClientboundOpenZenoPalaceWishPacket(int zenoEntityId) {
        this.zenoEntityId = zenoEntityId;
    }

    public ClientboundOpenZenoPalaceWishPacket(FriendlyByteBuf buf) {
        this.zenoEntityId = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zenoEntityId);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientZenoPalaceGuiOpener.open(this.zenoEntityId));
    }
}
