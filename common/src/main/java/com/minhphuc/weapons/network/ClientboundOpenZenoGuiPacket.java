package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientZenoGuiOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenZenoGuiPacket {
    private final int zenoEntityId;
    private final int wishesLeft;

    public ClientboundOpenZenoGuiPacket(int zenoEntityId, int wishesLeft) {
        this.zenoEntityId = zenoEntityId;
        this.wishesLeft = wishesLeft;
    }

    public ClientboundOpenZenoGuiPacket(FriendlyByteBuf buf) {
        this.zenoEntityId = buf.readVarInt();
        this.wishesLeft = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.zenoEntityId);
        buf.writeVarInt(this.wishesLeft);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> ClientZenoGuiOpener.open(this.zenoEntityId, this.wishesLeft));
    }
}
