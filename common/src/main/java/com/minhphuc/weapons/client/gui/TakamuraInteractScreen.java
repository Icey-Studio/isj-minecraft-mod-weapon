package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundTakamuraActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TakamuraInteractScreen extends Screen {

    private final int entityId;
    private final int mastery;

    public TakamuraInteractScreen(int entityId, int mastery) {
        super(Component.literal("§7§l[ORDER] §f§lTakamura"));
        this.entityId = entityId;
        this.mastery = mastery;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        addRenderableWidget(Button.builder(Component.literal("§b⚔ Luyện Tập Kiếm Đạo (Không Chết)"), b -> {
            onClose();
            ModMessages.sendToServer(new ServerboundTakamuraActionPacket(entityId, ServerboundTakamuraActionPacket.ACTION_TRAINING));
        }).bounds(cx - 110, cy - 12, 220, 22).build());

        addRenderableWidget(Button.builder(Component.literal("§c💀 Thách Đấu Sinh Tử (Full Sức Mạnh)"), b -> {
            onClose();
            ModMessages.sendToServer(new ServerboundTakamuraActionPacket(entityId, ServerboundTakamuraActionPacket.ACTION_DEATHMATCH));
        }).bounds(cx - 110, cy + 16, 220, 22).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x88080A12);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        g.fill(cx - 126, cy - 56, cx + 126, cy + 54, 0xEE101420);
        g.renderOutline(cx - 126, cy - 56, 252, 110, 0xFF94A3B8);
        g.drawCenteredString(font, "§7§l[ORDER] §f§lSư Phụ Takamura", cx, cy - 44, 0xFFFFFFFF);
        g.drawCenteredString(font, "§7Thông Thạo Kiếm Đạo: §e" + mastery + "%", cx, cy - 30, 0xFFE2E8F0);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
