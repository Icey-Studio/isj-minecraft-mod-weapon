package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.divine.DharmaWheelManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

public class ServerboundDharmaActionPacket {

    public static final int ACTION_SHOCKWAVE = 1;
    public static final int ACTION_SIPHON = 2;

    private final int action;

    public ServerboundDharmaActionPacket(int action) {
        this.action = action;
    }

    public ServerboundDharmaActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (!(ctx.get().getPlayer() instanceof ServerPlayer sp)) return;
            if (action == ACTION_SHOCKWAVE) {
                DharmaWheelManager.castDharmaShockwave(sp.serverLevel(), sp);
            } else if (action == ACTION_SIPHON) {
                DharmaWheelManager.castDharmaSiphon(sp.serverLevel(), sp);
            }
        });
    }
}
