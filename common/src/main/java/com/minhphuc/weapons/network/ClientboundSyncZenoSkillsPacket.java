package com.minhphuc.weapons.network;

import com.minhphuc.weapons.client.ClientSkillStateHandler;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

public class ClientboundSyncZenoSkillsPacket {

    private final boolean hasZenoErase;
    private final boolean hasSizeSkill;

    public ClientboundSyncZenoSkillsPacket(boolean hasZenoErase, boolean hasSizeSkill) {
        this.hasZenoErase = hasZenoErase;
        this.hasSizeSkill = hasSizeSkill;
    }

    public ClientboundSyncZenoSkillsPacket(FriendlyByteBuf buf) {
        this.hasZenoErase = buf.readBoolean();
        this.hasSizeSkill = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hasZenoErase);
        buf.writeBoolean(this.hasSizeSkill);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> ClientSkillStateHandler.handleZenoPermanentSkills(this.hasZenoErase, this.hasSizeSkill));
    }
}
