package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.content.dbs.DragonWishCatalog;
import com.minhphuc.weapons.content.dbs.DragonWishCatalog.Wish;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundDragonWishPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class DragonWishScreen extends Screen {

    private final int dragonEntityId;
    private final boolean isSuper;
    private final int wishesLeft;
    private final List<Wish> visibleWishes = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private int scroll = 0;

    public DragonWishScreen(int dragonEntityId, boolean isSuper, int wishesLeft) {
        super(Component.literal(isSuper ? "Siêu Rồng Thần" : "Rồng Thần Shenron"));
        this.dragonEntityId = dragonEntityId;
        this.isSuper = isSuper;
        this.wishesLeft = wishesLeft;
        for (Wish w : DragonWishCatalog.WISHES) {
            if (!w.superOnly() || isSuper) {
                this.visibleWishes.add(w);
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 340;
        int panelH = 210;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        this.addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
            if (this.scroll > 0) {
                this.scroll--;
                rebuild();
            }
        }).bounds(left + panelW - 24, top + 28, 16, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
            if (this.scroll + 6 < this.visibleWishes.size()) {
                this.scroll++;
                rebuild();
            }
        }).bounds(left + panelW - 24, top + 152, 16, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Đóng"), b -> this.onClose())
                .bounds(left + panelW / 2 - 40, top + panelH - 24, 80, 18).build());

        rebuild();
    }

    private void rebuild() {
        for (Button b : this.buttons) this.removeWidget(b);
        this.buttons.clear();

        int panelW = 340;
        int panelH = 210;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        for (int i = 0; i < 6; i++) {
            int idx = this.scroll + i;
            if (idx >= this.visibleWishes.size()) break;
            Wish w = this.visibleWishes.get(idx);
            Button btn = Button.builder(Component.literal(w.name()), b -> {
                ModMessages.sendToServer(new ServerboundDragonWishPacket(this.dragonEntityId, w.id()));
                this.onClose();
            }).bounds(left + 10, top + 28 + i * 25, panelW - 38, 22).build();
            this.buttons.add(btn);
            this.addRenderableWidget(btn);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics, mouseX, mouseY, partialTicks);
        int panelW = 340;
        int panelH = 210;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xCC0D1A0E);
        graphics.renderOutline(left, top, panelW, panelH, this.isSuper ? 0xFFFFD43B : 0xFF22C55E);
        graphics.drawCenteredString(this.font,
                (this.isSuper ? "§e§lSIÊU RỒNG THẦN" : "§a§lRỒNG THẦN SHENRON") + " §f— Còn §e" + this.wishesLeft + " §fđiều ước",
                left + panelW / 2, top + 10, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTicks);

        for (int i = 0; i < this.buttons.size(); i++) {
            if (this.buttons.get(i).isHoveredOrFocused()) {
                int idx = this.scroll + i;
                if (idx < this.visibleWishes.size()) {
                    graphics.renderTooltip(this.font, Component.literal("§e" + this.visibleWishes.get(idx).desc()), mouseX, mouseY);
                }
                break;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
