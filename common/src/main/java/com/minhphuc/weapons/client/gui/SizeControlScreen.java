package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundSetScalePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SizeControlScreen extends Screen {

    private static final double[] GROW_PRESETS = {2.0D, 4.0D, 8.0D, 16.0D, 32.0D, 64.0D, 128.0D, 256.0D};
    private static final double[] SHRINK_PRESETS = {0.75D, 0.5D, 0.25D, 0.1D, 0.05D, 0.02D, 0.01D, 1.0D};

    private final int targetEntityId;
    private final double initialScale;
    private final boolean isGrowMode;
    private EditBox inputBox;

    public SizeControlScreen(int targetEntityId, double initialScale, boolean isGrowMode) {
        super(Component.literal("Pháp Tắc Kích Thước Vô Hạn"));
        this.targetEntityId = targetEntityId;
        this.initialScale = initialScale;
        this.isGrowMode = isGrowMode;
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

        double[] presets = this.isGrowMode ? GROW_PRESETS : SHRINK_PRESETS;
        int startX = cx - 104;
        int yRow1 = cy + 20;
        int yRow2 = cy + 44;
        for (int i = 0; i < presets.length; i++) {
            double val = presets[i];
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
        ModMessages.sendToServer(new ServerboundSetScalePacket(this.targetEntityId, scale));
        this.onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int cy = this.height / 2;
        graphics.fill(cx - 118, cy - 68, cx + 118, cy + 74, 0xCC0F172A);
        graphics.renderOutline(cx - 118, cy - 68, 236, 142, this.isGrowMode ? 0xFFFACC15 : 0xFF4ADE80);
        String title = this.isGrowMode ? "§e§lPHÓNG TO SINH VẬT (MỤC TIÊU)" : "§a§lTHU NHỎ SINH VẬT (MỤC TIÊU)";
        graphics.drawCenteredString(this.font, title, cx, cy - 56, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
