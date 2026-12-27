package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.ClientSkillStateHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundSyncZenoSkillsPacket {

    private final boolean hasZenoErase;
    private final boolean hasSizeSkill;
    private final boolean hasTakamuraSlash;
    private final boolean hasIdleTransfiguration;

    public ClientboundSyncZenoSkillsPacket(boolean hasZenoErase, boolean hasSizeSkill, boolean hasTakamuraSlash, boolean hasIdleTransfiguration) {
        this.hasZenoErase = hasZenoErase;
        this.hasSizeSkill = hasSizeSkill;
        this.hasTakamuraSlash = hasTakamuraSlash;
        this.hasIdleTransfiguration = hasIdleTransfiguration;
    }

    public ClientboundSyncZenoSkillsPacket(FriendlyByteBuf buf) {
        this.hasZenoErase = buf.readBoolean();
        this.hasSizeSkill = buf.readBoolean();
        this.hasTakamuraSlash = buf.readBoolean();
        this.hasIdleTransfiguration = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasZenoErase);
        buf.writeBoolean(this.hasSizeSkill);
        buf.writeBoolean(this.hasTakamuraSlash);
        buf.writeBoolean(this.hasIdleTransfiguration);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSkillStateHandler.handleZenoPermanentSkills(
                this.hasZenoErase, this.hasSizeSkill, this.hasTakamuraSlash, this.hasIdleTransfiguration));
    }
}
