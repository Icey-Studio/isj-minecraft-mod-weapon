package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundSetScalePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SizeControlScreen extends Screen {

    private static final double[] PRESETS = {0.05D, 0.25D, 0.5D, 1.0D, 4.0D, 16.0D, 50.0D, 100.0D};
    private final double initialScale;
    private EditBox inputBox;

    public SizeControlScreen(double initialScale) {
        super(Component.literal("Pháp Tắc Kích Thước Vô Hạn"));
        this.initialScale = initialScale;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.inputBox = new EditBox(this.font, cx - 75, cy - 36, 150, 20, Component.literal("Kích thước"));
        this.inputBox.setValue(String.format("%.2f", this.initialScale));
        this.inputBox.setMaxLength(12);
        this.addRenderableWidget(this.inputBox);

        this.addRenderableWidget(Button.builder(Component.literal("Áp Dụng"), b -> applyFromInput())
                .bounds(cx - 75, cy - 10, 72, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Reset 1.0x"), b -> sendAndClose(1.0D))
                .bounds(cx + 3, cy - 10, 72, 20).build());

        int startX = cx - 104;
        int yRow1 = cy + 20;
        int yRow2 = cy + 44;
        for (int i = 0; i < PRESETS.length; i++) {
            double val = PRESETS[i];
            int bx = startX + (i % 4) * 54;
            int by = (i < 4) ? yRow1 : yRow2;
            String label = val < 1.0D ? String.format("%.2fx", val) : ((int) val) + "x";
            this.addRenderableWidget(Button.builder(Component.literal(label), b -> sendAndClose(val))
                    .bounds(bx, by, 50, 20).build());
        }
    }

    private void applyFromInput() {
        try {
            double val = Double.parseDouble(this.inputBox.getValue().trim());
            sendAndClose(val);
        } catch (NumberFormatException ignored) {
        }
    }

    private void sendAndClose(double scale) {
        ModMessages.sendToServer(new ServerboundSetScalePacket(scale));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        graphics.fill(cx - 118, cy - 68, cx + 118, cy + 74, 0xCC0F172A);
        graphics.renderOutline(cx - 118, cy - 68, 236, 142, 0xFF38BDF8);
        graphics.drawCenteredString(this.font, "§b§lPHÓNG TO / THU NHỎ VÔ HẠN", cx, cy - 56, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
