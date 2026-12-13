package com.minhphuc.weapons.network;

import com.minhphuc.weapons.content.zeno.ZenoPermanentSkillManager;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

public class ServerboundSetScalePacket {

    private final double scale;

    public ServerboundSetScalePacket(double scale) {
        this.scale = scale;
    }

    public ServerboundSetScalePacket(FriendlyByteBuf buf) {
        this.scale = buf.readDouble();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeDouble(this.scale);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctx) {
        ctx.get().queue(() -> {
            if (ctx.get().getPlayer() instanceof ServerPlayer sp) {
                if (ZenoPermanentSkillManager.hasSizeSkill(sp) || sp.isCreative()) {
                    ZenoPermanentSkillManager.applyScale(sp.serverLevel(), sp, this.scale);
                }
            }
        });
    }
}
