package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.gui.ClientDragonWishOpener;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundOpenDragonWishPacket {
    private final int dragonEntityId;
    private final boolean isSuper;
    private final int wishesLeft;

    public ClientboundOpenDragonWishPacket(int dragonEntityId, boolean isSuper, int wishesLeft) {
        this.dragonEntityId = dragonEntityId;
        this.isSuper = isSuper;
        this.wishesLeft = wishesLeft;
    }

    public ClientboundOpenDragonWishPacket(FriendlyByteBuf buf) {
        this.dragonEntityId = buf.readVarInt();
        this.isSuper = buf.readBoolean();
        this.wishesLeft = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.dragonEntityId);
        buf.writeBoolean(this.isSuper);
        buf.writeVarInt(this.wishesLeft);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientDragonWishOpener.open(this.dragonEntityId, this.isSuper, this.wishesLeft));
    }
}
