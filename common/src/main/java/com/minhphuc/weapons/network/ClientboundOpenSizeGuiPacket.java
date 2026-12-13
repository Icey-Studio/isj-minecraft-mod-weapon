package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientSizeGuiOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenSizeGuiPacket {

    private final double currentScale;

    public ClientboundOpenSizeGuiPacket(double currentScale) {
        this.currentScale = currentScale;
    }

    public ClientboundOpenSizeGuiPacket(FriendlyByteBuf buf) {
        this.currentScale = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(this.currentScale);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSizeGuiOpener.open(this.currentScale));
    }
}
