package com.minhphuc.weapons.client.gui;

import com.minhphuc.weapons.content.zeno.ZenoWishCatalog;
import com.minhphuc.weapons.content.zeno.ZenoWishCatalog.Category;
import com.minhphuc.weapons.content.zeno.ZenoWishCatalog.WishEntry;
import com.minhphuc.weapons.network.ModMessages;
import com.minhphuc.weapons.network.ServerboundZenoWishPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Giao diện Toàn Vương Zeno gồm 6 Tab + Thanh tìm kiếm với 56 lựa chọn (chọn tối đa 3 điều ước).
 */
public class ZenoWishScreen extends Screen {

    private final int zenoEntityId;
    private final int wishesLeft;
    private Category selectedCategory = Category.SUPREME;
    private EditBox searchBox;
    private int scrollOffset = 0;
    private final List<Button> wishButtons = new ArrayList<>();
    private final List<WishEntry> filtered = new ArrayList<>();

    public ZenoWishScreen(int zenoEntityId, int wishesLeft) {
        super(Component.literal("Toàn Vương Zeno — Chọn Điều Ước"));
        this.zenoEntityId = zenoEntityId;
        this.wishesLeft = wishesLeft;
    }

    @Override
    protected void init() {
        super.init();
        int panelW = 380;
        int panelH = 225;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        // 6 Tab danh mục
        Category[] cats = Category.values();
        int tabW = (panelW - 16) / cats.length;
        for (int i = 0; i < cats.length; i++) {
            Category cat = cats[i];
            this.addRenderableWidget(Button.builder(Component.literal(cat.title), b -> {
                this.selectedCategory = cat;
                this.scrollOffset = 0;
                rebuildWishList();
            }).bounds(left + 8 + i * tabW, top + 24, tabW - 2, 18).build());
        }

        // Thanh tìm kiếm
        this.searchBox = new EditBox(this.font, left + 8, top + 46, panelW - 16, 16, Component.literal("Tìm điều ước..."));
        this.searchBox.setHint(Component.literal("Tìm nhanh trong 56 điều ước..."));
        this.searchBox.setResponder(s -> {
            this.scrollOffset = 0;
            rebuildWishList();
        });
        this.addRenderableWidget(this.searchBox);

        // Nút cuộn lên / xuống
        this.addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
            if (this.scrollOffset > 0) {
                this.scrollOffset--;
                rebuildWishList();
            }
        }).bounds(left + panelW - 24, top + 66, 16, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
            if (this.scrollOffset + 5 < this.filtered.size()) {
                this.scrollOffset++;
                rebuildWishList();
            }
        }).bounds(left + panelW - 24, top + 170, 16, 20).build());

        // Nút Đóng
        this.addRenderableWidget(Button.builder(Component.literal("Đóng"), b -> this.onClose())
                .bounds(left + panelW / 2 - 40, top + panelH - 24, 80, 18).build());

        rebuildWishList();
    }

    private void rebuildWishList() {
        for (Button b : this.wishButtons) {
            this.removeWidget(b);
        }
        this.wishButtons.clear();
        this.filtered.clear();

        String q = this.searchBox != null ? this.searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        for (WishEntry w : ZenoWishCatalog.WISHES) {
            if (!q.isEmpty()) {
                if (w.name().toLowerCase(Locale.ROOT).contains(q) || w.desc().toLowerCase(Locale.ROOT).contains(q)) {
                    this.filtered.add(w);
                }
            } else if (w.category() == this.selectedCategory) {
                this.filtered.add(w);
            }
        }

        int panelW = 380;
        int panelH = 225;
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        int maxRows = 5;
        for (int row = 0; row < maxRows; row++) {
            int idx = this.scrollOffset + row;
            if (idx >= this.filtered.size()) break;
            WishEntry entry = this.filtered.get(idx);
            Button btn = Button.builder(Component.literal(entry.name()), b -> {
                ModMessages.sendToServer(new ServerboundZenoWishPacket(this.zenoEntityId, entry.id()));
                this.onClose();
            }).bounds(left + 8, top + 66 + row * 25, panelW - 36, 22).build();
            this.wishButtons.add(btn);
            this.addRenderableWidget(btn);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0 && this.scrollOffset + 5 < this.filtered.size()) {
            this.scrollOffset++;
            rebuildWishList();
            return true;
        } else if (scrollY > 0 && this.scrollOffset > 0) {
            this.scrollOffset--;
            rebuildWishList();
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

        graphics.fill(left, top, left + panelW, top + panelH, 0xCC1A0828);
        graphics.renderOutline(left, top, panelW, panelH, 0xFF38D7FA);

        graphics.drawCenteredString(this.font,
                "§d§lToàn Vương Zeno §f— Còn §e" + this.wishesLeft + "/3 §fđiều ước §7(" + ZenoWishCatalog.WISHES.size() + " lựa chọn)",
                left + panelW / 2, top + 8, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTicks);

        // Hiển thị mô tả chi tiết khi rê chuột lên nút điều ước
        for (int i = 0; i < this.wishButtons.size(); i++) {
            Button btn = this.wishButtons.get(i);
            if (btn.isHoveredOrFocused()) {
                int idx = this.scrollOffset + i;
                if (idx < this.filtered.size()) {
                    graphics.renderTooltip(this.font, Component.literal("§b" + this.filtered.get(idx).desc()), mouseX, mouseY);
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
