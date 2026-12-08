package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.content.dbs.ZenoPalaceWishCatalog;
import com.minhphuc.weapons.content.dbs.ZenoPalaceWishCatalog.Wish;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundZenoPalaceWishPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Giao diện 70 Điều Ước Toàn Vương tại Cung Điện Zeno (chọn 1 điều ước mỗi chuyến thăm).
 */
public class ZenoPalaceWishScreen extends Screen {

    private final int zenoEntityId;
    private EditBox searchBox;
    private int scroll = 0;
    private final List<Wish> filtered = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();

    public ZenoPalaceWishScreen(int zenoEntityId) {
        super(Component.literal("Cung Điện Toàn Vương — 70 Điều Ước"));
        this.zenoEntityId = zenoEntityId;
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 380;
        int panelH = 225;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        this.searchBox = new EditBox(this.font, left + 10, top + 26, panelW - 20, 16, Component.literal("Tìm kiếm..."));
        this.searchBox.setHint(Component.literal("Tìm trong 70 điều ước Toàn Vương..."));
        this.searchBox.setResponder(s -> {
            this.scroll = 0;
            rebuild();
        });
        this.addRenderableWidget(this.searchBox);

        this.addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
            if (this.scroll > 0) {
                this.scroll--;
                rebuild();
            }
        }).bounds(left + panelW - 26, top + 48, 16, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
            if (this.scroll + 5 < this.filtered.size()) {
                this.scroll++;
                rebuild();
            }
        }).bounds(left + panelW - 26, top + 168, 16, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Đóng"), b -> this.onClose())
                .bounds(left + panelW / 2 - 40, top + panelH - 24, 80, 18).build());

        rebuild();
    }

    private void rebuild() {
        for (Button b : this.buttons) this.removeWidget(b);
        this.buttons.clear();
        this.filtered.clear();

        String q = this.searchBox != null ? this.searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        for (Wish w : ZenoPalaceWishCatalog.WISHES) {
            if (q.isEmpty() || w.name().toLowerCase(Locale.ROOT).contains(q) || w.desc().toLowerCase(Locale.ROOT).contains(q)) {
                this.filtered.add(w);
            }
        }

        int panelW = 380;
        int panelH = 225;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        for (int i = 0; i < 5; i++) {
            int idx = this.scroll + i;
            if (idx >= this.filtered.size()) break;
            Wish w = this.filtered.get(idx);
            Button btn = Button.builder(Component.literal(w.name()), b -> {
                ModMessages.sendToServer(new ServerboundZenoPalaceWishPacket(this.zenoEntityId, w.id()));
                this.onClose();
            }).bounds(left + 10, top + 48 + i * 26, panelW - 40, 23).build();
            this.buttons.add(btn);
            this.addRenderableWidget(btn);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0 && this.scroll + 5 < this.filtered.size()) {
            this.scroll++;
            rebuild();
            return true;
        } else if (scrollY > 0 && this.scroll > 0) {
            this.scroll--;
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics, mouseX, mouseY, partialTicks);
        int panelW = 380;
        int panelH = 225;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        graphics.fill(left, top, left + panelW, top + panelH, 0xCC180B29);
        graphics.renderOutline(left, top, panelW, panelH, 0xFFFFD43B);
        graphics.drawCenteredString(this.font,
                "§e§lCUNG ĐIỆN TOÀN VƯƠNG §f— Chọn §a1 Điều Ước §7(" + ZenoPalaceWishCatalog.WISHES.size() + " lựa chọn)",
                left + panelW / 2, top + 10, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTicks);

        for (int i = 0; i < this.buttons.size(); i++) {
            if (this.buttons.get(i).isHoveredOrFocused()) {
                int idx = this.scroll + i;
                if (idx < this.filtered.size()) {
                    graphics.renderTooltip(this.font, Component.literal("§e" + this.filtered.get(idx).desc()), mouseX, mouseY);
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
