package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientSizeGuiOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenSizeGuiPacket {

    private final int targetEntityId;
    private final double currentScale;
    private final boolean isGrowMode;

    public ClientboundOpenSizeGuiPacket(int targetEntityId, double currentScale, boolean isGrowMode) {
        this.targetEntityId = targetEntityId;
        this.currentScale = currentScale;
        this.isGrowMode = isGrowMode;
    }

    public ClientboundOpenSizeGuiPacket(FriendlyByteBuf buf) {
        this.targetEntityId = buf.readVarInt();
        this.currentScale = buf.readDouble();
        this.isGrowMode = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.targetEntityId);
        buf.writeDouble(this.currentScale);
        buf.writeBoolean(this.isGrowMode);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSizeGuiOpener.open(this.targetEntityId, this.currentScale, this.isGrowMode));
    }
}
