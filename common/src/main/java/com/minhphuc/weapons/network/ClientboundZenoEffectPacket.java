package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.ClientZenoHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

public class ClientboundZenoEffectPacket {

    public static final int MODE_ENTITY_ERASE = 0;
    public static final int MODE_PLAYER_ERASE = 1;
    public static final int MODE_UNIVERSE_ERASE = 2;
    public static final int MODE_DEPARTURE = 3;
    public static final int MODE_PLASMA_LANDING = 4;
    public static final int MODE_UI_DODGE = 5;
    public static final int MODE_UI_ACTIVATE = 6;

    private final int mode;
    private final int entityId;
    private final double x;
    private final double y;
    private final double z;

    public ClientboundZenoEffectPacket(int mode, int entityId, Vec3 pos) {
        this.mode = mode;
        this.entityId = entityId;
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
    }

    public ClientboundZenoEffectPacket(FriendlyByteBuf buf) {
        this.mode = buf.readVarInt();
        this.entityId = buf.readVarInt();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.mode);
        buf.writeVarInt(this.entityId);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> {
            switch (this.mode) {
                case MODE_ENTITY_ERASE -> ClientZenoHandler.startEntityErase(this.entityId);
                case MODE_PLAYER_ERASE -> ClientZenoHandler.startPlayerErase();
                case MODE_UNIVERSE_ERASE -> ClientZenoHandler.startUniverseCinematic(this.entityId, new Vec3(this.x, this.y, this.z));
                case MODE_DEPARTURE -> ClientZenoHandler.startDepartureCinematic(new Vec3(this.x, this.y, this.z));
                case MODE_PLASMA_LANDING -> ClientZenoHandler.addPlasmaLanding(new Vec3(this.x, this.y, this.z));
                case MODE_UI_DODGE -> ClientZenoHandler.addUiAfterimage(new Vec3(this.x, this.y, this.z));
                case MODE_UI_ACTIVATE -> ClientZenoHandler.startUiActivateShockwave(new Vec3(this.x, this.y, this.z));
                default -> {
                }
            }
        });
    }
}
