package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientZenoPalaceGuiOpener {
    private ClientZenoPalaceGuiOpener() {
    }

    public static void open(int zenoEntityId) {
        Minecraft.getInstance().setScreen(new ZenoPalaceWishScreen(zenoEntityId));
    }
}
