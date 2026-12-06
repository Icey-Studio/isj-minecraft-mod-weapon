package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.ClientDharmaWheelHandler;
import com.minhphuc.weapons.content.divine.DharmaWheelManager.DamageCategory;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class ClientboundSyncDharmaWheelPacket {
    private final UUID playerUuid;
    private final boolean active;
    private final int totalRotations;
    private final List<DamageCategory> categories;
    private final List<Integer> stages;

    public ClientboundSyncDharmaWheelPacket(UUID playerUuid, boolean active, int totalRotations,
                                            List<DamageCategory> categories, List<Integer> stages) {
        this.playerUuid = playerUuid;
        this.active = active;
        this.totalRotations = totalRotations;
        this.categories = categories;
        this.stages = stages;
    }

    public ClientboundSyncDharmaWheelPacket(FriendlyByteBuf buf) {
        this.playerUuid = buf.readUUID();
        this.active = buf.readBoolean();
        this.totalRotations = buf.readVarInt();
        int count = buf.readVarInt();
        this.categories = new ArrayList<>(count);
        this.stages = new ArrayList<>(count);
        DamageCategory[] values = DamageCategory.values();
        for (int i = 0; i < count; i++) {
            int ord = Math.clamp(buf.readVarInt(), 0, values.length - 1);
            int st = buf.readVarInt();
            this.categories.add(values[ord]);
            this.stages.add(st);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerUuid);
        buf.writeBoolean(this.active);
        buf.writeVarInt(this.totalRotations);
        int count = Math.min(this.categories.size(), this.stages.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeVarInt(this.categories.get(i).ordinal());
            buf.writeVarInt(this.stages.get(i));
        }
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> ClientDharmaWheelHandler.updateState(
                this.playerUuid, this.active, this.totalRotations, this.categories, this.stages
        ));
    }
}
