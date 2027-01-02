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
    private final boolean hasUltraInstinct;
    private final boolean isUltraInstinctActive;

    public ClientboundSyncZenoSkillsPacket(boolean hasZenoErase, boolean hasSizeSkill, boolean hasTakamuraSlash,
                                           boolean hasIdleTransfiguration, boolean hasUltraInstinct, boolean isUltraInstinctActive) {
        this.hasZenoErase = hasZenoErase;
        this.hasSizeSkill = hasSizeSkill;
        this.hasTakamuraSlash = hasTakamuraSlash;
        this.hasIdleTransfiguration = hasIdleTransfiguration;
        this.hasUltraInstinct = hasUltraInstinct;
        this.isUltraInstinctActive = isUltraInstinctActive;
    }

    public ClientboundSyncZenoSkillsPacket(FriendlyByteBuf buf) {
        this.hasZenoErase = buf.readBoolean();
        this.hasSizeSkill = buf.readBoolean();
        this.hasTakamuraSlash = buf.readBoolean();
        this.hasIdleTransfiguration = buf.readBoolean();
        this.hasUltraInstinct = buf.readBoolean();
        this.isUltraInstinctActive = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasZenoErase);
        buf.writeBoolean(this.hasSizeSkill);
        buf.writeBoolean(this.hasTakamuraSlash);
        buf.writeBoolean(this.hasIdleTransfiguration);
        buf.writeBoolean(this.hasUltraInstinct);
        buf.writeBoolean(this.isUltraInstinctActive);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSkillStateHandler.handleZenoPermanentSkills(
                this.hasZenoErase, this.hasSizeSkill, this.hasTakamuraSlash, this.hasIdleTransfiguration,
                this.hasUltraInstinct, this.isUltraInstinctActive));
    }
}
