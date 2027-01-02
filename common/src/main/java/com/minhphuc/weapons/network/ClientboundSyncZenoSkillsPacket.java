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
    private final boolean hasZenoReconstruct;
    private final boolean hasZenoLaw;
    private final boolean hasBestFriendMark;

    public ClientboundSyncZenoSkillsPacket(boolean hasZenoErase, boolean hasSizeSkill, boolean hasTakamuraSlash,
                                           boolean hasIdleTransfiguration, boolean hasZenoReconstruct,
                                           boolean hasZenoLaw, boolean hasBestFriendMark) {
        this.hasZenoErase = hasZenoErase;
        this.hasSizeSkill = hasSizeSkill;
        this.hasTakamuraSlash = hasTakamuraSlash;
        this.hasIdleTransfiguration = hasIdleTransfiguration;
        this.hasZenoReconstruct = hasZenoReconstruct;
        this.hasZenoLaw = hasZenoLaw;
        this.hasBestFriendMark = hasBestFriendMark;
    }

    public ClientboundSyncZenoSkillsPacket(FriendlyByteBuf buf) {
        this.hasZenoErase = buf.readBoolean();
        this.hasSizeSkill = buf.readBoolean();
        this.hasTakamuraSlash = buf.readBoolean();
        this.hasIdleTransfiguration = buf.readBoolean();
        this.hasZenoReconstruct = buf.readBoolean();
        this.hasZenoLaw = buf.readBoolean();
        this.hasBestFriendMark = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasZenoErase);
        buf.writeBoolean(this.hasSizeSkill);
        buf.writeBoolean(this.hasTakamuraSlash);
        buf.writeBoolean(this.hasIdleTransfiguration);
        buf.writeBoolean(this.hasZenoReconstruct);
        buf.writeBoolean(this.hasZenoLaw);
        buf.writeBoolean(this.hasBestFriendMark);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSkillStateHandler.handleZenoPermanentSkills(
                this.hasZenoErase, this.hasSizeSkill, this.hasTakamuraSlash, this.hasIdleTransfiguration,
                this.hasZenoReconstruct, this.hasZenoLaw, this.hasBestFriendMark));
    }
}
