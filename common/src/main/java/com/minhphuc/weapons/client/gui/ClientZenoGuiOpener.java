package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientZenoGuiOpener {
    private ClientZenoGuiOpener() {
    }

    public static void open(int zenoEntityId, int wishesLeft) {
        Minecraft.getInstance().setScreen(new ZenoWishScreen(zenoEntityId, wishesLeft));
    }
}
