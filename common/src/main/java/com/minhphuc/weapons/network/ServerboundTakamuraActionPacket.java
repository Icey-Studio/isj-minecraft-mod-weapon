package com.minhphuc.weapons.network;

import com.minhphuc.weapons.entity.sakamoto.TakamuraEntity;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

public class ServerboundTakamuraActionPacket {

    public static final int ACTION_TRAINING = 1;
    public static final int ACTION_DEATHMATCH = 2;

    private final int entityId;
    private final int action;

    public ServerboundTakamuraActionPacket(int entityId, int action) {
        this.entityId = entityId;
        this.action = action;
    }

    public ServerboundTakamuraActionPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt();
        this.action = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(action);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (!(ctx.get().getPlayer() instanceof ServerPlayer sp)) return;
            var e = sp.serverLevel().getEntity(entityId);
            if (!(e instanceof TakamuraEntity takamura) || !takamura.isAlive()) return;
            if (action == ACTION_TRAINING) {
                takamura.startTraining(sp);
            } else if (action == ACTION_DEATHMATCH) {
                takamura.startDeathmatch(sp);
            }
        });
    }
}
