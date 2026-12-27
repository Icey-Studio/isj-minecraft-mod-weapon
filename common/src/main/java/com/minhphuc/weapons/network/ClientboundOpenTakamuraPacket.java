package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientTakamuraOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenTakamuraPacket {

    private final int entityId;
    private final int mastery;

    public ClientboundOpenTakamuraPacket(int entityId, int mastery) {
        this.entityId = entityId;
        this.mastery = mastery;
    }

    public ClientboundOpenTakamuraPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.mastery = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(mastery);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientTakamuraOpener.open(entityId, mastery));
    }
}
